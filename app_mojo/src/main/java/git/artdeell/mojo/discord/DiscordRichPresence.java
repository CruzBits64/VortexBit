package git.artdeell.mojo.discord;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.os.RemoteException;
import android.util.Log;

import com.discord.socialsdk.rpc.IDiscordRpcCallback;
import com.discord.socialsdk.rpc.IDiscordRpcConnection;
import com.discord.socialsdk.rpc.IDiscordRpcService;

import git.artdeell.mojo.instances.Instance;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Publishes Minecraft Rich Presence through Discord's Android RPC service.
 *
 * This is an unofficial, unauthenticated Android IPC transport. It does not use Discord user
 * tokens or network requests. Discord must be installed, signed in, and expose its RPC service.
 */
public final class DiscordRichPresence {
    public static final long APPLICATION_ID = 1582047978854813778L;

    private static final String TAG = "DiscordRichPresence";
    private static final String ACTION = "com.discord.socialsdk.rpc.IDiscordRpcService";
    private static final String DISCORD_PACKAGE = "com.discord";
    private static final String RPC_VERSION = "1";
    private static final long CONNECTION_TIMEOUT_MS = 12_000L;
    private static final int MAX_RETRIES = 4;
    // This key must match the uploaded Rich Presence image asset in the Discord application.
    private static final String LARGE_IMAGE_KEY = "bc_launcher_logo";

    private final Context appContext;
    private final ScheduledExecutorService worker;
    private final AtomicBoolean closeRequested = new AtomicBoolean(false);
    private final CountDownLatch closeFinished = new CountDownLatch(1);

    // The following fields are confined to worker.
    private IDiscordRpcConnection rpcConnection;
    private IDiscordRpcCallback callback;
    private ServiceConnection serviceConnection;
    private JSONObject activity;
    private String activityNonce;
    private boolean bound;
    private boolean binding;
    private boolean ready;
    private int retries;
    private ScheduledFuture<?> retryTask;
    private ScheduledFuture<?> connectionTimeout;

    public DiscordRichPresence(Context context) {
        appContext = context.getApplicationContext();
        ThreadFactory threadFactory = runnable -> {
            Thread thread = new Thread(runnable, "BC-Discord-RPC");
            thread.setDaemon(true);
            return thread;
        };
        worker = Executors.newSingleThreadScheduledExecutor(threadFactory);
    }

    /** Publish a playing activity for the selected Minecraft profile. */
    public void publish(Instance instance, String gameVersion) {
        if (instance == null || closeRequested.get()) return;

        final JSONObject nextActivity;
        try {
            nextActivity = buildActivity(instance, gameVersion);
        } catch (JSONException e) {
            Log.w(TAG, "Could not build the Rich Presence activity", e);
            return;
        }

        post(() -> {
            if (closeRequested.get()) return;
            activity = nextActivity;
            retries = 0;
            cancelRetry();
            if (ready) sendActivity();
            else ensureConnected();
        });
    }

    /** Clear the activity and disconnect from Discord. Safe to call more than once. */
    public void close() {
        if (!closeRequested.compareAndSet(false, true)) return;
        post(() -> {
            try {
                cancelRetry();
                cancelConnectionTimeout();
                if (ready && rpcConnection != null) {
                    rpcConnection.sendFrame(createClearRequest().toString());
                }
            } catch (RemoteException | JSONException e) {
                Log.w(TAG, "Could not clear the Discord activity", e);
            } finally {
                tearDown(true);
                closeFinished.countDown();
            }
        });
    }

