package git.artdeell.mojo.prefs;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.WebView;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;

import androidx.appcompat.view.WindowCallbackWrapper;

import java.util.HashSet;
import java.util.Set;

import git.artdeell.mojo.R;

public final class LauncherSounds {
    public static final String ENABLED = "launcher_sounds_enabled";
    public static final String ON_PLAY = "launcher_sounds_on_play";
    public static final String EFFECT = "launcher_sounds_effect";
    public static final String VOLUME = "launcher_sounds_volume";
    public static final int DEFAULT_VOLUME = 55;

    public enum Effect {
        BUBBLE_POP(R.string.frost_sound_bubble_pop, R.raw.ui_bubble_pop),
        SOFT_BUBBLE(R.string.frost_sound_soft_bubble, R.raw.ui_soft_bubble),
        DOUBLE_BUBBLE(R.string.frost_sound_double_bubble, R.raw.ui_double_bubble),
        WATER_DROP(R.string.frost_sound_water_drop, R.raw.ui_water_drop),
        ICE_TICK(R.string.frost_sound_ice_tick, R.raw.ui_ice_tick),
        GLASS_CHIME(R.string.frost_sound_glass_chime, R.raw.ui_glass_chime),
        WOOD_TAP(R.string.frost_sound_wood_tap, R.raw.ui_wood_tap),
        PIXEL_BLIP(R.string.frost_sound_pixel_blip, R.raw.ui_pixel_blip),
        ORBIT(R.string.frost_sound_orbit, R.raw.ui_orbit),
        ARCADE(R.string.frost_sound_arcade, R.raw.ui_arcade),
        SOFT_CLICK(R.string.frost_sound_soft_click, R.raw.ui_soft_click),
        SPARKLE(R.string.frost_sound_sparkle, R.raw.ui_sparkle);

        public final int title;
        final int raw;

        Effect(int title, int raw) {
            this.title = title;
            this.raw = raw;
        }
    }

    private final Context mApp;
    private final AudioManager mAudio;
    private final int mSlop;
    private final int[] mSamples = new int[Effect.values().length];
    private final Set<Integer> mLoaded = new HashSet<>();
    private SoundPool mPool;
    private int mPending;
    private long mPendingUntil;
    private int mLastSample;
    private long mLastPlayed;

