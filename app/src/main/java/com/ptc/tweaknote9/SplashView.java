package com.ptc.tweaknote9;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;

/**
 * Animated Cosmic AMOLED splash intro featuring a Lavender Purple
 * Galaxy Note9 rear-view silhouette + rotating neon ring + PTC emblem.
 */
public final class SplashView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float angle = 0f;
    private float intro = 0f; // 0..1
    private ValueAnimator rotAnim;
    private ValueAnimator introAnim;

    public SplashView(Context ctx, final Runnable onFinish) {
        super(ctx);
        setBackgroundColor(Color.parseColor("#05070E"));

        rotAnim = ValueAnimator.ofFloat(0f, 360f);
        rotAnim.setDuration(1500);
        rotAnim.setRepeatCount(ValueAnimator.INFINITE);
        rotAnim.setInterpolator(new LinearInterpolator());
        rotAnim.addUpdateListener(a -> {
            angle = (float) a.getAnimatedValue();
            invalidate();
        });
        rotAnim.start();

        introAnim = ValueAnimator.ofFloat(0f, 1f);
        introAnim.setDuration(850);
        introAnim.setInterpolator(new DecelerateInterpolator(2f));
        introAnim.addUpdateListener(a -> {
            intro = (float) a.getAnimatedValue();
            invalidate();
        });
        introAnim.start();

        postDelayed(() -> {
            stop();
            animate().alpha(0f).setDuration(300).withEndAction(() -> {
                setVisibility(View.GONE);
                if (onFinish != null) onFinish.run();
            }).start();
        }, 1250);
    }

    public void stop() {
        if (rotAnim != null) rotAnim.cancel();
        if (introAnim != null) introAnim.cancel();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) return;
        float cx = w / 2f;
        float cy = h * 0.44f;

        // Deep cosmic glow background
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(
                cx, cy, Math.max(w, h) * 0.55f,
                new int[]{Color.parseColor("#3B1C6E"), Color.parseColor("#111738"), Color.parseColor("#05070E")},
                new float[]{0f, 0.45f, 1f},
                Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);

        // Rotating neon sweep ring
        float ringR = UiHelper.dp(getContext(), 94) * (0.75f + 0.25f * intro);
        canvas.save();
        canvas.rotate(angle, cx, cy);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(UiHelper.dp(getContext(), 4.5f));
        paint.setShader(new SweepGradient(cx, cy,
                new int[]{Color.TRANSPARENT, Color.parseColor("#22D3EE"), Color.parseColor("#C084FC"), Color.parseColor("#A855F7"), Color.TRANSPARENT},
                new float[]{0f, 0.28f, 0.55f, 0.78f, 1f}));
        canvas.drawCircle(cx, cy, ringR, paint);
        paint.setShader(null);
        canvas.restore();

        // Lavender Purple Galaxy Note9 rear-view body
        float scale = 0.6f + 0.4f * intro;
        float bodyW = UiHelper.dp(getContext(), 76) * scale;
        float bodyH = UiHelper.dp(getContext(), 144) * scale;
        float bodyR = UiHelper.dp(getContext(), 15) * scale;
        rect.set(cx - bodyW / 2f, cy - bodyH / 2f, cx + bodyW / 2f, cy + bodyH / 2f);

        // Soft outer aura
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#44C084FC"));
        rect.inset(-UiHelper.dp(getContext(), 6), -UiHelper.dp(getContext(), 6));
        canvas.drawRoundRect(rect, bodyR + 8, bodyR + 8, paint);
        rect.inset(UiHelper.dp(getContext(), 6), UiHelper.dp(getContext(), 6));

        // Lavender glass back
        paint.setShader(new LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                Color.parseColor("#D8B4FE"),
                Color.parseColor("#7E22CE"),
                Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, bodyR, bodyR, paint);
        paint.setShader(null);

        // Frame border
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(UiHelper.dp(getContext(), 1.6f));
        paint.setColor(Color.parseColor("#F3E8FF"));
        canvas.drawRoundRect(rect, bodyR, bodyR, paint);

        // Horizontal dual camera housing (iconic Note9 rear)
        float camW = bodyW * 0.68f;
        float camH = UiHelper.dp(getContext(), 18) * scale;
        float camTop = rect.top + UiHelper.dp(getContext(), 16) * scale;
        RectF camRect = new RectF(cx - camW / 2f, camTop, cx + camW / 2f, camTop + camH);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#11131C"));
        canvas.drawRoundRect(camRect, camH / 2.2f, camH / 2.2f, paint);

        // Lenses + LED flash
        float lensR = camH * 0.30f;
        paint.setColor(Color.parseColor("#2E3A5C"));
        canvas.drawCircle(camRect.left + camW * 0.25f, camRect.centerY(), lensR, paint);
        canvas.drawCircle(camRect.left + camW * 0.56f, camRect.centerY(), lensR, paint);
        paint.setColor(Color.parseColor("#FEF08A"));
        canvas.drawCircle(camRect.left + camW * 0.82f, camRect.centerY(), lensR * 0.62f, paint);

        // Centered fingerprint sensor below camera
        float fpW = bodyW * 0.28f;
        float fpH = UiHelper.dp(getContext(), 8) * scale;
        float fpTop = camRect.bottom + UiHelper.dp(getContext(), 6) * scale;
        RectF fpRect = new RectF(cx - fpW / 2f, fpTop, cx + fpW / 2f, fpTop + fpH);
        paint.setColor(Color.parseColor("#6B21A8"));
        canvas.drawRoundRect(fpRect, fpH / 2f, fpH / 2f, paint);

        // S Pen yellow accent bar peeking right edge
        float penW = UiHelper.dp(getContext(), 4) * scale;
        float penTop = rect.top + bodyH * 0.22f;
        float penBot = rect.bottom - bodyH * 0.14f;
        RectF penRect = new RectF(rect.right + UiHelper.dp(getContext(), 5) * scale, penTop,
                rect.right + UiHelper.dp(getContext(), 5) * scale + penW, penBot);
        paint.setColor(Color.parseColor("#FACC15"));
        canvas.drawRoundRect(penRect, penW / 2f, penW / 2f, paint);

        // Bold PTC emblem on the Lavender back
        paint.setColor(Color.WHITE);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(UiHelper.dp(getContext(), 20) * scale);
        paint.setAlpha((int) (255 * intro));
        canvas.drawText("PTC", cx, cy + UiHelper.dp(getContext(), 24) * scale, paint);

        // App Title & Tagline below ring
        float textY = cy + ringR + UiHelper.dp(getContext(), 44) - (1f - intro) * UiHelper.dp(getContext(), 16);
        paint.setTextSize(UiHelper.dp(getContext(), 25));
        paint.setColor(Color.parseColor("#F8FAFC"));
        paint.setAlpha((int) (255 * intro));
        canvas.drawText("PTCtweaknote9", cx, textY, paint);

        paint.setTextSize(UiHelper.dp(getContext(), 12.5f));
        paint.setTypeface(Typeface.DEFAULT);
        paint.setColor(Color.parseColor("#C084FC"));
        canvas.drawText("v3.1.0 • Cosmic AMOLED • Exynos 9810", cx, textY + UiHelper.dp(getContext(), 22), paint);
    }
}
