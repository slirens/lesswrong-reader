package com.lesswrongreader;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.widget.Button;

/** Shared styles for the Reader controls outside of the WebView. */
final class ReaderChrome {
    static final int TOOLBAR_TARGET = 48;
    static final int TOOLBAR_INSET = 12;
    static final int TOOLBAR_VERTICAL = 6;
    static final int TOOLBAR_GAP = 8;
    static final int MENU_WIDTH = 248;
    private static Typeface toolbarFont;
    private static Typeface editorialFont;

    final Context context;
    final int paper;
    final int surface;
    final int surface2;
    final int ink;
    final int muted;
    final int divider;
    final int primary;
    final int onPrimary;
    final int link;
    final int current;
    final int ripple;

    ReaderChrome(Context context, boolean dark) {
        this.context = context;
        Context palette = EReaderShell.paletteContext(context, dark);
        paper = palette.getColor(R.color.reader_paper);
        surface = palette.getColor(R.color.reader_surface);
        surface2 = palette.getColor(R.color.reader_surface_2);
        ink = palette.getColor(R.color.reader_ink);
        muted = palette.getColor(R.color.reader_ink_muted);
        divider = palette.getColor(R.color.reader_divider);
        primary = palette.getColor(R.color.reader_primary);
        onPrimary = palette.getColor(R.color.reader_on_primary);
        link = palette.getColor(R.color.reader_link);
        current = palette.getColor(R.color.reader_current);
        ripple = (ink & 0x00ffffff) | 0x19000000;
    }

    int dp(float value) {
        return Math.round(context.getResources().getDisplayMetrics().density * value);
    }

    Typeface sans() {
        if (toolbarFont == null) toolbarFont = font("InterTight-Variable.ttf", 400, Typeface.DEFAULT);
        return toolbarFont;
    }

    Typeface serif() {
        if (editorialFont == null) editorialFont = font("NotoSerifSC-Variable.ttf", 700, Typeface.SERIF);
        return editorialFont;
    }

    private Typeface font(String file, int weight, Typeface fallback) {
        try {
            return new Typeface.Builder(context.getAssets(), "fonts/" + file).setWeight(weight).build();
        } catch (RuntimeException unavailable) {
            return fallback;
        }
    }

    Drawable icon(int resource, int color) {
        Drawable icon = context.getDrawable(resource).mutate();
        icon.setTint(color);
        icon.setBounds(0, 0, dp(24), dp(24));
        return icon;
    }

    GradientDrawable shape(int fill, int corner) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(corner));
        return shape;
    }

    Drawable control(int fill, int corner) {
        StateListDrawable states = new StateListDrawable();
        GradientDrawable focus = shape(fill, corner);
        focus.setStroke(dp(2), link);
        states.addState(new int[] {android.R.attr.state_focused}, focus);
        states.addState(new int[0], shape(fill, corner));
        return new RippleDrawable(ColorStateList.valueOf(ripple), states, shape(Color.WHITE, corner));
    }

    Button row(String label, int background, int textColor, int minimumDp) {
        Button row = new Button(context);
        row.setAllCaps(false);
        row.setText(label);
        row.setTextColor(textColor);
        row.setTextSize(14);
        row.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        row.setTypeface(sans());
        row.setLetterSpacing(0);
        row.setMinWidth(0);
        row.setMinimumWidth(0);
        row.setMinHeight(dp(minimumDp));
        row.setMinimumHeight(dp(minimumDp));
        row.setStateListAnimator(null);
        row.setPaddingRelative(dp(12), dp(8), dp(12), dp(8));
        row.setBackgroundTintList(null);
        row.setBackground(control(background, 6));
        return row;
    }
}
