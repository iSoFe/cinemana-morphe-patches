package app.template.extension;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.audiofx.LoudnessEnhancer;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;

/**
 * Vertical swipes on the player: right half = volume (up to 150% when the audio session is reachable),
 * left half = brightness (swiping below the minimum switches to automatic brightness).
 */
@SuppressWarnings("unused")
public final class SwipeGestures {
    private static final float EDGE_MARGIN_DP = 28f;
    /** Fraction of the view height that changes the value by 100%. */
    private static final float SWIPE_RANGE = 0.8f;
    private static final boolean ALLOW_VOLUME_BOOST = true;
    private static final float MAX_LEVEL_WITH_BOOST = 1.5f;
    private static final int MILLIBELS_PER_BOOST_PERCENT = 7;
    private static final float AUTO_BRIGHTNESS_LEVEL = -0.08f;
    private static final long INDICATOR_HIDE_DELAY_MS = 800L;

    private static final int MODE_NONE = 0;
    private static final int MODE_IGNORED = 1;
    private static final int MODE_VOLUME = 2;
    private static final int MODE_BRIGHTNESS = 3;

    private static final Handler HANDLER = new Handler(Looper.getMainLooper());

    private static long gestureStart = -1L;
    private static int mode = MODE_NONE;
    private static float level;

    private static LoudnessEnhancer enhancer;
    private static int enhancerSession = -1;
    private static int boostPercent = 0;

    private static WeakReference<TextView> indicatorRef = new WeakReference<TextView>(null);

    private static final Runnable HIDE_INDICATOR = new Runnable() {
        @Override
        public void run() {
            TextView tv = indicatorRef.get();
            if (tv != null) tv.setVisibility(View.GONE);
        }
    };

    private SwipeGestures() {
    }

