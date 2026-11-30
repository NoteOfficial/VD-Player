package com.tkofficial.remotedialog;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class RemoteConfig {
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private RemoteConfig() {}

    /** Fetches JSON over HTTPS and displays it on the UI thread.
     * Expected keys: enabled, title, version, message, update_url.
     */
    public static void fetchAndShow(Activity activity, String jsonUrl) {
        if (activity == null || jsonUrl == null || !jsonUrl.startsWith("https://")) return;
        EXECUTOR.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(jsonUrl).openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setRequestMethod("GET");
                StringBuilder result = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream(), "UTF-8"))) {
                    String line;
                    while ((line = reader.readLine()) != null) result.append(line);
                }
                JSONObject json = new JSONObject(result.toString());
                if (!json.optBoolean("enabled", false)) return;
                String title = json.optString("title", "Update available");
                String version = json.optString("version", "");
                String message = json.optString("message", "");
                String updateUrl = json.optString("update_url", "");
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (!activity.isFinishing() && !activity.isDestroyed())
                        RemoteDialog.show(activity, title, version, message, updateUrl);
                });
            } catch (Exception ignored) {
                // Network/config errors are intentionally non-fatal; app remains usable.
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }
}
