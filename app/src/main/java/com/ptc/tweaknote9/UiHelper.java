package com.ptc.tweaknote9;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class UiHelper {
    public static boolean DARK = true;

    public static int BG;
    public static int SURFACE;
    public static int SURFACE_ALT;
    public static int NAV_BG;
    public static int BORDER;
    public static int TEXT_PRIMARY;
    public static int TEXT_MUTED;
    public static int CYAN;
    public static int VIOLET;
    public static int LAVENDER;
    public static int EMERALD;
    public static int AMBER;
    public static int ROSE;
    public static int TOGGLE_OFF_TRACK;
    public static int TOGGLE_OFF_BORDER;
    public static int TOGGLE_OFF_THUMB;
    public static int BAR_TRACK;

    static {
        applyTheme(true);
    }

    private UiHelper() {}

    public static void applyTheme(boolean dark) {
        DARK = dark;
        if (dark) {
            BG = Color.parseColor("#05070E");
            SURFACE = Color.parseColor("#0D1220");
            SURFACE_ALT = Color.parseColor("#141C33");
            NAV_BG = Color.parseColor("#090D18");
            BORDER = Color.parseColor("#253358");
            TEXT_PRIMARY = Color.parseColor("#F8FAFC");
            TEXT_MUTED = Color.parseColor("#94A3B8");
            CYAN = Color.parseColor("#22D3EE");
            VIOLET = Color.parseColor("#A855F7");
            LAVENDER = Color.parseColor("#C084FC");
            EMERALD = Color.parseColor("#10B981");
            AMBER = Color.parseColor("#F59E0B");
            ROSE = Color.parseColor("#F43F5E");
            TOGGLE_OFF_TRACK = Color.parseColor("#1E293B");
            TOGGLE_OFF_BORDER = Color.parseColor("#475569");
            TOGGLE_OFF_THUMB = Color.parseColor("#94A3B8");
            BAR_TRACK = Color.parseColor("#1A2440");
        } else {
            BG = Color.parseColor("#F2F5FC");
            SURFACE = Color.parseColor("#FFFFFF");
            SURFACE_ALT = Color.parseColor("#E8EEF9");
            NAV_BG = Color.parseColor("#FFFFFF");
            BORDER = Color.parseColor("#CBD5E1");
            TEXT_PRIMARY = Color.parseColor("#0F172A");
            TEXT_MUTED = Color.parseColor("#475569");
            CYAN = Color.parseColor("#0891B2");
            VIOLET = Color.parseColor("#7C3AED");
            LAVENDER = Color.parseColor("#9333EA");
            EMERALD = Color.parseColor("#059669");
            AMBER = Color.parseColor("#D97706");
            ROSE = Color.parseColor("#E11D48");
            TOGGLE_OFF_TRACK = Color.parseColor("#CBD5E1");
            TOGGLE_OFF_BORDER = Color.parseColor("#94A3B8");
            TOGGLE_OFF_THUMB = Color.parseColor("#FFFFFF");
            BAR_TRACK = Color.parseColor("#DCE4F2");
        }
    }

    public static int dp(Context ctx, float dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable roundBg(int fill, float radiusPx, int strokeColor, int strokePx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(radiusPx);
        if (strokePx > 0) gd.setStroke(strokePx, strokeColor);
        return gd;
    }

    public static GradientDrawable gradientBg(int c1, int c2, float radiusPx, int strokeColor, int strokePx) {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        gd.setCornerRadius(radiusPx);
        if (strokePx > 0) gd.setStroke(strokePx, strokeColor);
        return gd;
    }

    public static LinearLayout makeCard(Context ctx) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
        int p = dp(ctx, 14);
        ll.setPadding(p, p, p, p);
        ll.setBackground(roundBg(SURFACE, dp(ctx, 18), BORDER, dp(ctx, 1)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 12);
        ll.setLayoutParams(lp);
        return ll;
    }

    public static LinearLayout makeGradientCard(Context ctx, int c1, int c2, int stroke) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
        int p = dp(ctx, 16);
        ll.setPadding(p, p, p, p);
        ll.setBackground(gradientBg(c1, c2, dp(ctx, 20), stroke, dp(ctx, 1.2f)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 12);
        ll.setLayoutParams(lp);
        return ll;
    }

    public static TextView makeText(Context ctx, String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    public static TextView makeBadge(Context ctx, String text, int bg, int fg, int stroke) {
        TextView tv = makeText(ctx, text, 10.5f, fg, true);
        tv.setPadding(dp(ctx, 8), dp(ctx, 3), dp(ctx, 8), dp(ctx, 3));
        tv.setBackground(roundBg(bg, dp(ctx, 99), stroke, dp(ctx, 1)));
        return tv;
    }

    public static TextView makeSectionHeader(Context ctx, String text, int accentColor) {
        TextView tv = makeText(ctx, text, 14f, accentColor, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 4);
        lp.bottomMargin = dp(ctx, 8);
        tv.setLayoutParams(lp);
        return tv;
    }

    public static TextView makeButton(Context ctx, String text, int c1, int c2, int textColor, int strokeColor) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setTextColor(textColor);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(ctx, 12), dp(ctx, 11), dp(ctx, 12), dp(ctx, 11));
        tv.setBackground(gradientBg(c1, c2, dp(ctx, 14), strokeColor, strokeColor == 0 ? 0 : dp(ctx, 1)));
        addBounce(tv);
        return tv;
    }

    public static void addBounce(View v) {
        v.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.95f).scaleY(0.95f).setDuration(90).start();
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(160)
                        .setInterpolator(new OvershootInterpolator(2.2f)).start();
            }
            return false;
        });
    }

    public static void animateIn(View v, int delayMs) {
        v.setAlpha(0f);
        v.setTranslationY(dp(v.getContext(), 14));
        v.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delayMs)
                .setDuration(260)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    /**
     * High-contrast custom NeonToggle switch that stands out unmistakably
     * on both Cosmic AMOLED dark cards and clean light cards.
     */
    public static final class NeonToggle extends View {
        public interface OnCheckedChangeListener {
            void onChanged(NeonToggle toggle, boolean isChecked);
        }

        private boolean checked;
        private float progress = 0f; // 0 = OFF, 1 = ON
        private int accentStart = Color.parseColor("#22D3EE");
        private int accentEnd = Color.parseColor("#A855F7");
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private ValueAnimator anim;
        private OnCheckedChangeListener listener;

        public NeonToggle(Context ctx) {
            super(ctx);
            setClickable(true);
            setFocusable(true);
            setOnClickListener(v -> {
                if (!isEnabled()) return;
                setChecked(!checked, true);
                if (listener != null) listener.onChanged(this, checked);
            });
            int w = dp(ctx, 50);
            int h = dp(ctx, 28);
            setLayoutParams(new LinearLayout.LayoutParams(w, h));
        }

        public void setAccentColors(int startColor, int endColor) {
            this.accentStart = startColor;
            this.accentEnd = endColor;
            invalidate();
        }

        public void setOnCheckedChangeListener(OnCheckedChangeListener l) {
            this.listener = l;
        }

        public boolean isChecked() {
            return checked;
        }

        public void setChecked(boolean isChecked, boolean animate) {
            this.checked = isChecked;
            float target = isChecked ? 1f : 0f;
            if (anim != null) anim.cancel();
            if (!animate) {
                progress = target;
                invalidate();
                return;
            }
            anim = ValueAnimator.ofFloat(progress, target);
            anim.setDuration(200);
            anim.setInterpolator(new OvershootInterpolator(1.4f));
            anim.addUpdateListener(a -> {
                progress = (float) a.getAnimatedValue();
                invalidate();
            });
            anim.start();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(dp(getContext(), 50), dp(getContext(), 28));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            if (w <= 0f || h <= 0f) return;
            float stroke = dp(getContext(), 1.4f);
            float r = (h - stroke) / 2f;

            rect.set(stroke / 2f, stroke / 2f, w - stroke / 2f, h - stroke / 2f);

            // Track
            paint.setStyle(Paint.Style.FILL);
            if (progress > 0.05f) {
                paint.setShader(new LinearGradient(0, 0, w, h, accentStart, accentEnd, Shader.TileMode.CLAMP));
                paint.setAlpha(Math.min(255, (int) (130 + 125 * progress)));
                canvas.drawRoundRect(rect, r, r, paint);
                paint.setShader(null);
                paint.setAlpha(255);
            } else {
                paint.setShader(null);
                paint.setColor(TOGGLE_OFF_TRACK);
                canvas.drawRoundRect(rect, r, r, paint);
            }

            // High-contrast Border
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(stroke);
            paint.setColor(progress > 0.5f ? Color.parseColor("#E0F2FE") : TOGGLE_OFF_BORDER);
            if (progress > 0.5f && !DARK) paint.setColor(accentEnd);
            canvas.drawRoundRect(rect, r, r, paint);

            // Thumb
            float clamped = Math.max(0f, Math.min(1f, progress));
            float pad = dp(getContext(), 4f);
            float thumbR = (h - pad * 2f) / 2f;
            float cx = pad + thumbR + (w - pad * 2f - thumbR * 2f) * clamped;
            float cy = h / 2f;

            paint.setStyle(Paint.Style.FILL);
            paint.setShader(null);
            if (progress > 0.35f) {
                paint.setColor(Color.WHITE);
            } else {
                paint.setColor(TOGGLE_OFF_THUMB);
            }
            if (!isEnabled()) paint.setAlpha(120);
            else paint.setAlpha(255);
            canvas.drawCircle(cx, cy, thumbR, paint);

            // Small glowing dot inside thumb when ON
            if (clamped > 0.5f) {
                paint.setColor(accentEnd);
                canvas.drawCircle(cx, cy, thumbR * 0.32f, paint);
            }
        }
    }

    /**
     * Smooth animated linear progress bar for Cosmic AMOLED UI.
     */
    public static final class CosmicBar extends View {
        private float progress = 0f; // 0..100
        private int c1 = Color.parseColor("#22D3EE");
        private int c2 = Color.parseColor("#A855F7");
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private ObjectAnimator anim;

        public CosmicBar(Context ctx, int heightDp) {
            super(ctx);
            setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, heightDp)));
        }

        public void setColors(int start, int end) {
            this.c1 = start;
            this.c2 = end;
            invalidate();
        }

        public void setProgressValue(float pct, boolean animate) {
            float target = Math.max(0f, Math.min(100f, pct));
            if (anim != null) anim.cancel();
            if (!animate) {
                progress = target;
                invalidate();
                return;
            }
            anim = ObjectAnimator.ofFloat(this, "progressAnim", progress, target);
            anim.setDuration(240);
            anim.setInterpolator(new DecelerateInterpolator());
            anim.start();
        }

        @SuppressWarnings("unused")
        public void setProgressAnim(float v) {
            progress = v;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            if (w <= 0f || h <= 0f) return;
            float r = h / 2f;

            paint.setShader(null);
            paint.setColor(BAR_TRACK);
            rect.set(0, 0, w, h);
            canvas.drawRoundRect(rect, r, r, paint);

            float fillW = (w * progress) / 100f;
            if (fillW > r * 0.5f) {
                paint.setShader(new LinearGradient(0, 0, Math.max(fillW, 1f), 0, c1, c2, Shader.TileMode.CLAMP));
                rect.set(0, 0, Math.max(fillW, h), h);
                canvas.drawRoundRect(rect, r, r, paint);
                paint.setShader(null);
            }
        }
    }
}
