package git.artdeell.mojo.fragments.dashboard;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import git.artdeell.mojo.BuildConfig;

public final class VortexUpdates {
    public static final String RELEASES = "https://github.com/CruzBits64/VortexBit/releases";
    private static final String API = "https://api.github.com/repos/CruzBits64/VortexBit/releases/latest";
    private static final Pattern TAG = Pattern.compile("build-([1-9][0-9]{0,9})");
    private static final String ASSET = assetFor(BuildConfig.BUILD_TYPE, BuildConfig.FLAVOR);
    private static final long REFRESH_INTERVAL = 12 * 60 * 60 * 1000L;
    private static final long RETRY_INTERVAL = 30 * 60 * 1000L;
    private static final int MAX_BYTES = 512 * 1024;
    private static final int MAX_NOTES = 3000;

    private VortexUpdates() {}

    public static final class Release {
        public final int build;
        public final String notes;

        Release(int build, String notes) {
            this.build = build;
            this.notes = notes;
        }

        public String page() {
            return RELEASES + "/tag/build-" + build;
        }
    }

    public static final class Check {
        @Nullable public final Release release;
        public final boolean failed;

        Check(@Nullable Release release, boolean failed) {
            this.release = release;
            this.failed = failed;
        }
    }

    private static String assetFor(String type, String flavor) {
        if (!"full".equals(flavor) && !"noruntime".equals(flavor)) return "";
        if ("debug".equals(type)) return "full".equals(flavor) ? "BC-Launcher-full.apk" : "BC-Launcher-no-runtime.apk";
        if ("pubRelease".equals(type)) return "vortexbit-release-" + flavor + ".apk";
        return "";
    }

    private static SharedPreferences state(Context app) {
        return app.getSharedPreferences("vortex_update_state_" + ASSET, Context.MODE_PRIVATE);
    }

    @Nullable
    public static Release cached(Context app) {
        if (ASSET.isEmpty()) return null;
        SharedPreferences prefs = state(app);
        int version = prefs.getInt("build", 0);
        return version > BuildConfig.VERSION_CODE ? new Release(version, prefs.getString("notes", "")) : null;
    }

    public static boolean isDismissed(Context app, Release release) {
        return state(app).getInt("dismissed", 0) == release.build;
    }

    public static void dismiss(Context app, Release release) {
        state(app).edit().putInt("dismissed", release.build).apply();
    }

    public static synchronized Check check(Context app, boolean manual) {
        if (ASSET.isEmpty()) return new Check(null, false);
        SharedPreferences prefs = state(app);
        long now = System.currentTimeMillis();
        long age = now - prefs.getLong("checked", 0);
        boolean previousFailed = prefs.getBoolean("failed", false);
        if (!manual && age >= 0 && age < (previousFailed ? RETRY_INTERVAL : REFRESH_INTERVAL)) {
            return new Check(cached(app), previousFailed);
        }
        try {
            Release release = fetch();
            SharedPreferences.Editor edit = prefs.edit().putLong("checked", now).putBoolean("failed", false);
            if (release == null) edit.remove("build").remove("notes");
            else edit.putInt("build", release.build).putString("notes", release.notes);
            edit.apply();
            return new Check(release, false);
        } catch (IOException | JSONException | SecurityException e) {
            prefs.edit().putLong("checked", now).putBoolean("failed", true).apply();
            return new Check(cached(app), true);
        }
    }

    @Nullable
    private static Release fetch() throws IOException, JSONException {
        HttpURLConnection connection = (HttpURLConnection) new URL(API).openConnection();
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(5000);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("Accept", "application/vnd.github+json");
        connection.setRequestProperty("User-Agent", "BC-Launcher-UpdateCheck");
        try {
            int status = connection.getResponseCode();
            if (status == HttpURLConnection.HTTP_NOT_FOUND) return null;
            if (status != HttpURLConnection.HTTP_OK || connection.getContentLength() > MAX_BYTES) {
                throw new IOException("Release metadata unavailable: " + status);
            }
            try (InputStream input = connection.getInputStream()) {
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    if (output.size() + read > MAX_BYTES) throw new IOException("Release metadata too large");
                    output.write(buffer, 0, read);
                }
                return parse(new JSONObject(output.toString("UTF-8")), BuildConfig.VERSION_CODE, ASSET);
            }
        } finally {
            connection.disconnect();
        }
    }

    @Nullable
    static Release parse(JSONObject json, int installed, String assetName) throws JSONException {
        if (json.optBoolean("draft") || json.optBoolean("prerelease") || assetName.isEmpty()) return null;
        Matcher tag = TAG.matcher(json.getString("tag_name"));
        if (!tag.matches()) return null;
        long build = Long.parseLong(tag.group(1));
        if (build <= installed || build > Integer.MAX_VALUE) return null;
        JSONArray assets = json.optJSONArray("assets");
        if (assets == null) return null;
        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.optJSONObject(i);
            if (asset == null || !assetName.equals(asset.optString("name"))
                    || !"uploaded".equals(asset.optString("state")) || asset.optLong("size") <= 0) continue;
            String notes = json.isNull("body") ? "" : json.optString("body").trim();
            return new Release((int) build, notes.length() <= MAX_NOTES ? notes : notes.substring(0, MAX_NOTES) + "…");
        }
        return null;
    }
}
