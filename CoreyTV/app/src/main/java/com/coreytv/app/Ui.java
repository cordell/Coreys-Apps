package com.coreytv.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    static final int BACKGROUND = Color.rgb(12, 18, 29);
    static final int PANEL = Color.rgb(22, 33, 49);
    static final int TEXT = Color.rgb(238, 246, 251);
    static final int SUBTLE = Color.rgb(161, 183, 201);
    static final int ACCENT = Color.rgb(44, 224, 183);
    private Ui() { }

    static int dp(Context context, int value) {
        return Math.round(context.getResources().getDisplayMetrics().density * value);
    }

    static GradientDrawable box(int color, int radius, Context context) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(context, radius));
        return drawable;
    }

    static LinearLayout vertical(Context context) {
        LinearLayout result = new LinearLayout(context);
        result.setOrientation(LinearLayout.VERTICAL);
        return result;
    }

    static LinearLayout horizontal(Context context) {
        LinearLayout result = new LinearLayout(context);
        result.setOrientation(LinearLayout.HORIZONTAL);
        result.setGravity(Gravity.CENTER_VERTICAL);
        return result;
    }

    static LinearLayout panel(Context context) {
        LinearLayout panel = vertical(context);
        panel.setBackground(box(PANEL, 16, context));
        panel.setPadding(dp(context, 18), dp(context, 14), dp(context, 18), dp(context, 16));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(context, 16);
        panel.setLayoutParams(params);
        return panel;
    }

    static TextView text(Context context, String value, int size, int color, boolean bold) {
        TextView text = new TextView(context);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        if (bold) text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        text.setPadding(0, dp(context, 4), 0, dp(context, 6));
        return text;
    }

    static EditText input(Context context, String hint) {
        EditText field = new EditText(context);
        field.setSingleLine(true);
        field.setTextColor(TEXT);
        field.setHintTextColor(SUBTLE);
        field.setTextSize(18);
        field.setHint(hint);
        field.setPadding(dp(context, 12), dp(context, 12), dp(context, 12), dp(context, 12));
        field.setBackground(box(Color.rgb(40, 56, 76), 10, context));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(context, 10);
        field.setLayoutParams(params);
        return field;
    }

    static Button button(Context context, String caption, View.OnClickListener action) {
        Button button = new Button(context);
        button.setText(caption);
        button.setAllCaps(false);
        button.setTextSize(15);
        button.setTextColor(TEXT);
        button.setBackground(box(Color.rgb(40, 61, 82), 10, context));
        button.setPadding(dp(context, 8), dp(context, 5), dp(context, 8), dp(context, 5));
        button.setOnFocusChangeListener((view, focused) -> {
            button.setBackground(box(focused ? ACCENT : Color.rgb(40, 61, 82), 10, context));
            button.setTextColor(focused ? BACKGROUND : TEXT);
            button.setScaleX(focused ? 1.025f : 1f);
            button.setScaleY(focused ? 1.025f : 1f);
        });
        button.setOnClickListener(action);
        return button;
    }

    static void buttons(Context context, LinearLayout panel, Button... buttons) {
        LinearLayout row = horizontal(context);
        for (Button button : buttons) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            params.rightMargin = dp(context, 6);
            row.addView(button, params);
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(context, 8);
        panel.addView(row, params);
    }
}
