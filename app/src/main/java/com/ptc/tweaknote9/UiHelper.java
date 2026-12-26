package com.ptc.tweaknote9;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Rich cosmic-AMOLED UI components with smooth gradients, vibrant accents, and fluid animations.
 */
public final class UiHelper {

    public static final int BG = Color.parseColor("#05070E");
    public static final int CARD = Color.parseColor("#0F1526");
    public static final int CARD_ALT = Color.parseColor("#161E35");
    public static final int BORDER = Color.parseColor("#24304F");
    public static final int NAV_BG = Color.parseColor("#090D1A");

    public static final int TEXT_MAIN = Color.parseColor("#F8FAFC");
    public static final int TEXT_SUB = Color.parseColor("#94A3B8");
    public static final int TEXT_MUTED = Color.parseColor("#64748B");

    public static final int CYAN = Color.parseColor("#38BDF8");
    public static final int BLUE = Color.parseColor("#3B82F6");
    public static final int VIOLET = Color.parseColor("#8B5CF6");
    public static final int EMERALD = Color.parseColor("#34D399");
    public static final int AMBER = Color.parseColor("#FBBF24");
    public static final int ROSE = Color.parseColor("#FB7185");

    private UiHelper() {}

    public static int dp(Context ctx, int val) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, val, ctx.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable roundRect(int fill, int stroke, int strokePx, float radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(radiusPx);
        if (strokePx > 0) gd.setStroke(strokePx, stroke);
        return gd;
    }

    public static GradientDrawable gradientCard(int cStart, int cEnd, int stroke, int strokePx, float radiusPx) {
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{cStart, cEnd});
        gd.setCornerRadius(radiusPx);
        if (strokePx > 0) gd.setStroke(strokePx, stroke);
        return gd;
    }

    public static LinearLayout makeCard(Context ctx) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = dp(ctx, 16);
        card.setPadding(p, p, p, p);
        card.setBackground(roundRect(CARD, BORDER, dp(ctx, 1), dp(ctx, 20)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 12);
        card.setLayoutParams(lp);
        return card;
    }

    public static LinearLayout makeHeroCard(Context ctx, int c1, int c2, int strokeColor) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = dp(ctx, 18);
        card.setPadding(p, p, p, p);
        card.setBackground(gradientCard(c1, c2, strokeColor, dp(ctx, 1), dp(ctx, 22)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 14);
        card.setLayoutParams(lp);
        return card;
    }

    public static TextView makeSectionTitle(Context ctx, String text, int color) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(13.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(color);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 6);
        lp.bottomMargin = dp(ctx, 8);
        lp.leftMargin = dp(ctx, 4);
        tv.setLayoutParams(lp);
        return tv;
    }

    public static TextView makeTitle(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(16f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(TEXT_MAIN);
        return tv;
    }

    public static TextView makeBody(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(12.5f);
        tv.setTextColor(TEXT_SUB);
        tv.setLineSpacing(dp(ctx, 2), 1.05f);
        return tv;
    }

    public static TextView makeBadge(Context ctx, String text, int color) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(11f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(color);
        int bg = Color.argb(44, Color.red(color), Color.green(color), Color.blue(color));
        int br = Color.argb(110, Color.red(color), Color.green(color), Color.blue(color));
        tv.setBackground(roundRect(bg, br, dp(ctx, 1), dp(ctx, 99)));
        tv.setPadding(dp(ctx, 10), dp(ctx, 5), dp(ctx, 10), dp(ctx, 5));
        return tv;
    }

    public static TextView makeGradButton(Context ctx, String text, int c1, int c2) {
        TextView btn = new TextView(ctx);
        btn.setText(text);
        btn.setTextSize(13.5f);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setTextColor(Color.WHITE);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        btn.setBackground(gradientCard(c1, c2, 0, 0, dp(ctx, 15)));
        attachBounce(btn);
        return btn;
    }

    public static TextView makeOutlineButton(Context ctx, String text, int color) {
        TextView btn = new TextView(ctx);
        btn.setText(text);
        btn.setTextSize(13f);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setTextColor(color);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(ctx, 12), dp(ctx, 11), dp(ctx, 12), dp(ctx, 11));
        int bg = Color.argb(24, Color.red(color), Color.green(color), Color.blue(color));
        btn.setBackground(roundRect(bg, color, dp(ctx, 1), dp(ctx, 14)));
        attachBounce(btn);
        return btn;
    }

    public static LinearLayout makeStatTile(Context ctx, String label, String value, int valueColor) {
        LinearLayout tile = new LinearLayout(ctx);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setPadding(dp(ctx, 13), dp(ctx, 12), dp(ctx, 13), dp(ctx, 12));
        tile.setBackground(roundRect(CARD_ALT, BORDER, dp(ctx, 1), dp(ctx, 16)));

        TextView v = new TextView(ctx);
        v.setText(value);
        v.setTextSize(17.5f);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextColor(valueColor);
        tile.addView(v);

        TextView l = new TextView(ctx);
        l.setText(label);
        l.setTextSize(11f);
        l.setTextColor(TEXT_SUB);
        l.setPadding(0, dp(ctx, 2), 0, 0);
        tile.addView(l);
        return tile;
    }

    public static void attachBounce(View v) {
        v.setOnTouchListener((view, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.95f).scaleY(0.95f).alpha(0.88f).setDuration(80).start();
            } else if (ev.getAction() == MotionEvent.ACTION_UP || ev.getAction() == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(150).start();
            }
            return false;
        });
    }

    public static void animateIn(View v, long delayMs) {
        v.setAlpha(0f);
        v.setTranslationY(dp(v.getContext(), 16));
        v.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delayMs)
                .setDuration(260L)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }
}