    /** Called from CinemanaPlayerView.onScroll. Returns true when the swipe was used. */
    public static boolean onScroll(View view, MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
        try {
            if (e1 == null || e2 == null || e2.getPointerCount() > 1) return false;

            if (e1.getEventTime() != gestureStart) {
                gestureStart = e1.getEventTime();
                mode = startGesture(view, e1, e2);
            }

            if (mode == MODE_VOLUME || mode == MODE_BRIGHTNESS) {
                float height = view.getHeight() * SWIPE_RANGE;
                if (height <= 0f) return false;
                float delta = distanceY / height;
                if (mode == MODE_VOLUME) {
                    changeVolume(view, delta);
                } else {
                    changeBrightness(view, delta);
                }
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static int startGesture(View view, MotionEvent e1, MotionEvent e2) {
        float margin = dp(view, EDGE_MARGIN_DP);
        float x = e1.getX();
        int width = view.getWidth();
        if (x < margin || x > width - margin) return MODE_IGNORED;

        float dx = Math.abs(e2.getX() - e1.getX());
        float dy = Math.abs(e2.getY() - e1.getY());
        if (dy <= dx) return MODE_IGNORED;

        if (x < width / 2f) {
            Activity activity = findActivity(view.getContext());
            if (activity == null) return MODE_IGNORED;
            float current = activity.getWindow().getAttributes().screenBrightness;
            level = current < 0f ? systemBrightness(view.getContext()) : current;
            return MODE_BRIGHTNESS;
        }

        AudioManager am = (AudioManager) view.getContext().getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return MODE_IGNORED;
        int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        float base = max > 0 ? am.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) max : 0f;
        level = base >= 1f && boostPercent > 0 ? 1f + boostPercent / 100f : base;
        return MODE_VOLUME;
    }

    private static void changeVolume(View view, float delta) {
        AudioManager am = (AudioManager) view.getContext().getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return;

        boolean boostOk = ALLOW_VOLUME_BOOST && ensureEnhancer(view);
        float maxLevel = boostOk ? MAX_LEVEL_WITH_BOOST : 1f;
        level = Math.max(0f, Math.min(maxLevel, level + delta));

        int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        am.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(Math.min(level, 1f) * max), 0);

        boostPercent = Math.round(Math.max(0f, level - 1f) * 100f);
        applyBoost(boostPercent);

        showIndicator(view, "Volume " + Math.round(level * 100f) + "%");
    }

    private static void changeBrightness(View view, float delta) {
        Activity activity = findActivity(view.getContext());
        if (activity == null) return;

        level = Math.max(AUTO_BRIGHTNESS_LEVEL, Math.min(1f, level + delta));
        Window window = activity.getWindow();
        WindowManager.LayoutParams params = window.getAttributes();

        String text;
        if (level < 0f) {
            params.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
            text = "Brightness: Auto";
        } else {
            float value = Math.max(0.01f, level);
            params.screenBrightness = value;
            text = "Brightness " + Math.round(value * 100f) + "%";
        }
        window.setAttributes(params);
        showIndicator(view, text);
    }

    private static float systemBrightness(Context context) {
        try {
            int value = Settings.System.getInt(context.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS);
            return Math.max(0.01f, Math.min(1f, value / 255f));
        } catch (Throwable t) {
            return 0.5f;
        }
    }

    // ---------------------------------------------------------------- volume boost

    private static int audioSessionId(View view) {
        try {
            Object player = call(view, "getPlayer");
            if (player == null) return 0;
            Object id = call(player, "getAudioSessionId");
            return id instanceof Integer ? (Integer) id : 0;
        } catch (Throwable t) {
            return 0;
        }
    }

    private static Object call(Object target, String name) throws Exception {
        Class<?> type = target.getClass();
        while (type != null) {
            try {
                Method method = type.getDeclaredMethod(name);
                method.setAccessible(true);
                return method.invoke(target);
            } catch (NoSuchMethodException ignored) {
                type = type.getSuperclass();
            }
        }
        throw new NoSuchMethodException(name);
    }

    private static boolean ensureEnhancer(View view) {
        int session = audioSessionId(view);
        if (session == 0) return false;
        if (enhancer != null && enhancerSession == session) return true;
        try {
            if (enhancer != null) enhancer.release();
        } catch (Throwable ignored) {
        }
        try {
            enhancer = new LoudnessEnhancer(session);
            enhancerSession = session;
            return true;
        } catch (Throwable t) {
            enhancer = null;
            enhancerSession = -1;
            return false;
        }
    }

    private static void applyBoost(int percent) {
        if (enhancer == null) return;
        try {
            if (percent > 0) {
                enhancer.setTargetGain(percent * MILLIBELS_PER_BOOST_PERCENT);
                enhancer.setEnabled(true);
            } else {
                enhancer.setEnabled(false);
            }
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- UI helpers

    private static void showIndicator(View view, String text) {
        if (!(view instanceof ViewGroup)) return;
        ViewGroup parent = (ViewGroup) view;

        TextView tv = indicatorRef.get();
        if (tv == null || tv.getParent() != parent) {
            tv = new TextView(view.getContext());
            tv.setTextColor(Color.WHITE);
            tv.setTextSize(16f);
            int h = dp(view, 16f);
            int v = dp(view, 8f);
            tv.setPadding(h, v, h, v);
            GradientDrawable background = new GradientDrawable();
            background.setColor(0xB3000000);
            background.setCornerRadius(dp(view, 20f));
            tv.setBackground(background);
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            params.topMargin = dp(view, 48f);
            parent.addView(tv, params);
            indicatorRef = new WeakReference<TextView>(tv);
        }

        tv.setText(text);
        tv.setVisibility(View.VISIBLE);
        tv.bringToFront();
        HANDLER.removeCallbacks(HIDE_INDICATOR);
        HANDLER.postDelayed(HIDE_INDICATOR, INDICATOR_HIDE_DELAY_MS);
    }

    private static Activity findActivity(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity) return (Activity) context;
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }

    private static int dp(View view, float value) {
        return (int) (value * view.getResources().getDisplayMetrics().density + 0.5f);
    }
}
