package com.ratul.appguard;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** হ্যাকার স্টাইলের রং, লেখা ও বাটন */
final class Ui {

    static final int GREEN = Color.rgb(0, 255, 102);
    static final int DIM = Color.rgb(76, 175, 114);
    static final int RED = Color.rgb(255, 60, 60);
    static final int AMBER = Color.rgb(255, 176, 0);
    static final int PANEL = Color.rgb(6, 24, 12);

    private Ui() {
    }

    static TextView text(Context context, String value, int size, int color) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.MONOSPACE);
        view.setPadding(0, 6, 0, 6);
        return view;
    }

    static Button button(Context context, String value, View.OnClickListener listener) {
        Button button = new Button(context);
        button.setText("> " + value);
        button.setAllCaps(false);
        button.setTextColor(GREEN);
        button.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);

        float density = context.getResources().getDisplayMetrics().density;
        GradientDrawable border = new GradientDrawable();
        border.setColor(PANEL);
        border.setStroke(Math.round(density), GREEN);
        border.setCornerRadius(4 * density);
        button.setBackground(border);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 8, 0, 8);
        button.setLayoutParams(params);
        button.setOnClickListener(listener);
        return button;
    }
}
