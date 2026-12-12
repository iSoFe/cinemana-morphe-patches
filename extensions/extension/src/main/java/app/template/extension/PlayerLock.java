package app.template.extension;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

@SuppressWarnings("unused")
public final class PlayerLock {
    private static final long UNLOCK_BUTTON_TIMEOUT_MS = 3000L;
    private static final int MAX_ATTEMPTS = 30;

    private PlayerLock() {
    }

    /** Called when the player screen resumes. Finds the lock button and wires it. */
    public static void attach(final Activity activity) {
        tryAttach(activity, 0);
    }

    private static void tryAttach(final Activity activity, final int attempt) {
        try {
            int id = activity.getResources().getIdentifier("player_lock", "id", activity.getPackageName());
            View button = id == 0 ? null : activity.findViewById(id);
            if (button instanceof ImageView) {
                ImageView image = (ImageView) button;
                image.setImageDrawable(new LockIcon(false));
                image.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        lock(activity);
                    }
                });
                return;
            }
        } catch (Exception ignored) {
        }
        if (attempt < MAX_ATTEMPTS) {
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    tryAttach(activity, attempt + 1);
                }
            }, 250L);
        }
    }

    private static int dp(Activity activity, int value) {
        return (int) (value * activity.getResources().getDisplayMetrics().density + 0.5f);
    }

    private static void lock(final Activity activity) {
        try {
            final FrameLayout overlay = new FrameLayout(activity);
            overlay.setClickable(true);

            final ImageView unlock = new ImageView(activity);
            int pad = dp(activity, 14);
            unlock.setPadding(pad, pad, pad, pad);
            unlock.setImageDrawable(new LockIcon(true));
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(0x99000000);
            unlock.setBackground(circle);

            int size = dp(activity, 56);
            FrameLayout.LayoutParams params =
                    new FrameLayout.LayoutParams(size, size, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            params.bottomMargin = dp(activity, 56);
            overlay.addView(unlock, params);

            final Handler handler = new Handler(Looper.getMainLooper());
            final Runnable hideUnlock = new Runnable() {
                @Override
                public void run() {
                    unlock.setVisibility(View.INVISIBLE);
                }
            };

            // Any tap while locked only shows the unlock button for a few seconds.
            overlay.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    unlock.setVisibility(View.VISIBLE);
                    handler.removeCallbacks(hideUnlock);
                    handler.postDelayed(hideUnlock, UNLOCK_BUTTON_TIMEOUT_MS);
                }
            });

            unlock.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    handler.removeCallbacks(hideUnlock);
                    ViewGroup parent = (ViewGroup) overlay.getParent();
                    if (parent != null) parent.removeView(overlay);
                }
            });

            activity.addContentView(overlay, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            unlock.setVisibility(View.VISIBLE);
            handler.postDelayed(hideUnlock, UNLOCK_BUTTON_TIMEOUT_MS);
        } catch (Exception ignored) {
        }
    }

    /** A simple white padlock, closed or open, drawn in code so no resource files are needed. */
    private static final class LockIcon extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean open;

        LockIcon(boolean open) {
            this.open = open;
            paint.setColor(Color.WHITE);
        }

        @Override
        public void draw(Canvas canvas) {
            float s = Math.min(getBounds().width(), getBounds().height());
            float cx = getBounds().exactCenterX();
            float cy = getBounds().exactCenterY();

            float bodyW = s * 0.64f;
            float bodyH = s * 0.44f;
            float bodyLeft = cx - bodyW / 2f;
            float bodyTop = cy - bodyH / 2f + s * 0.14f;

            paint.setStyle(Paint.Style.FILL);
            canvas.drawRoundRect(new RectF(bodyLeft, bodyTop, bodyLeft + bodyW, bodyTop + bodyH),
                    s * 0.07f, s * 0.07f, paint);

            float r = bodyW * 0.30f;
            float arcTop = bodyTop - r * 1.4f;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(s * 0.10f);
            paint.setStrokeCap(Paint.Cap.ROUND);

            Path path = new Path();
            path.moveTo(cx - r, bodyTop);
            path.lineTo(cx - r, arcTop + r);
            path.arcTo(new RectF(cx - r, arcTop, cx + r, arcTop + 2f * r), 180f, 180f);
            path.lineTo(cx + r, open ? bodyTop - r * 0.9f : bodyTop);
            canvas.drawPath(path, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
