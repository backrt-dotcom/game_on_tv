package com.backrt.gameontv.runtime;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A small, focusable confirmation shared by the game and catalog exits. */
final class ExitPrompt {
    private static final int INK = 0xff182435;
    private static final int BLUE = 0xff2476d8;

    private ExitPrompt() { }

    static Dialog show(Activity host, String title, String description, String stay,
                       String leave, Runnable onLeave) {
        Dialog dialog = new Dialog(host);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = new LinearLayout(host);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(host, 28), dp(host, 26), dp(host, 28), dp(host, 24));
        panel.setBackground(shape(Color.WHITE, 0xffdce3eb, 20, 1, host));

        TextView heading = label(host, title, 23, true);
        panel.addView(heading);
        TextView detail = label(host, description, 15, false);
        detail.setTextColor(0xff657386);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(-1, -2);
        detailParams.topMargin = dp(host, 10);
        panel.addView(detail, detailParams);

        LinearLayout actions = new LinearLayout(host);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(-1, -2);
        actionParams.topMargin = dp(host, 26);
        panel.addView(actions, actionParams);
        TextView stayButton = button(host, stay);
        TextView leaveButton = button(host, leave);
        LinearLayout.LayoutParams stayParams = new LinearLayout.LayoutParams(0, dp(host, 55), 1);
        LinearLayout.LayoutParams leaveParams = new LinearLayout.LayoutParams(0, dp(host, 55), 1);
        leaveParams.leftMargin = dp(host, 12);
        actions.addView(stayButton, stayParams);
        actions.addView(leaveButton, leaveParams);
        stayButton.setOnClickListener(v -> dialog.dismiss());
        leaveButton.setOnClickListener(v -> {
            dialog.dismiss();
            onLeave.run();
        });

        dialog.setContentView(panel);
        dialog.setCanceledOnTouchOutside(false);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams attributes = window.getAttributes();
            attributes.dimAmount = .6f;
            window.setAttributes(attributes);
        }
        dialog.show();
        if (window != null) {
            int width = Math.min(dp(host, 430), host.getResources().getDisplayMetrics().widthPixels - dp(host, 48));
            window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        stayButton.post(stayButton::requestFocus);
        return dialog;
    }

    private static TextView button(Activity host, String text) {
        TextView button = label(host, text, 16, true);
        button.setGravity(Gravity.CENTER);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        button.setClickable(true);
        button.setBackground(shape(0xfff5f7fa, 0xffdce3eb, 12, 2, host));
        button.setOnFocusChangeListener((view, focused) -> {
            button.setTextColor(focused ? BLUE : INK);
            button.setBackground(shape(focused ? 0xffe5f0fc : 0xfff5f7fa,
                    focused ? BLUE : 0xffdce3eb, 12, focused ? 3 : 2, host));
        });
        return button;
    }

    private static TextView label(Activity host, String value, int size, boolean bold) {
        TextView label = new TextView(host);
        label.setText(value);
        label.setTextColor(INK);
        label.setTextSize(size);
        if (bold) label.setTypeface(null, android.graphics.Typeface.BOLD);
        return label;
    }

    private static GradientDrawable shape(int fill, int stroke, int radius, int line, Activity host) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(fill);
        background.setCornerRadius(dp(host, radius));
        background.setStroke(dp(host, line), stroke);
        return background;
    }

    private static int dp(Activity host, int value) {
        return Math.round(value * host.getResources().getDisplayMetrics().density);
    }
}
