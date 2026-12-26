package com.ptc.tweaknote9;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.view.Gravity;

/**
 * Artistic animated intro splash overlay for PTCtweaknote9 v2.0.0.
 * Features a glowing cosmic orb, rotating neon sweep ring, pulsing lightning icon,
 * and smooth fade/scale transition into the dashboard.
 */
public class SplashView extends FrameLayout {

    private final OrbitLogoView logoView;
    private final LinearLayout textCol;

    public SplashView(Context ctx, Runnable onFinished) {
        super(ctx);
        setBackgroundColor(Color.parseColor("#05070E"));
        setClickable(true);
        setFocusable(true);

        LinearLayout center = new LinearLayout(ctx);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        center.setLayoutParams(clp);

        logoView = new OrbitLogoView(ctx);
        int size = UiHelper.dp(ctx, 136);
        center.addView(logoView, new LinearLayout.LayoutParams(size, size));

        textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setGravity(Gravity.CENTER_HORIZONTAL);
        textCol.setPadding(0, UiHelper.dp(ctx, 18), 0, 0);
        textCol.setAlpha(0f);
        textCol.setTranslationY(UiHelper.dp(ctx, 18));

        TextView title = new TextView(ctx);
        title.setText("PTCtweaknote9");
        title.setTextSize(26f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.WHITE);
        textCol.addView(title);

        TextView sub = new TextView(ctx);
        sub.setText("⚡ Note9 Exynos 9810 • v2.0 🚀");
        sub.setTextSize(13f);
        sub.setTextColor(UiHelper.CYAN);
        sub.setPadding(0, UiHelper.dp(ctx, 4), 0, 0);
        textCol.addView(sub);

        center.addView(textCol);
        addView(center);

        startIntro(onFinished);
    }

    private void startIntro(Runnable onFinished) {
        logoView.setScaleX(0.6f);
        logoView.setScaleY(0.6f);
        logoView.setAlpha(0f);
        logoView.animate()
                .scaleX(1f).scaleY(1f).alpha(1f)
                .setDuration(420L)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        textCol.animate()
                .alpha(1f).translationY(0f)
                .setStartDelay(200L)
                .setDuration(380L)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        postDelayed(() -> animate()
                .alpha(0f).scaleX(1.06f).scaleY(1.06f)
                .setDuration(320L)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        logoView.stopAnim();
                        if (onFinished != null) onFinished.run();
                    }
                }).start(), 1080L);
    }

    private static final class OrbitLogoView extends android.view.View {
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint discPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint boltPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path boltPath = new Path();
        private final RectF ringRect = new RectF();
        private ValueAnimator rotator;
        private float angle = 0f;

        OrbitLogoView(Context ctx) {
            super(ctx);
            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeWidth(UiHelper.dp(ctx, 5));
            ringPaint.setStrokeCap(Paint.Cap.ROUND);
            discPaint.setColor(Color.parseColor("#111933"));
            boltPaint.setColor(UiHelper.CYAN);
            boltPaint.setStyle(Paint.Style.FILL);

            rotator = ValueAnimator.ofFloat(0f, 360f);
            rotator.setDuration(1400L);
            rotator.setRepeatCount(ValueAnimator.INFINITE);
            rotator.setInterpolator(new LinearInterpolator());
            rotator.addUpdateListener(a -> {
                angle = (float) a.getAnimatedValue();
                invalidate();
            });
            rotator.start();
        }

        void stopAnim() {
            if (rotator != null) rotator.cancel();
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            float cx = w / 2f, cy = h / 2f;
            float r = Math.min(w, h) * 0.42f;
            ringRect.set(cx - r, cy - r, cx + r, cy + r);

            glowPaint.setShader(new RadialGradient(cx, cy, Math.min(w, h) * 0.5f,
                    new int[]{Color.argb(110, 56, 189, 248), Color.argb(40, 139, 92, 246), Color.TRANSPARENT},
                    new float[]{0.2f, 0.6f, 1f}, Shader.TileMode.CLAMP));

            ringPaint.setShader(new SweepGradient(cx, cy,
                    new int[]{UiHelper.CYAN, UiHelper.VIOLET, UiHelper.EMERALD, UiHelper.CYAN},
                    new float[]{0f, 0.35f, 0.7f, 1f}));

            boltPath.reset();
            boltPath.moveTo(cx + r * 0.14f, cy - r * 0.55f);
            boltPath.lineTo(cx - r * 0.38f, cy + r * 0.08f);
            boltPath.lineTo(cx - r * 0.02f, cy + r * 0.08f);
            boltPath.lineTo(cx - r * 0.14f, cy + r * 0.55f);
            boltPath.lineTo(cx + r * 0.38f, cy - r * 0.08f);
            boltPath.lineTo(cx + r * 0.02f, cy - r * 0.08f);
            boltPath.close();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float r = Math.min(getWidth(), getHeight()) * 0.35f;
            canvas.drawCircle(cx, cy, Math.min(getWidth(), getHeight()) * 0.5f, glowPaint);

            canvas.save();
            canvas.rotate(angle, cx, cy);
            canvas.drawArc(ringRect, 0f, 290f, false, ringPaint);
            canvas.restore();

            canvas.drawCircle(cx, cy, r, discPaint);
            canvas.drawPath(boltPath, boltPaint);
        }
    }
}
