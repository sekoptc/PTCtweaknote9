package com.ptc.tweaknote9;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Pure Android SDK AMOLED dark UI helper inspired by One UI 8.0 rounded cards.
 */
public final class UiHelper {

    public static final int BG_BLACK = Color.parseColor("#000000");
    public static final int CARD_BG = Color.parseColor("#111319");
    public static final int CARD_BORDER = Color.parseColor("#1F2430");
    public static final int NAV_BG = Color.parseColor("#0B0D12");

    public static final int TEXT_PRIMARY = Color.parseColor("#F3F4F6");
    public static final int TEXT_SECONDARY = Color.parseColor("#9CA3AF");
    public static final int TEXT_MUTED = Color.parseColor("#6B7280");

    public static final int ACCENT_BLUE = Color.parseColor("#3B82F6");
    public static final int ACCENT_GREEN = Color.parseColor("#10B981");
    public static final int ACCENT_AMBER = Color.parseColor("#F59E0B");
    public static final int ACCENT_RED = Color.parseColor("#EF4444");
    public static final int ACCENT_PURPLE = Color.parseColor("#8B5CF6");

    private UiHelper() {}

    public static int dp(Context ctx, int val) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, val, ctx.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable roundRect(int fillColor, int strokeColor, int strokePx, float radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(radiusPx);
        if (strokePx > 0) gd.setStroke(strokePx, strokeColor);
        return gd;
    }

    public static LinearLayout makeCard(Context ctx) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(ctx, 16);
        card.setPadding(pad, pad, pad, pad);
        card.setBackground(roundRect(CARD_BG, CARD_BORDER, dp(ctx, 1), dp(ctx, 20)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 12);
        card.setLayoutParams(lp);
        return card;
    }

    public static TextView makeSectionTitle(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(13f);
        tv.setTextColor(ACCENT_BLUE);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setAllCaps(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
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
        tv.setTextColor(TEXT_PRIMARY);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    public static TextView makeBody(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(13f);
        tv.setTextColor(TEXT_SECONDARY);
        tv.setLineSpacing(dp(ctx, 2), 1.0f);
        return tv;
    }

    public static TextView makeBadge(Context ctx, String text, int color) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(11f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(color);
        int bg = Color.argb(38, Color.red(color), Color.green(color), Color.blue(color));
        tv.setBackground(roundRect(bg, Color.argb(80, Color.red(color), Color.green(color), Color.blue(color)), dp(ctx, 1), dp(ctx, 99)));
        tv.setPadding(dp(ctx, 10), dp(ctx, 4), dp(ctx, 10), dp(ctx, 4));
        return tv;
    }

    public static TextView makeButton(Context ctx, String text, int fillColor, int textColor) {
        TextView btn = new TextView(ctx);
        btn.setText(text);
        btn.setTextSize(14f);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setTextColor(textColor);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(ctx, 16), dp(ctx, 12), dp(ctx, 16), dp(ctx, 12));
        btn.setBackground(roundRect(fillColor, 0, 0, dp(ctx, 14)));
        attachPressFeedback(btn);
        return btn;
    }

    public static TextView makeOutlineButton(Context ctx, String text, int borderColor, int textColor) {
        TextView btn = new TextView(ctx);
        btn.setText(text);
        btn.setTextSize(14f);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setTextColor(textColor);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(ctx, 16), dp(ctx, 11), dp(ctx, 16), dp(ctx, 11));
        btn.setBackground(roundRect(Color.TRANSPARENT, borderColor, dp(ctx, 1), dp(ctx, 14)));
        attachPressFeedback(btn);
        return btn;
    }

    public static void attachPressFeedback(View v) {
        v.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.97f).scaleY(0.97f).alpha(0.85f).setDuration(80).start();
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(120).start();
            }
            return false;
        });
    }

    public static LinearLayout makeStatTile(Context ctx, String label, String value, int valueColor) {
        LinearLayout tile = new LinearLayout(ctx);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        tile.setBackground(roundRect(Color.parseColor("#181C26"), CARD_BORDER, dp(ctx, 1), dp(ctx, 14)));

        TextView v = new TextView(ctx);
        v.setText(value);
        v.setTextSize(18f);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextColor(valueColor);
        tile.addView(v);

        TextView l = new TextView(ctx);
        l.setText(label);
        l.setTextSize(11f);
        l.setTextColor(TEXT_SECONDARY);
        tile.addView(l);

        return tile;
    }
}