    public LauncherSounds(Context context) {
        mApp = context.getApplicationContext();
        mAudio = (AudioManager) mApp.getSystemService(Context.AUDIO_SERVICE);
        mSlop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    public void start() {
        if (mPool != null) return;
        mPool = new SoundPool.Builder().setMaxStreams(2)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .build();
        mPool.setOnLoadCompleteListener((pool, sample, status) -> {
            if (pool != mPool || status != 0) return;
            mLoaded.add(sample);
            if (mPending == sample && SystemClock.uptimeMillis() <= mPendingUntil) playSample(sample);
        });
        for (Effect effect : Effect.values()) mSamples[effect.ordinal()] = mPool.load(mApp, effect.raw, 1);
    }

    public void stop() {
        if (mPool == null) return;
        mPool.release();
        mPool = null;
        mLoaded.clear();
        mPending = mLastSample = 0;
    }

    public static Effect selected() {
        return fromName(preferences().getString(EFFECT, Effect.BUBBLE_POP.name()));
    }

    public static Effect fromName(String name) {
        try {
            return Effect.valueOf(name);
        } catch (IllegalArgumentException | NullPointerException e) {
            return Effect.BUBBLE_POP;
        }
    }

    private static SharedPreferences preferences() {
        return LauncherPreferences.DEFAULT_PREF;
    }

    public void preview(Effect effect) {
        if (mPool == null || !canPlay()) return;
        int sample = mSamples[effect.ordinal()];
        if (sample == 0) return;
        if (mLoaded.contains(sample)) {
            playSample(sample);
        } else {
            mPending = sample;
            mPendingUntil = SystemClock.uptimeMillis() + 650;
        }
    }

    private boolean canPlay() {
        return mAudio != null && mAudio.getRingerMode() == AudioManager.RINGER_MODE_NORMAL;
    }

    private void playSample(int sample) {
        mPending = 0;
        if (!canPlay()) return;
        long now = SystemClock.uptimeMillis();
        if (mLastSample == sample && now - mLastPlayed < 60) return;
        float volume = Math.max(0, Math.min(100, preferences().getInt(VOLUME, DEFAULT_VOLUME))) / 100f;
        if (volume == 0) return;
        mPool.play(sample, volume, volume, 1, 0, 1f);
        mLastSample = sample;
        mLastPlayed = now;
    }

    private void playFor(View target) {
        if (target != null && preferences().getBoolean(ENABLED, true)
                && (target.getId() != R.id.play_button || preferences().getBoolean(ON_PLAY, true))) {
            preview(selected());
        }
    }

    public void bind(Window window) {
        if (!(window.getCallback() instanceof SoundWindowCallback) && window.getCallback() != null) {
            window.setCallback(new SoundWindowCallback(window));
        }
    }

    private final class SoundWindowCallback extends WindowCallbackWrapper {
        private final Window mWindow;
        private final Rect mBounds = new Rect();
        private final int[] mPosition = new int[2];
        private View mTarget;
        private float mDownX;
        private float mDownY;

        SoundWindowCallback(Window window) {
            super(window.getCallback());
            mWindow = window;
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent event) {
            View target = null;
            View root = mWindow.getDecorView();
            root.getLocationOnScreen(mPosition);
            float x = event.getRawX() - mPosition[0];
            float y = event.getRawY() - mPosition[1];
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    mDownX = x;
                    mDownY = y;
                    mTarget = findTarget(root, Math.round(x), Math.round(y));
                    if (mTarget != null) mTarget.setSoundEffectsEnabled(false);
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (moved(x, y)) mTarget = null;
                    break;
                case MotionEvent.ACTION_UP:
                    if (mTarget != null && !moved(x, y)
                            && (!mTarget.isLongClickable() || event.getEventTime() - event.getDownTime() < ViewConfiguration.getLongPressTimeout())
                            && mTarget == findTarget(root, Math.round(x), Math.round(y))) {
                        target = mTarget;
                    }
                    mTarget = null;
                    break;
                case MotionEvent.ACTION_POINTER_DOWN:
                case MotionEvent.ACTION_CANCEL:
                    mTarget = null;
                    break;
                default:
                    break;
            }
            boolean handled = super.dispatchTouchEvent(event);
            if (handled) playFor(target);
            return handled;
        }

        @Override
        public boolean dispatchKeyEvent(KeyEvent event) {
            int key = event.getKeyCode();
            View focused = mWindow.getDecorView().findFocus();
            boolean activates = (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER
                    || key == KeyEvent.KEYCODE_NUMPAD_ENTER || key == KeyEvent.KEYCODE_BUTTON_A) && isAction(focused);
            if (activates) focused.setSoundEffectsEnabled(false);
            boolean handled = super.dispatchKeyEvent(event);
            if (handled && activates && event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) {
                playFor(focused);
            }
            return handled;
        }

        private boolean moved(float x, float y) {
            float dx = x - mDownX;
            float dy = y - mDownY;
            return dx * dx + dy * dy > mSlop * mSlop;
        }

        private View findTarget(View view, int x, int y) {
            if (view.getVisibility() != View.VISIBLE || !view.isEnabled() || view.getAlpha() <= 0
                    || !view.getGlobalVisibleRect(mBounds) || !mBounds.contains(x, y)
                    || view instanceof EditText || view instanceof SeekBar || view instanceof WebView) return null;
            View best = null;
            float top = Float.NEGATIVE_INFINITY;
            if (view instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) view;
                for (int i = group.getChildCount() - 1; i >= 0; i--) {
                    View child = group.getChildAt(i);
                    if (child.getZ() <= top) continue;
                    View candidate = findTarget(child, x, y);
                    if (candidate != null) {
                        best = candidate;
                        top = child.getZ();
                    }
                }
            }
            if (best != null) return best;
            if (isAction(view)) return view;
            if (view instanceof AbsListView) {
                AbsListView list = (AbsListView) view;
                if (list.getOnItemClickListener() != null && list.getGlobalVisibleRect(mBounds)
                        && list.pointToPosition(x - mBounds.left, y - mBounds.top) != AdapterView.INVALID_POSITION) return view;
            }
            return null;
        }
    }

    private static boolean isAction(View view) {
        return view != null && view.isEnabled() && !(view instanceof EditText)
                && (view.hasOnClickListeners() || view instanceof CompoundButton || view instanceof Spinner);
    }
}
