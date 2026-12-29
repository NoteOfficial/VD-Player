package com.mrtk.core;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONObject;

public final class TKCore implements Application.ActivityLifecycleCallbacks {
    private static final long EVERY = 15000;
    private static TKCore live;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final String url;
    private final SharedPreferences box;
    private WeakReference<Activity> cur = new WeakReference<Activity>(null);
    private TKPanel panel;
    private JSONObject cfg;
    private String dismissed = "";
    private boolean busy;

    private final Runnable tick = new Runnable() {
        public void run() {
            fetch();
            main.postDelayed(this, EVERY);
        }
    };

    private TKCore(Context c, String u) {
        url = u;
        box = c.getSharedPreferences("mrtk_box", Context.MODE_PRIVATE);
        cfg = TKKey.open(box.getString("raw", ""));
    }

    public static void mrtk(final Activity a, String url) {
        if (a == null) return;
        spin(a.getApplicationContext(), url);
        if (live == null) return;
        live.cur = new WeakReference<Activity>(a);
        live.main.post(new Runnable() {
            public void run() { live.start(); }
        });
    }

    static synchronized void spin(Context c, String url) {
        if (live != null || c == null || url == null) return;
        Context app = c.getApplicationContext() != null ? c.getApplicationContext() : c;
        if (!(app instanceof Application)) return;
        live = new TKCore(app, url.trim());
        ((Application) app).registerActivityLifecycleCallbacks(live);
    }

    private void start() {
        main.removeCallbacks(tick);
        show();
        tick.run();
    }

    private void fetch() {
        if (busy || !url.startsWith("https://")) return;
        busy = true;
        new Thread(new Runnable() {
            public void run() {
                String raw = null;
                HttpURLConnection h = null;
                try {
                    String sep = url.indexOf('?') < 0 ? "?" : "&";
                    h = (HttpURLConnection) new URL(url + sep + "t=" + System.currentTimeMillis()).openConnection();
                    h.setConnectTimeout(8000);
                    h.setReadTimeout(8000);
                    h.setUseCaches(false);
                    if (h.getResponseCode() == 200) {
                        InputStream in = h.getInputStream();
                        ByteArrayOutputStream out = new ByteArrayOutputStream();
                        byte[] b = new byte[4096];
                        int n;
                        while ((n = in.read(b)) > 0 && out.size() < 65536) out.write(b, 0, n);
                        in.close();
                        raw = out.toString("UTF-8");
                    }
                } catch (Exception ignored) {
                } finally {
                    if (h != null) h.disconnect();
                }
                final String got = raw;
                final JSONObject j = got == null ? null : TKKey.open(got);
                main.post(new Runnable() {
                    public void run() {
                        busy = false;
                        if (j == null) return;
                        box.edit().putString("raw", got).apply();
                        cfg = j;
                        show();
                    }
                });
            }
        }).start();
    }

    private boolean wanted(Activity a) {
        if (cfg == null || !cfg.optBoolean("on")) return false;
        int code = cfg.optInt("code", 0);
        if (code <= 0) return true;
        try {
            return a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionCode < code;
        } catch (Exception e) {
            return false;
        }
    }

    private void show() {
        final Activity a = cur.get();
        if (a == null || a.isFinishing()) return;
        if (!wanted(a)) {
            close();
            return;
        }
        final String id = cfg.toString();
        if (panel != null) {
            if (panel.id.equals(id)) return;
            close();
        }
        if (!cfg.optBoolean("force") && id.equals(dismissed)) return;
        final String link = cfg.optString("link");
        try {
            panel = new TKPanel(a, cfg, id, new Runnable() {
                public void run() {
                    if (!link.startsWith("https://")) return;
                    try {
                        a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)));
                    } catch (Exception ignored) {
                    }
                }
            }, new Runnable() {
                public void run() {
                    dismissed = id;
                    panel = null;
                }
            });
            panel.show();
        } catch (Exception e) {
            panel = null;
        }
    }

    private void close() {
        if (panel == null) return;
        try {
            panel.dismiss();
        } catch (Exception ignored) {
        }
        panel = null;
    }

    public void onActivityResumed(Activity a) {
        cur = new WeakReference<Activity>(a);
        start();
    }

    public void onActivityPaused(Activity a) {
        if (cur.get() != a) return;
        main.removeCallbacks(tick);
        close();
        cur.clear();
    }

    public void onActivityCreated(Activity a, Bundle b) {}
    public void onActivityStarted(Activity a) {}
    public void onActivityStopped(Activity a) {}
    public void onActivitySaveInstanceState(Activity a, Bundle b) {}
    public void onActivityDestroyed(Activity a) {}
}
