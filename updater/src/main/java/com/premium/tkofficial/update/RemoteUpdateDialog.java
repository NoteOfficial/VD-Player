package com.premium.tkofficial.update;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.TranslateAnimation;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/** Transparent remote update notice module for integration into the host app. */
public final class RemoteUpdateDialog {
    private static final int BG = Color.rgb(10, 12, 15);
    private static final int WHITE = Color.WHITE;
    private static final int GREEN = Color.rgb(30, 235, 145);
    private RemoteUpdateDialog() {}

    public static void mrtk(final Activity activity, final String rawJsonUrl) {
        if (activity == null || activity.isFinishing() || rawJsonUrl == null || !rawJsonUrl.startsWith("https://")) return;
        new Thread(() -> {
            JSONObject cfg = null;
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(rawJsonUrl).openConnection();
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(8000);
                connection.setRequestMethod("GET");
                connection.setRequestProperty("Accept", "application/json");
                int status = connection.getResponseCode();
                if (status >= 200 && status < 300) {
                    StringBuilder body = new StringBuilder();
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), "UTF-8"))) {
                        String line; while ((line = reader.readLine()) != null) body.append(line);
                    }
                    cfg = new JSONObject(body.toString());
                }
            } catch (Exception ignored) {
            } finally { if (connection != null) connection.disconnect(); }
            final JSONObject result = cfg;
            new Handler(Looper.getMainLooper()).post(() -> {
                if (activity.isFinishing() || activity.isDestroyed() || result == null || !result.optBoolean("enabled", false)) return;
                buildDialog(activity, result);
            });
        }).start();
    }

    private static void buildDialog(Activity activity, JSONObject cfg) {
        final boolean forced = cfg.optBoolean("forceUpdate", false);
        final String url = cfg.optString("updateUrl", "");
        LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(activity, 22), dp(activity, 22), dp(activity, 22), dp(activity, 20));
        panel.setBackground(round(BG, GREEN, dp(activity, 1), dp(activity, 26)));

        LinearLayout top = new LinearLayout(activity);
        top.setGravity(Gravity.CENTER);
        top.setOrientation(LinearLayout.VERTICAL);
        ImageView icon = new ImageView(activity);
        try { icon.setImageDrawable(activity.getPackageManager().getApplicationIcon(activity.getPackageName())); }
        catch (Exception ignored) { icon.setImageResource(android.R.drawable.sym_def_app_icon); }
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(activity, 68), dp(activity, 68));
        iconLp.bottomMargin = dp(activity, 10);
        top.addView(icon, iconLp);
        TranslateAnimation bounce = new TranslateAnimation(0, 0, 0, dp(activity, -10));
        bounce.setDuration(520); bounce.setRepeatMode(Animation.REVERSE); bounce.setRepeatCount(Animation.INFINITE);
        icon.startAnimation(bounce);

        TextView badge = text(activity, "●  UPDATE AVAILABLE", 11, GREEN, true);
        badge.setGravity(Gravity.CENTER);
        badge.setPadding(dp(activity, 12), dp(activity, 7), dp(activity, 12), dp(activity, 7));
        badge.setBackground(round(Color.rgb(18, 40, 31), GREEN, dp(activity, 1), dp(activity, 30)));
        top.addView(badge);
        panel.addView(top);

        TextView title = text(activity, cfg.optString("title", "Update Available"), 22, WHITE, true);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(-1, -2);
        titleLp.topMargin = dp(activity, 16); titleLp.bottomMargin = dp(activity, 4);
        panel.addView(title, titleLp);
        TextView version = text(activity, "VERSION  " + cfg.optString("versionName", ""), 12, GREEN, true);
        version.setGravity(Gravity.CENTER);
        panel.addView(version);

        View divider = new View(activity);
        divider.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{WHITE, GREEN, 0x0030E890}));
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(-1, dp(activity, 2));
        divLp.topMargin = dp(activity, 15); divLp.bottomMargin = dp(activity, 12);
        panel.addView(divider, divLp);

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        JSONArray lines = cfg.optJSONArray("content");
        if (lines != null) {
            for (int i = 0; i < lines.length(); i++) {
                JSONObject line = lines.optJSONObject(i);
                if (line == null) continue;
                String type = line.optString("type", "normal");
                String value = line.optString("text", "");
                if ("separator".equals(type)) {
                    View sep = new View(activity); sep.setBackgroundColor(0x5540D990);
                    LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, dp(activity, 1)); slp.setMargins(0, dp(activity, 8), 0, dp(activity, 8)); content.addView(sep, slp);
                } else {
                    int color = "highlight".equals(type) || "success".equals(type) ? GREEN : ("warning".equals(type) ? 0xFFFFC55B : WHITE);
                    int size = "heading".equals(type) ? 15 : 14;
                    String prefix = "bullet".equals(type) ? "•  " : "";
                    TextView tv = text(activity, prefix + value, size, color, "heading".equals(type) || "highlight".equals(type));
                    tv.setPadding(dp(activity, 8), dp(activity, 6), dp(activity, 8), dp(activity, 6));
                    if ("highlight".equals(type)) tv.setBackground(round(0x221EEB91, 0x6630E890, dp(activity, 1), dp(activity, 10)));
                    content.addView(tv);
                }
            }
        }
        scroll.addView(content);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(-1, dp(activity, 170));
        panel.addView(scroll, scrollLp);

        TextView button = text(activity, cfg.optString("buttonText", "UPDATE NOW"), 15, Color.BLACK, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(activity, 12), dp(activity, 15), dp(activity, 12), dp(activity, 15));
        button.setBackground(round(GREEN, GREEN, 0, dp(activity, 16)));
        LinearLayout.LayoutParams buttonLp = new LinearLayout.LayoutParams(-1, -2);
        buttonLp.topMargin = dp(activity, 18);
        panel.addView(button, buttonLp);
        button.setOnClickListener(v -> {
            if (url.startsWith("https://")) {
                try { activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
                catch (Exception e) { Toast.makeText(activity, "Unable to open update link", Toast.LENGTH_SHORT).show(); }
            } else Toast.makeText(activity, "Update link is missing or invalid", Toast.LENGTH_SHORT).show();
        });

        AlertDialog dialog = new AlertDialog.Builder(activity).create();
        dialog.setView(panel);
        dialog.setCancelable(!forced);
        dialog.setCanceledOnTouchOutside(!forced);
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            dialog.getWindow().setLayout((int)(activity.getResources().getDisplayMetrics().widthPixels * .88f), -2);
        }
    }

    private static TextView text(Context c, String value, int size, int color, boolean bold) {
        TextView tv = new TextView(c); tv.setText(value); tv.setTextSize(size); tv.setTextColor(color);
        tv.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL); return tv;
    }
    private static GradientDrawable round(int color, int stroke, int strokeWidth, int radius) {
        GradientDrawable gd = new GradientDrawable(); gd.setColor(color); gd.setCornerRadius(radius);
        if (strokeWidth > 0) gd.setStroke(strokeWidth, stroke); return gd;
    }
    private static int dp(Context c, int value) { return (int)(value * c.getResources().getDisplayMetrics().density + .5f); }
}