    /**
     * Close the RPC session and wait briefly for the clear request to be sent. Used immediately
     * before the game process exits, where Android may not deliver Activity.onDestroy().
     */
    public boolean closeAndWait(long timeoutMs) {
        close();
        try {
            return closeFinished.await(Math.max(0L, timeoutMs), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private JSONObject buildActivity(Instance instance, String gameVersion) throws JSONException {
        String version = cleanText(gameVersion, 112);
        if (version.isEmpty()) version = cleanText(instance.versionId, 112);

        JSONObject nextActivity = new JSONObject();
        nextActivity.put("type", 0); // PLAYING
        nextActivity.put("name", "Minecraft");
        if (!version.isEmpty()) nextActivity.put("details", cleanText("Version " + version, 128));

        String profileName = cleanText(instance.name, 128);
        if (!profileName.isEmpty()) nextActivity.put("state", profileName);

        JSONObject assets = new JSONObject();
        assets.put("large_image", LARGE_IMAGE_KEY);
        assets.put("large_text", "BC Launcher");
        nextActivity.put("assets", assets);

        JSONObject timestamps = new JSONObject();
        timestamps.put("start", System.currentTimeMillis());
        nextActivity.put("timestamps", timestamps);
        return nextActivity;
    }

    private static String cleanText(String value, int maxCodePoints) {
        if (value == null || value.isEmpty()) return "";
        StringBuilder result = new StringBuilder(Math.min(value.length(), maxCodePoints));
        boolean pendingSpace = false;
        int keptCodePoints = 0;

        for (int index = 0; index < value.length() && keptCodePoints < maxCodePoints;) {
            int codePoint = value.codePointAt(index);
            index += Character.charCount(codePoint);
            if (Character.isWhitespace(codePoint) || Character.isISOControl(codePoint)) {
                pendingSpace = result.length() > 0;
                continue;
            }
            if (pendingSpace && keptCodePoints < maxCodePoints) {
                result.append(' ');
                keptCodePoints++;
                pendingSpace = false;
            }
            if (keptCodePoints >= maxCodePoints) break;
            result.appendCodePoint(codePoint);
            keptCodePoints++;
        }
        return result.toString().trim();
    }

    private void ensureConnected() {
        if (closeRequested.get() || activity == null || binding || bound || rpcConnection != null) return;

        Intent intent = new Intent(ACTION).setPackage(DISCORD_PACKAGE);
        try {
            if (appContext.getPackageManager().resolveService(intent, 0) == null) {
                Log.i(TAG, "Discord's Android RPC service is not available");
                return;
            }

            ServiceConnection candidate = new ServiceConnection() {
                @Override
                public void onServiceConnected(ComponentName name, IBinder binder) {
                    post(() -> handleServiceConnected(this, binder));
                }

                @Override
                public void onServiceDisconnected(ComponentName name) {
                    post(() -> handleServiceDisconnected(this));
                }
            };

            serviceConnection = candidate;
            binding = true;
            bound = appContext.bindService(intent, candidate, Context.BIND_AUTO_CREATE);
            if (!bound) {
                binding = false;
                serviceConnection = null;
                Log.w(TAG, "Could not bind to Discord's Android RPC service");
                scheduleRetry();
                return;
            }

            connectionTimeout = worker.schedule(() -> {
                if (serviceConnection == candidate && binding) {
                    Log.w(TAG, "Timed out waiting for Discord's RPC service");
                    tearDown(false);
                    scheduleRetry();
                }
            }, CONNECTION_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (SecurityException | IllegalArgumentException e) {
            binding = false;
            bound = false;
            serviceConnection = null;
            Log.w(TAG, "Discord's RPC service could not be bound", e);
            scheduleRetry();
        }
    }

    private void handleServiceConnected(ServiceConnection source, IBinder binder) {
        if (source != serviceConnection) return;
        cancelConnectionTimeout();
        binding = false;
        if (closeRequested.get()) {
            tearDown(true);
            return;
        }

        IDiscordRpcService service = IDiscordRpcService.Stub.asInterface(binder);
        if (service == null) {
            failConnection("Discord returned an invalid RPC service", null);
            return;
        }

        IDiscordRpcCallback nextCallback = new RpcCallback(source);
        callback = nextCallback;
        try {
            IDiscordRpcConnection nextConnection = service.connect(APPLICATION_ID, RPC_VERSION, nextCallback);
            if (source != serviceConnection) {
                if (nextConnection != null) nextConnection.disconnect();
                return;
            }
            if (nextConnection == null) {
                failConnection("Discord rejected the RPC handshake; check the application ID and sign-in", null);
                return;
            }
            rpcConnection = nextConnection;
            connectionTimeout = worker.schedule(() -> {
                if (source == serviceConnection && !ready && !closeRequested.get()) {
                    Log.w(TAG, "Timed out waiting for Discord's RPC handshake");
                    tearDown(false);
                    scheduleRetry();
                }
            }, CONNECTION_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (RemoteException | RuntimeException e) {
            failConnection("Could not establish the Discord RPC connection", e);
        }
    }

    private void handleServiceDisconnected(ServiceConnection source) {
        if (source != serviceConnection) return;
        if (!closeRequested.get()) Log.w(TAG, "Discord's RPC service disconnected");
        tearDown(false);
        scheduleRetry();
    }

    private void handleFrame(ServiceConnection source, IDiscordRpcCallback sourceCallback, String frame) {
        if (source != serviceConnection || sourceCallback != callback || closeRequested.get()) return;
        try {
            JSONObject envelope = new JSONObject(frame);
            String event = envelope.optString("evt", "");
            if ("READY".equals(event)) {
                cancelConnectionTimeout();
                ready = true;
                retries = 0;
                cancelRetry();
                sendActivity();
                return;
            }

            if ("ERROR".equals(event)) {
                JSONObject data = envelope.optJSONObject("data");
                String message = data == null ? "Unknown RPC error" : data.optString("message", "Unknown RPC error");
                Log.w(TAG, "Discord RPC error: " + cleanText(message, 160));
                return;
            }

            if ("SET_ACTIVITY".equals(envelope.optString("cmd", ""))
                    && activityNonce != null
                    && activityNonce.equals(envelope.optString("nonce", ""))) {
                Log.i(TAG, "Minecraft Rich Presence was accepted by Discord");
            }
        } catch (JSONException e) {
            Log.w(TAG, "Received an invalid Discord RPC frame", e);
        }
    }

    private void handleClose(ServiceConnection source, IDiscordRpcCallback sourceCallback, int code, String reason) {
        if (source != serviceConnection || sourceCallback != callback) return;
        Log.w(TAG, "Discord RPC closed (" + code + "): " + cleanText(reason, 160));
        tearDown(false);
        scheduleRetry();
    }

    private void sendActivity() {
        if (!ready || rpcConnection == null || activity == null || closeRequested.get()) return;
        try {
            String nonce = UUID.randomUUID().toString();
            JSONObject args = new JSONObject();
            args.put("pid", 0);
            args.put("activity", activity);

            JSONObject request = new JSONObject();
            request.put("cmd", "SET_ACTIVITY");
            request.put("args", args);
            request.put("nonce", nonce);

            activityNonce = nonce;
            rpcConnection.sendFrame(request.toString());
        } catch (RemoteException | JSONException e) {
            failConnection("Could not send the Minecraft activity to Discord", e);
        }
    }

    private static JSONObject createClearRequest() throws JSONException {
        JSONObject args = new JSONObject();
        args.put("pid", 0);
        args.put("activity", JSONObject.NULL);

        JSONObject request = new JSONObject();
        request.put("cmd", "SET_ACTIVITY");
        request.put("args", args);
        request.put("nonce", UUID.randomUUID().toString());
        return request;
    }

    private void failConnection(String message, Throwable error) {
        if (error == null) Log.w(TAG, message);
        else Log.w(TAG, message, error);
        tearDown(false);
        scheduleRetry();
    }

    private void scheduleRetry() {
        if (closeRequested.get() || activity == null || retries >= MAX_RETRIES) return;
        cancelRetry();
        retries++;
        long delayMs = Math.min(1_000L << retries, 15_000L);
        retryTask = worker.schedule(() -> {
            retryTask = null;
            ensureConnected();
        }, delayMs, TimeUnit.MILLISECONDS);
    }

    private void tearDown(boolean disconnect) {
        cancelConnectionTimeout();
        IDiscordRpcConnection oldRpcConnection = rpcConnection;
        ServiceConnection oldServiceConnection = serviceConnection;
        boolean wasBound = bound;

        rpcConnection = null;
        callback = null;
        serviceConnection = null;
        activityNonce = null;
        ready = false;
        binding = false;
        bound = false;

        if (disconnect && oldRpcConnection != null) {
            try {
                oldRpcConnection.disconnect();
            } catch (RemoteException e) {
                Log.w(TAG, "Discord RPC disconnect failed", e);
            }
        }
        if (wasBound && oldServiceConnection != null) {
            try {
                appContext.unbindService(oldServiceConnection);
            } catch (IllegalArgumentException e) {
                Log.w(TAG, "Discord RPC service was already unbound", e);
            }
        }
    }

    private void cancelRetry() {
        if (retryTask != null) {
            retryTask.cancel(false);
            retryTask = null;
        }
    }

    private void cancelConnectionTimeout() {
        if (connectionTimeout != null) {
            connectionTimeout.cancel(false);
            connectionTimeout = null;
        }
    }

    private void post(Runnable task) {
        worker.execute(() -> {
            try {
                task.run();
            } catch (RuntimeException e) {
                Log.e(TAG, "Discord RPC worker task failed", e);
            }
        });
    }

    private final class RpcCallback extends IDiscordRpcCallback.Stub {
        private final ServiceConnection owner;

        private RpcCallback(ServiceConnection owner) {
            this.owner = owner;
        }

        @Override
        public void onFrame(String frame) {
            if (frame == null) return;
            post(() -> handleFrame(owner, this, frame));
        }

        @Override
        public void onClose(int code, String reason) {
            post(() -> handleClose(owner, this, code, reason));
        }
    }
}
