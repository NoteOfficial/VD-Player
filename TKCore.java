package com.mrtk.core;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import java.io.*;
import java.lang.ref.WeakReference;
import java.net.*;
import java.security.MessageDigest;
import org.json.JSONObject;

/**
 * নেট থেকে কনফিগ আনে, সেভ রাখে (অফলাইনেও কাজ করে), lock-key মিলিয়ে দেখে,
 * মিললে TKPanel দেখায়। চলমান (running) ধরে রাখে যতক্ষণ কনফিগ সক্রিয় থাকে।
 */
public class TKCore implements Application.ActivityLifecycleCallbacks, Runnable {
    private static TKCore live;
    private final Context app;
    private final String src;
    private final Handler main = new Handler(Looper.getMainLooper());
    private WeakReference<Activity> front;
    private Dialog panel;
    private Activity panelOn;
    private String panelCfg;
    private volatile boolean busy;

    private TKCore(Context c, String s) { app = c; src = s; }

    static void boot(Context c) {
        try {
            Bundle b = c.getPackageManager().getProviderInfo(new ComponentName(c, TKGate.class),
                    PackageManager.GET_META_DATA).metaData;
            if (b != null) spin((Application) c.getApplicationContext(), b.getString("mrtk_src"));
        } catch (Throwable ignored) {}
    }

    /** হুক এই নামেই ডাকবে: TKCore.mrtk(this, "...") */
    public static void mrtk(Activity a, String s) {
        try {
            spin(a.getApplication(), s);
            if (live != null && live.front == null) {
                live.front = new WeakReference<Activity>(a);
                live.main.post(new Runnable() { public void run() { live.pull(); } });
            }
        } catch (Throwable ignored) {}
    }

    private static void spin(Application a, String s) {
        if (live != null || s == null || s.trim().length() == 0) return;
        live = new TKCore(a, s.trim());
        a.registerActivityLifecycleCallbacks(live);
        live.main.post(live);
    }

    public void run() {
        main.removeCallbacks(this);
        if (!busy) { busy = true; new Thread() { public void run() { fetch(); busy = false; } }.start(); }
        main.postDelayed(this, 15000);
    }

    private SharedPreferences box() { return app.getSharedPreferences("mrtk_box", 0); }

    /** JSON-এর "sig" ফিল্ডটা ডেক্সের ভেতরে লুকানো key দিয়ে বানানো hash-এর সাথে মিলতে হবে */
    private boolean locked(JSONObject j) {
        String given = j.optString("sig", "");
        if (given.length() == 0) return true;
        return !given.equalsIgnoreCase(TKKey.stamp(j.optString("v", "")));
    }

    private boolean live_(JSONObject j) {
        if (!j.optBoolean("on", false)) return false;
        long need = j.optLong("code", 0);
        if (need <= 0) return true;
        try {
            PackageInfo p = app.getPackageManager().getPackageInfo(app.getPackageName(), 0);
            long cur = Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
            return cur < need;
        } catch (Exception e) { return true; }
    }

    private void fetch() {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(src + (src.contains("?") ? "&" : "?")
                    + "r=" + System.currentTimeMillis()).openConnection();
            c.setConnectTimeout(10000);
            c.setReadTimeout(10000);
            c.setUseCaches(false);
            if (c.getResponseCode() != 200) return;
            BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
            StringBuilder s = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) s.append(line).append('\n');
            r.close();
            String raw = s.toString().replace("\uFEFF", "").replaceAll(",\\s*([}\\]])", "$1").trim();
            JSONObject j = new JSONObject(raw);
            if (!j.has("on")) return;
            if (locked(j)) { box().edit().remove("cfg").commit(); return; }  // ভুল key হলে কিছুই দেখাবে না
            if (j.optBoolean("on", false)) box().edit().putString("cfg", raw).commit();
            else box().edit().remove("cfg").commit();
            main.post(new Runnable() { public void run() { pull(); } });
        } catch (Throwable ignored) {
            // নেট নেই: আগের সেভ করা কনফিগ অনুযায়ীই চলবে
        } finally { if (c != null) c.disconnect(); }
    }

    private void pull() {
        try {
            Activity a = front == null ? null : front.get();
            if (a == null || a.isFinishing()) return;
            String raw = box().getString("cfg", null);
            JSONObject j = raw == null ? null : new JSONObject(raw);
            if (j == null || locked(j) || !live_(j)) { close(); return; }
            if (panel != null && panelOn == a && raw.equals(panelCfg) && panel.isShowing()) return;
            close();
            panel = TKPanel.open(a, j);
            panelOn = a;
            panelCfg = raw;
        } catch (Throwable ignored) {}
    }

    private void close() {
        try { if (panel != null) panel.dismiss(); } catch (Throwable ignored) {}
        panel = null;
        panelOn = null;
    }

    public void onActivityResumed(Activity a) { front = new WeakReference<Activity>(a); pull(); run(); }
    public void onActivityPaused(Activity a) { main.removeCallbacks(this); }
    public void onActivityDestroyed(Activity a) { if (panelOn == a) close(); }
    public void onActivityCreated(Activity a, Bundle b) {}
    public void onActivityStarted(Activity a) {}
    public void onActivityStopped(Activity a) {}
    public void onActivitySaveInstanceState(Activity a, Bundle b) {}
}
