package com.tkofficial.remotedialog;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.content.Intent;
import android.net.Uri;

public final class RemoteDialog {
    private RemoteDialog() {}

    /** Displays a transparent, dismissible update notice inside the calling app. */
    public static void show(Activity activity, String title, String version,
                            String message, String updateUrl) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;

        LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(activity, 22), dp(activity, 22), dp(activity, 22), dp(activity, 18));
        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{Color.rgb(16, 20, 23), Color.rgb(5, 8, 9)});
        bg.setCornerRadius(dp(activity, 22));
        bg.setStroke(dp(activity, 1), Color.rgb(34, 220, 125));
        panel.setBackground(bg);

        TextView heading = text(activity, title == null ? "Update available" : title, 21, Color.WHITE, true);
        panel.addView(heading);
        TextView ver = text(activity, version == null ? "" : version, 13, Color.rgb(45, 230, 140), true);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(-1, -2);
        vp.topMargin = dp(activity, 8);
        panel.addView(ver, vp);

        TextView body = text(activity, message == null ? "" : message, 15, Color.rgb(220, 228, 224), false);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = dp(activity, 16);
        panel.addView(body, bp);

        Button update = new Button(activity);
        update.setText("UPDATE");
        update.setTextColor(Color.BLACK);
        update.setAllCaps(true);
        update.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(44, 225, 133)));
        LinearLayout.LayoutParams up = new LinearLayout.LayoutParams(-1, -2);
        up.topMargin = dp(activity, 18);
        panel.addView(update, up);

        AlertDialog dialog = new AlertDialog.Builder(activity)
            .setView(panel)
            .setNegativeButton("Not now", (d, w) -> d.dismiss())
            .create();
        update.setOnClickListener(v -> {
            if (updateUrl != null && (updateUrl.startsWith("https://") || updateUrl.startsWith("http://"))) {
                try { activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(updateUrl))); }
                catch (Exception ignored) {}
            }
            dialog.dismiss();
        });
        dialog.show();
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        dialog.getWindow().setLayout((int)(activity.getResources().getDisplayMetrics().widthPixels * 0.88f),
                                     ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private static TextView text(Activity a, String value, int size, int color, boolean bold) {
        TextView t = new TextView(a);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.START);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }
    private static int dp(Activity a, int v) {
        return (int)(v * a.getResources().getDisplayMetrics().density + 0.5f);
    }
}
