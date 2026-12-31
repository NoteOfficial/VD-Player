package com.mrtk.core;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Region;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.BounceInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.Random;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.json.JSONArray;
import org.json.JSONObject;

/*
 * TK CORE — গ্লাস "আপডেট কার্ড" ডায়ালগ (JSON রিমোট কন্ট্রোল + অফলাইন ক্যাশ)
 *
 * হুক ১ (Manifest): <provider android:name="com.mrtk.core.TKGate" ...> ভেতরে meta-data mrtk_src = config.json লিংক
 * হুক ২ (Smali):    invoke-static {p0, v0}, Lcom/mrtk/core/TKCore;->mrtk(Landroid/app/Activity;Ljava/lang/String;)V
 * দুই হুকই শেষে একই ইঞ্জিন (TKCore) চালু করে।
 */
public final class TKCore {

    // লোগো ফাইলের নাম আর ব্যাজের লেখা (JSON থেকে বদলে যায়)
    public static String LOGO_FILE = "MrtkLogo.png";
    public static String BADGE_TEXT = "MOD APK";
    // রঙ: হিরো শুরু/মাঝ/শেষ, বাটন শুরু/মাঝ/শেষ (JSON থেকে বদলে যায়)
    static final int[] TH = {0xFF6FD6CF, 0xFFA7B6E2, 0xFF9A82D6, 0xFF21DCCB, 0xFF3BA6F2, 0xFF4D6BF1};

    // ক্রেডিট লেখা লুকানো অবস্থায় আছে (বদলালে ডায়ালগ কাজ করবে না)
    private static final int[] CR = {4, 22, 228, 255, 207, 183, 135, 50, 109, 53, 73, 203, 209, 224, 137, 177};
    private static final int CRX = -1525660943;

    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final String PREF = "tk_core_mrtk";

    static final Handler UI = new Handler(Looper.getMainLooper());
    static String sSrc;
    static Cfg sCfg;
    static boolean sCb, sFetching, sWait;
    static WeakReference<Dialog> sDlg;
    static WeakReference<Activity> sOnly, sCurAct, sDlgAct;

    private TKCore() { }

    static float S(double x) { return (float) Math.sin(x); }
    static float C(double x) { return (float) Math.cos(x); }

    static String cr() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < CR.length; i++) sb.append((char) (CR[i] ^ ((i * 29 + 0x47) & 0xFF)));
        return sb.toString();
    }

    static boolean ok(String s) {
        if (s == null || s.length() != CR.length) return false;
        int h = 0x811C9DC5;
        for (int i = 0; i < s.length(); i++) { h ^= s.charAt(i); h *= 16777619; }
        return (h ^ 0x6D2B79F5) == CRX;
    }

    // ========================== JSON কনফিগ ==========================
    static final class Cfg {
        boolean enabled = true, force, showAlways, cache = true;
        String minVersion = "", latest = "", title = "New Update Available", subtitle = "", badge = "MOD APK",
                btn = "UPDATE NOW", laterText = "Remind me later", url = "", logoFile = "MrtkLogo.png", msgId = "1";
        String[] features = new String[0], screens = new String[0];
        long remindMs = 3600000L;
        int maxPerDay = 0, delayMs = 400;
        final int[] colors = {TH[0], TH[1], TH[2], TH[3], TH[4], TH[5]};

        static String str(JSONObject o, String k, String def) {
            try { if (!o.has(k) || o.isNull(k)) return def; return o.optString(k, def); } catch (Throwable t) { return def; }
        }

        static String[] arr(JSONObject o, String k, int max) {
            try {
                JSONArray a = o.optJSONArray(k);
                if (a == null) return new String[0];
                ArrayList<String> l = new ArrayList<String>();
                for (int i = 0; i < a.length() && l.size() < max; i++) {
                    String s = a.optString(i, "");
                    if (s != null && s.trim().length() > 0) l.add(s);
                }
                return l.toArray(new String[0]);
            } catch (Throwable t) { return new String[0]; }
        }

        static void col(JSONObject co, String k, int[] out, int i) {
            try { if (co != null && co.has(k)) out[i] = Color.parseColor(co.optString(k, "")); } catch (Throwable t) { }
        }

        static Cfg parse(String js) {
            if (js == null) return null;
            try {
                JSONObject o = new JSONObject(js.trim());
                Cfg c = new Cfg();
                c.enabled = o.optBoolean("enabled", true);
                c.force = o.optBoolean("force", false);
                c.showAlways = o.optBoolean("show_always", false);
                c.cache = o.optBoolean("offline_cache", true);
                c.minVersion = str(o, "min_version", "");
                c.latest = str(o, "latest_version", "");
                c.title = str(o, "title", c.title);
                c.subtitle = str(o, "subtitle", c.latest.length() > 0 ? "v" + c.latest : "");
                c.badge = str(o, "badge", c.badge);
                c.btn = str(o, "button_text", c.btn);
                c.laterText = str(o, "later_text", c.laterText);
                c.url = str(o, "update_url", "");
                c.logoFile = str(o, "logo_file", c.logoFile);
                c.msgId = str(o, "message_id", c.msgId);
                c.features = arr(o, "features", 6);
                c.screens = arr(o, "screens", 20);
                c.remindMs = dur(str(o, "remind_after", "1h"), 3600000L);
                c.maxPerDay = o.optInt("max_per_day", 0);
                c.delayMs = Math.max(0, Math.min(10000, o.optInt("delay_ms", 400)));
                JSONObject co = o.optJSONObject("colors");
                col(co, "hero_start", c.colors, 0);
                col(co, "hero_mid", c.colors, 1);
                col(co, "hero_end", c.colors, 2);
                col(co, "btn_start", c.colors, 3);
                col(co, "btn_mid", c.colors, 4);
                col(co, "btn_end", c.colors, 5);
                return c;
            } catch (Throwable t) {
                return null;
            }
        }
    }

    // "30s" "5m" "1h" "2D" → মিলিসেকেন্ড
    static long dur(String s, long def) {
        try {
            s = s.trim().toLowerCase();
            if (s.length() == 0) return def;
            char u = s.charAt(s.length() - 1);
            long mul = 60000L;
            String n = s;
            if (u == 's') { mul = 1000L; n = s.substring(0, s.length() - 1); }
            else if (u == 'm') { mul = 60000L; n = s.substring(0, s.length() - 1); }
            else if (u == 'h') { mul = 3600000L; n = s.substring(0, s.length() - 1); }
            else if (u == 'd') { mul = 86400000L; n = s.substring(0, s.length() - 1); }
            return Math.max(1000L, (long) (Double.parseDouble(n.trim()) * mul));
        } catch (Throwable t) { return def; }
    }

    static int num(String s) {
        try { return s.length() == 0 ? 0 : Integer.parseInt(s); } catch (Throwable t) { return 0; }
    }

    // ভার্সন তুলনা: a>b হলে 1, সমান 0, a<b হলে -1
    static int cmp(String a, String b) {
        String[] x = (a == null ? "" : a).replaceAll("^[^0-9]+", "").split("[^0-9]+");
        String[] y = (b == null ? "" : b).replaceAll("^[^0-9]+", "").split("[^0-9]+");
        int n = Math.max(x.length, y.length);
        for (int i = 0; i < n; i++) {
            int p = num(i < x.length ? x[i] : ""), q = num(i < y.length ? y[i] : "");
            if (p != q) return p < q ? -1 : 1;
        }
        return 0;
    }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }

    static String installed(Context c) {
        try {
            String v = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
            return v == null ? "" : v;
        } catch (Throwable t) { return ""; }
    }

    static void snooze(Context c, Cfg cfg) {
        try { prefs(c).edit().putLong("snooze_" + cfg.msgId, System.currentTimeMillis() + cfg.remindMs).apply(); } catch (Throwable t) { }
    }

    // ========================== হুক ২: Smali ==========================
    public static void mrtk(Activity act, String url) {
        try {
            if (act == null) return;
            if (url != null && url.length() > 0) sSrc = url;
            sOnly = new WeakReference<Activity>(act);
            start(act.getApplicationContext());
        } catch (Throwable t) { }
    }

    // ========================== হুক ১: Manifest (TKGate এটাকে ডাকে) ==========================
    static void begin(Application app, String url) {
        try {
            if (url != null && url.length() > 0) sSrc = url;
            if (!sCb) { sCb = true; app.registerActivityLifecycleCallbacks(new LC()); }
            start(app);
        } catch (Throwable t) { }
    }

    static final class LC implements Application.ActivityLifecycleCallbacks {
        @Override public void onActivityCreated(Activity a, Bundle b) { }
        @Override public void onActivityStarted(Activity a) { }
        @Override public void onActivityResumed(Activity a) {
            try { sCurAct = new WeakReference<Activity>(a); maybeShow(a, false); } catch (Throwable t) { }
        }
        @Override public void onActivityPaused(Activity a) { }
        @Override public void onActivityStopped(Activity a) { }
        @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
        @Override public void onActivityDestroyed(Activity a) {
            try {
                Activity d = sDlgAct != null ? sDlgAct.get() : null;
                if (d == a) safeDismiss(sDlg != null ? sDlg.get() : null);
            } catch (Throwable t) { }
        }
    }

    // ========================== ইঞ্জিন ==========================
    static void start(final Context ctx) {
        try {
            if (sSrc == null || sSrc.length() == 0) return;
            if (!ok(cr())) return;
            if (sCfg == null) {
                Cfg cached = Cfg.parse(prefs(ctx).getString("cfg", null));
                if (cached != null && cached.enabled && cached.cache) { sCfg = cached; poke(); }
            }
            if (sFetching) return;
            sFetching = true;
            final String src = sSrc;
            new Thread(new Runnable() {
                @Override public void run() {
                    final String js = fetch(src);
                    UI.post(new Runnable() {
                        @Override public void run() { sFetching = false; apply(ctx, js); }
                    });
                }
            }).start();
        } catch (Throwable t) { sFetching = false; }
    }

    static void apply(Context ctx, String js) {
        try {
            if (js == null) return;                 // নেট নেই: ক্যাশে যা আছে তাই চলবে
            Cfg c = Cfg.parse(js);
            if (c == null) return;                  // JSON ভুল: কিছু বদলাবে না
            SharedPreferences.Editor ed = prefs(ctx).edit();
            if (!c.enabled) {                       // অনলাইনে বন্ধ করলে ক্যাশও মুছে যায়
                ed.remove("cfg").apply();
                sCfg = null;
                safeDismiss(sDlg != null ? sDlg.get() : null);
                return;
            }
            if (c.cache) ed.putString("cfg", js); else ed.remove("cfg");
            ed.apply();
            sCfg = c;
            poke();
        } catch (Throwable t) { }
    }

    static String fetch(String src) {
        HttpURLConnection cn = null;
        try {
            String u = src + (src.indexOf('?') >= 0 ? "&" : "?") + "_=" + System.currentTimeMillis();
            cn = (HttpURLConnection) new URL(u).openConnection();
            cn.setConnectTimeout(8000);
            cn.setReadTimeout(8000);
            cn.setUseCaches(false);
            cn.setInstanceFollowRedirects(true);
            cn.setRequestProperty("Cache-Control", "no-cache");
            cn.setRequestProperty("Pragma", "no-cache");
            cn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) TKCore/1.0");
            if (cn.getResponseCode() != 200) return null;
            InputStream in = cn.getInputStream();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n, tot = 0;
            while ((n = in.read(buf)) > 0 && tot < 262144) { bo.write(buf, 0, n); tot += n; }
            in.close();
            String s = new String(bo.toByteArray(), "UTF-8");
            if (s.length() > 0 && s.charAt(0) == '\uFEFF') s = s.substring(1);
            s = s.trim();
            return s.length() == 0 ? null : s;
        } catch (Throwable t) {
            return null;
        } finally {
            if (cn != null) { try { cn.disconnect(); } catch (Throwable t2) { } }
        }
    }

    static void poke() {
        try {
            Activity a = sOnly != null ? sOnly.get() : null;
            boolean explicit = a != null;
            if (a == null && sCurAct != null) a = sCurAct.get();
            if (a != null) maybeShow(a, explicit);
        } catch (Throwable t) { }
    }

    static boolean screenOk(Cfg c, Activity a) {
        if (c.screens.length == 0) return true;
        String n = a.getClass().getName().toLowerCase();
        for (String s : c.screens) if (n.indexOf(s.toLowerCase()) >= 0) return true;
        return false;
    }

    static void maybeShow(final Activity act, boolean explicit) {
        try {
            final Cfg c = sCfg;
            if (c == null || !c.enabled || act == null || sWait) return;
            if (act.isFinishing() || act.isDestroyed()) return;
            Dialog cur = sDlg != null ? sDlg.get() : null;
            if (cur != null && cur.isShowing()) return;
            if (!explicit && !screenOk(c, act)) return;
            String ver = installed(act);
            final boolean force = c.force || (c.minVersion.length() > 0 && cmp(ver, c.minVersion) < 0);
            boolean need = c.showAlways || c.latest.length() == 0 || cmp(c.latest, ver) > 0;
            if (!need && !force) return;
            SharedPreferences sp = prefs(act);
            long now = System.currentTimeMillis(), day = now / 86400000L;
            if (!force) {
                if (now < sp.getLong("snooze_" + c.msgId, 0L)) return;
                if (c.maxPerDay > 0 && sp.getLong("day", -1L) == day && sp.getInt("cnt", 0) >= c.maxPerDay) return;
            }
            final String credit = cr();
            if (!ok(credit)) return;
            sWait = true;
            UI.postDelayed(new Runnable() {
                @Override public void run() {
                    sWait = false;
                    try {
                        if (act.isFinishing() || act.isDestroyed()) return;
                        Dialog d2 = sDlg != null ? sDlg.get() : null;
                        if (d2 != null && d2.isShowing()) return;
                        SharedPreferences p2 = prefs(act);
                        long dd = System.currentTimeMillis() / 86400000L;
                        int cnt = p2.getLong("day", -1L) == dd ? p2.getInt("cnt", 0) : 0;
                        p2.edit().putLong("day", dd).putInt("cnt", cnt + 1).apply();
                        build(act, c, credit, force);
                    } catch (Throwable t) { }
                }
            }, c.delayMs);
        } catch (Throwable t) { sWait = false; }
    }

    private static void build(final Activity act, final Cfg cfg, final String credit, final boolean force) {
        LOGO_FILE = cfg.logoFile;
        BADGE_TEXT = cfg.badge;
        System.arraycopy(cfg.colors, 0, TH, 0, 6);
        Dialog old = sDlg != null ? sDlg.get() : null;
        if (old != null) safeDismiss(old);

        final Dialog dlg = new Dialog(act);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dlg.setCancelable(!force);
        dlg.setCanceledOnTouchOutside(false);
        Window hw = dlg.getWindow();
        if (hw != null) hw.setFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);

        DisplayMetrics dm = act.getResources().getDisplayMetrics();
        final float den = dm.density;
        final ArrayList<Animator> anims = new ArrayList<Animator>();
        final int ins = (int) (GlassCard.INS * den);
        final int bodyW = (int) Math.min(dm.widthPixels * 0.86f - 2 * ins, 330 * den);

        // ---------- রুট (3D টিল্ট + ভাসমান আলোর কণা) ----------
        final TiltRoot root = new TiltRoot(act);
        root.setClickable(true);
        root.setClipChildren(false);
        root.addView(new BokehField(act), new FrameLayout.LayoutParams(MATCH, MATCH));

        final FrameLayout stage = new FrameLayout(act);
        stage.setClipChildren(false);
        stage.setClipToPadding(false);
        stage.setCameraDistance(9000 * den);
        root.addView(stage, new FrameLayout.LayoutParams(bodyW + 2 * ins, WRAP, Gravity.CENTER));
        root.target = stage;

        // ---------- কাঁচের কার্ড ----------
        final GlassCard card = new GlassCard(act);
        stage.addView(card, new FrameLayout.LayoutParams(MATCH, WRAP));

        final LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setClipChildren(false);
        col.setClipToPadding(false);
        col.setPadding(ins, ins, ins, ins + (int) (22 * den));
        card.addView(col, new FrameLayout.LayoutParams(MATCH, WRAP));

        // ---------- হিরো: কয়েন লোগো, পেডেস্টাল, অরবিট ----------
        final HeroView hero = new HeroView(act, loadAsset(act), appIcon(act));
        col.addView(hero, new LinearLayout.LayoutParams(MATCH, (int) (bodyW * 146f / 330f)));

        // ---------- শিরোনাম + ছোট লেখা ----------
        final TextView title = tv(act, cfg.title, 23, Color.WHITE, Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setGravity(Gravity.CENTER);
        title.setMaxLines(2);
        title.setShadowLayer(5 * den, 0, 2.5f * den, 0xB0285C9C);
        col.addView(title, new LinearLayout.LayoutParams(MATCH, WRAP));
        final TextView mod = tv(act, cfg.subtitle, 14, 0xFF59658A, Typeface.create("sans-serif", Typeface.NORMAL));
        mod.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(MATCH, WRAP);
        mlp.topMargin = (int) (3 * den);
        col.addView(mod, mlp);

        // ---------- ফিচার লাইন (আইকন কোড দিয়ে আঁকা) ----------
        final ArrayList<View> lines = new ArrayList<View>();
        String[] fs = cfg.features;
        int kind = 0;
        for (String s : fs) {
            if (s == null || s.trim().length() == 0) continue;
            LinearLayout row = new LinearLayout(act);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setCameraDistance(6000 * den);
            row.addView(new FeatureIcon(act, kind++), new LinearLayout.LayoutParams((int) (36 * den), (int) (29 * den)));
            row.addView(tv(act, s, 14, 0xFF2D3652, Typeface.create("sans-serif-medium", Typeface.NORMAL)),
                    new LinearLayout.LayoutParams(0, WRAP, 1f));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(MATCH, WRAP);
            rlp.leftMargin = (int) (31 * den * bodyW / (330 * den));
            rlp.rightMargin = (int) (16 * den);
            rlp.topMargin = lines.isEmpty() ? (int) (12 * den) : 0;
            col.addView(row, rlp);
            lines.add(row);
        }

        // ---------- বাটন ----------
        final GlowButton btn = new GlowButton(act, cfg.btn);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(MATCH, (int) (62 * den));
        bp.topMargin = (int) (8 * den);
        bp.leftMargin = (int) (18 * den);
        bp.rightMargin = (int) (18 * den);
        col.addView(btn, bp);

        // ---------- পরে মনে করিয়ে দিন (জোর করা আপডেট হলে থাকে না) ----------
        final TextView later = force ? null : tv(act, cfg.laterText, 12.5f, 0xFF6B7791, Typeface.create("sans-serif-medium", Typeface.NORMAL));
        if (later != null) {
            later.setGravity(Gravity.CENTER);
            later.getPaint().setUnderlineText(true);
            later.setPadding(0, (int) (8 * den), 0, (int) (6 * den));
            later.setClickable(true);
            col.addView(later, new LinearLayout.LayoutParams(MATCH, WRAP));
        }

        // ---------- ক্রেডিট ----------
        final TextView cv = tv(act, credit, 10.5f, 0xFF7C88A6, Typeface.create("sans-serif-medium", Typeface.NORMAL));
        cv.setGravity(Gravity.CENTER);
        cv.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(MATCH, WRAP);
        cp.topMargin = (int) (2 * den);
        col.addView(cv, cp);

        // ---------- ডায়ালগ সেটআপ ----------
        dlg.setContentView(root);
        final Handler gh = new Handler(Looper.getMainLooper());
        final Runnable guard = new Runnable() {
            @Override public void run() {
                try {
                    boolean good = ok(credit)
                            && cv.getParent() == col && col.getParent() == card
                            && cv.getVisibility() == View.VISIBLE && col.getVisibility() == View.VISIBLE
                            && card.getVisibility() == View.VISIBLE && stage.getVisibility() == View.VISIBLE
                            && credit.equals(cv.getText().toString())
                            && cv.getAlpha() > 0.3f && cv.getTextSize() >= 8 * den
                            && Color.alpha(cv.getCurrentTextColor()) > 120
                            && cv.getWidth() > 0 && cv.getHeight() > 0;
                    if (!good) { safeDismiss(dlg); return; }
                    gh.postDelayed(this, 700);
                } catch (Throwable t) { safeDismiss(dlg); }
            }
        };
        dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface di) {
                gh.removeCallbacks(guard);
                for (Animator a : anims) { try { a.cancel(); } catch (Throwable t) { } }
            }
        });

        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    if (!ok(credit) || !credit.equals(cv.getText().toString())) { safeDismiss(dlg); return; }
                    if (force) { openLink(act, cfg.url); return; }
                    snooze(act, cfg);
                    exit(dlg, root, stage, anims, new Runnable() {
                        @Override public void run() { openLink(act, cfg.url); }
                    });
                } catch (Throwable t) { }
            }
        });
        if (later != null) {
            later.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    try {
                        snooze(act, cfg);
                        exit(dlg, root, stage, anims, null);
                    } catch (Throwable t) { }
                }
            });
        }
        if (!force) {
            dlg.setOnCancelListener(new DialogInterface.OnCancelListener() {
                @Override public void onCancel(DialogInterface di) { snooze(act, cfg); }
            });
        }

        dlg.show();
        sDlg = new WeakReference<Dialog>(dlg);
        sDlgAct = new WeakReference<Activity>(act);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(MATCH, MATCH);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0.6f);
        }

        // ---------- লুপ অ্যানিমেশন ----------
        final float[] cur = {0f, 0f};
        final ValueAnimator tilt = ValueAnimator.ofFloat(0f, 1f);
        tilt.setDuration(4000);
        tilt.setRepeatCount(ValueAnimator.INFINITE);
        tilt.setInterpolator(new LinearInterpolator());
        tilt.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator va) {
                float t = SystemClock.uptimeMillis() / 1000f;
                cur[0] += (root.tx - cur[0]) * 0.16f;
                cur[1] += (root.ty - cur[1]) * 0.16f;
                stage.setRotationX(cur[0] + S(t * 0.9f) * 2.5f);
                stage.setRotationY(cur[1] + S(t * 0.7f) * 3.5f);
            }
        });
        anims.add(tilt);

        final Matrix tm = new Matrix();
        final LinearGradient[] tg = {null};
        ValueAnimator shim = ValueAnimator.ofFloat(0f, 1f);
        shim.setDuration(2600);
        shim.setStartDelay(1200);
        shim.setRepeatCount(ValueAnimator.INFINITE);
        shim.setInterpolator(new LinearInterpolator());
        shim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator va) {
                int tw = title.getWidth();
                if (tw <= 0) return;
                if (tg[0] == null) {
                    tg[0] = new LinearGradient(0, 0, tw * 0.5f, 0,
                            new int[]{0xFFFFFFFF, 0xFFA6F3FF, 0xFFFFFFFF}, null, Shader.TileMode.CLAMP);
                    title.getPaint().setShader(tg[0]);
                }
                float f = (Float) va.getAnimatedValue();
                tm.setTranslate(-tw * 0.5f + f * tw * 2f, 0);
                tg[0].setLocalMatrix(tm);
                title.invalidate();
            }
        });
        shim.start();
        anims.add(shim);

        ValueAnimator flo = ValueAnimator.ofFloat(0f, 1f);
        flo.setDuration(3000);
        flo.setStartDelay(1300);
        flo.setRepeatCount(ValueAnimator.INFINITE);
        flo.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator va) {
                float t = SystemClock.uptimeMillis() / 1000f;
                for (int i = 0; i < lines.size(); i++) lines.get(i).setTranslationY(S(t * 2.2f + i * 0.9f) * 1.4f * den);
                mod.setTranslationY(S(t * 1.8f) * 1.2f * den);
            }
        });
        flo.start();
        anims.add(flo);

        ObjectAnimator cg = ObjectAnimator.ofFloat(cv, "alpha", 0.65f, 1f);
        cg.setDuration(1100);
        cg.setStartDelay(1400);
        cg.setRepeatCount(ValueAnimator.INFINITE);
        cg.setRepeatMode(ValueAnimator.REVERSE);
        cg.start();
        anims.add(cg);

        // ---------- এন্ট্রি অ্যানিমেশন (3D) ----------
        root.setAlpha(0f);
        root.animate().alpha(1f).setDuration(220).start();
        stage.setAlpha(0f);
        stage.setScaleX(0.6f);
        stage.setScaleY(0.6f);
        stage.setRotationX(-55f);
        stage.setTranslationY(80 * den);
        stage.animate().alpha(1f).scaleX(1f).scaleY(1f).rotationX(0f).translationY(0f)
                .setStartDelay(0).setDuration(620).setInterpolator(new OvershootInterpolator(1.15f))
                .withEndAction(new Runnable() {
                    @Override public void run() { if (dlg.isShowing()) tilt.start(); }
                }).start();

        enter(hero, 0, 0, 0.9f, -25f, 0, 260, 560, new OvershootInterpolator(1.1f));
        enter(title, 0, 16 * den, 0.9f, 0, 0, 430, 440, new OvershootInterpolator(1.2f));
        enter(mod, 0, 12 * den, 1f, 0, 0, 520, 400, new DecelerateInterpolator());
        for (int i = 0; i < lines.size(); i++) {
            enter(lines.get(i), -30 * den, 0, 1f, -75f, 0, 640 + i * 90L, 420, new DecelerateInterpolator());
        }
        enter(btn, 0, 40 * den, 0.8f, 50f, 0, 860, 560, new OvershootInterpolator(1.6f));
        if (later != null) enter(later, 0, 10 * den, 1f, 0, 0, 1000, 320, new DecelerateInterpolator());
        enter(cv, 0, 10 * den, 1f, 0, 0, 1050, 320, new DecelerateInterpolator());

        gh.postDelayed(guard, 1800);
    }

    private static void enter(View v, float fx, float fy, float fs, float frx, float fry,
                              long delay, long dur, TimeInterpolator ip) {
        v.setAlpha(0f);
        v.setTranslationX(fx);
        v.setTranslationY(fy);
        v.setScaleX(fs);
        v.setScaleY(fs);
        v.setRotationX(frx);
        v.setRotationY(fry);
        v.animate().alpha(1f).translationX(0f).translationY(0f).scaleX(1f).scaleY(1f)
                .rotationX(0f).rotationY(0f).setStartDelay(delay).setDuration(dur).setInterpolator(ip).start();
    }

    private static void exit(final Dialog dlg, View root, View stage, ArrayList<Animator> anims, final Runnable after) {
        for (Animator a : anims) { try { a.cancel(); } catch (Throwable t) { } }
        stage.animate().cancel();
        stage.animate().scaleX(0.7f).scaleY(0.7f).rotationX(45f).translationY(stage.getHeight() * 0.3f).alpha(0f)
                .setStartDelay(0).setDuration(380).setInterpolator(new AccelerateInterpolator(1.4f)).start();
        root.animate().alpha(0f).setStartDelay(0).setDuration(380).start();
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override public void run() {
                try { if (after != null) after.run(); } catch (Throwable t) { }
                safeDismiss(dlg);
            }
        }, 400);
    }

    static void safeDismiss(Dialog d) {
        try { if (d != null && d.isShowing()) d.dismiss(); } catch (Throwable t) { }
    }

    static void openLink(Activity a, String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
        } catch (Throwable t) { }
    }

    static TextView tv(Context c, String s, float sp, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(tf);
        return t;
    }

    // চ্যানেল লোগো খোঁজা: assets → APK এর যেকোনো জায়গা (MrtkLogo.png)
    static Bitmap loadAsset(Context c) {
        String[] names = {LOGO_FILE, "access/" + LOGO_FILE, "assets/" + LOGO_FILE};
        for (String n : names) {
            Bitmap b = dec(openAsset(c, n));
            if (b != null) return trim(b);
        }
        ZipFile z = null;
        try {
            z = new ZipFile(c.getApplicationInfo().sourceDir);
            String want = LOGO_FILE.toLowerCase();
            Enumeration<? extends ZipEntry> en = z.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                String nm = e.getName().toLowerCase();
                if (!e.isDirectory() && (nm.equals(want) || nm.endsWith("/" + want))) {
                    Bitmap b = dec(z.getInputStream(e));
                    if (b != null) return trim(b);
                }
            }
        } catch (Throwable t) {
        } finally {
            if (z != null) { try { z.close(); } catch (Throwable t2) { } }
        }
        return null;
    }

    static InputStream openAsset(Context c, String n) {
        try { return c.getAssets().open(n); } catch (Throwable t) { return null; }
    }

    static Bitmap dec(InputStream in) {
        if (in == null) return null;
        try {
            Bitmap bm = BitmapFactory.decodeStream(in);
            if (bm == null) return null;
            int mx = Math.max(bm.getWidth(), bm.getHeight());
            if (mx > 360) {
                float sc = 360f / mx;
                bm = Bitmap.createScaledBitmap(bm, Math.max(1, (int) (bm.getWidth() * sc)),
                        Math.max(1, (int) (bm.getHeight() * sc)), true);
            }
            return bm;
        } catch (Throwable t) {
            return null;
        } finally {
            try { in.close(); } catch (Throwable t2) { }
        }
    }

    // চারপাশের ফাঁকা (স্বচ্ছ) অংশ কেটে লোগো মাঝখানে বড় করে বসানো
    static Bitmap trim(Bitmap b) {
        try {
            int w = b.getWidth(), h = b.getHeight();
            int[] px = new int[w * h];
            b.getPixels(px, 0, w, 0, 0, w, h);
            int l = w, t = h, r = -1, bt = -1;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if ((px[y * w + x] >>> 24) > 24) {
                        if (x < l) l = x;
                        if (x > r) r = x;
                        if (y < t) t = y;
                        if (y > bt) bt = y;
                    }
                }
            }
            if (r < l || bt < t) return b;
            int cw = r - l + 1, ch = bt - t + 1;
            if (cw > w * 0.94f && ch > h * 0.94f) return b;
            int s = Math.max(cw, ch);
            Bitmap o = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(o);
            cv.drawBitmap(b, s / 2f - (l + r) / 2f, s / 2f - (t + bt) / 2f, null);
            return o;
        } catch (Throwable e) {
            return b;
        }
    }

    // অ্যাপের নিজের আইকন — গোল ঘর পুরো ভরাট, সঠিক সাইজে
    static Bitmap appIcon(Context c) {
        try {
            PackageManager pm = c.getPackageManager();
            Drawable dr = c.getApplicationInfo().loadIcon(pm);
            int s = 512;
            Bitmap out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(out);
            if (Build.VERSION.SDK_INT >= 26 && dr instanceof AdaptiveIconDrawable) {
                AdaptiveIconDrawable ad = (AdaptiveIconDrawable) dr;
                Drawable bg = ad.getBackground(), fg = ad.getForeground();
                int ex = s / 4;
                if (bg != null) { bg.setBounds(-ex, -ex, s + ex, s + ex); bg.draw(cv); }
                else cv.drawColor(Color.WHITE);
                if (fg != null) {
                    int L = s + 2 * ex;
                    Bitmap fb = Bitmap.createBitmap(L, L, Bitmap.Config.ARGB_8888);
                    fg.setBounds(0, 0, L, L);
                    fg.draw(new Canvas(fb));
                    Bitmap tf = trim(fb);
                    if (tf != fb) fitArt(cv, tf, s);
                    else { fg.setBounds(-ex, -ex, s + ex, s + ex); fg.draw(cv); }
                }
                return out;
            }
            Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
            dr.setBounds(0, 0, s, s);
            dr.draw(new Canvas(b));
            Bitmap tb = trim(b);
            if (opaque(tb) < 0.72f) cv.drawColor(Color.WHITE);
            fitArt(cv, tb, s);
            return out;
        } catch (Throwable t) {
            return null;
        }
    }

    // ভরাট ছবির মতো লোগো হলে পুরো গোল ঢেকে দেয়, চিহ্ন/অক্ষর হলে ৮০% জায়গায় বসায়
    static void fitArt(Canvas cv, Bitmap art, int s) {
        int w = art.getWidth(), h = art.getHeight();
        float sc = opaque(art) >= 0.72f ? (float) s / Math.min(w, h) : s * 0.80f / Math.max(w, h);
        float dw = w * sc, dh = h * sc;
        Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        cv.drawBitmap(art, null, new RectF(s / 2f - dw / 2f, s / 2f - dh / 2f, s / 2f + dw / 2f, s / 2f + dh / 2f), bp);
    }

    static float opaque(Bitmap b) {
        try {
            int w = b.getWidth(), h = b.getHeight(), tot = 0, op = 0;
            int[] row = new int[w];
            for (int y = 0; y < h; y += 4) {
                b.getPixels(row, 0, w, 0, y, w, 1);
                for (int x = 0; x < w; x += 4) { tot++; if ((row[x] >>> 24) > 200) op++; }
            }
            return tot == 0 ? 0f : op / (float) tot;
        } catch (Throwable t) {
            return 1f;
        }
    }

    // ============================ 3D টিল্ট রুট ============================
    static final class TiltRoot extends FrameLayout {
        View target;
        float tx, ty;

        TiltRoot(Context c) { super(c); }

        @Override public boolean dispatchTouchEvent(MotionEvent e) {
            try {
                int a = e.getActionMasked();
                if (target != null && target.getWidth() > 0) {
                    if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
                        float nx = (e.getX() - (target.getLeft() + target.getWidth() / 2f)) / (target.getWidth() / 2f);
                        float ny = (e.getY() - (target.getTop() + target.getHeight() / 2f)) / (target.getHeight() / 2f);
                        nx = Math.max(-1f, Math.min(1f, nx));
                        ny = Math.max(-1f, Math.min(1f, ny));
                        ty = nx * 10f;
                        tx = -ny * 8f;
                    } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                        tx = 0f;
                        ty = 0f;
                    }
                }
            } catch (Throwable t) { }
            return super.dispatchTouchEvent(e);
        }
    }

    // ============================ ভাসমান আলোর কণা (পেছনে) ============================
    static final class BokehField extends View {
        final float d;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Random r = new Random();
        final int[] cols = {0x5CE1E6, 0xB69CFF, 0xFFFFFF};
        float[] f;
        final long t0 = SystemClock.uptimeMillis();
        float last;
        boolean live;

        BokehField(Context c) { super(c); d = c.getResources().getDisplayMetrics().density; }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            f = new float[26 * 6];
            for (int i = 0; i < f.length; i += 6) {
                f[i] = r.nextFloat() * w;
                f[i + 1] = r.nextFloat() * h;
                f[i + 2] = (10 + r.nextFloat() * 26) * d;
                f[i + 3] = (1.2f + r.nextFloat() * 2.2f) * d;
                f[i + 4] = r.nextInt(3);
                f[i + 5] = r.nextFloat() * 6.28f;
            }
        }

        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); live = true; invalidate(); }
        @Override protected void onDetachedFromWindow() { live = false; super.onDetachedFromWindow(); }

        @Override protected void onDraw(Canvas c) {
            if (f != null) {
                float t = (SystemClock.uptimeMillis() - t0) / 1000f;
                float dt = Math.min(0.05f, Math.max(0f, t - last));
                last = t;
                int w = getWidth(), h = getHeight();
                for (int i = 0; i < f.length; i += 6) {
                    f[i + 1] -= f[i + 2] * dt;
                    f[i] += S(t * 0.6f + f[i + 5]) * 10 * d * dt;
                    if (f[i + 1] < -10 * d) { f[i + 1] = h + 10 * d; f[i] = r.nextFloat() * w; }
                    float tw = 0.55f + 0.45f * S(t * 1.5f + f[i + 5]);
                    int rgb = cols[(int) f[i + 4]];
                    p.setColor(Color.argb((int) (26 * tw), (rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255));
                    c.drawCircle(f[i], f[i + 1], f[i + 3] * 2.2f, p);
                    p.setColor(Color.argb((int) (120 * tw), (rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255));
                    c.drawCircle(f[i], f[i + 1], f[i + 3], p);
                }
            }
            if (live) postInvalidateOnAnimation();
        }
    }

    // ============================ কাঁচের মতো বরফ ভাঙা (ছোঁয়া অনুযায়ী, প্রতিবার আলাদা) ============================
    static final class Hole {
        static final float HOLD = 0.9f, MELT = 0.45f;
        final float x, y, born, d;
        final Random r;
        float rel = -1f, k = 0.55f, lastT;
        final Path poly = new Path();
        final float[][] rays;
        final float[] web;
        int wn = 0;
        final float[] shd;
        final Path[] shp;
        final float[] trail = new float[40 * 4];
        int tn = 0;

        Hole(float x, float y, float born, float d, Random r, float pressure) {
            this.x = x;
            this.y = y;
            this.born = born;
            this.d = d;
            this.r = r;
            lastT = born;
            float pr = Math.max(0f, Math.min(1f, pressure));
            float base = (24 + r.nextFloat() * 14 + pr * 12) * d;
            float a0 = r.nextFloat() * 6.28f;
            int n = 6 + r.nextInt(7);
            for (int i = 0; i < n; i++) {
                float ang = a0 + (float) (i * Math.PI * 2 / n) + (r.nextFloat() - 0.5f) * (float) (Math.PI / n);
                float rr = base * (0.35f + r.nextFloat() * 0.75f);
                if (i == 0) poly.moveTo(C(ang) * rr, S(ang) * rr); else poly.lineTo(C(ang) * rr, S(ang) * rr);
            }
            poly.close();

            int m = 5 + r.nextInt(7);
            rays = new float[m][];
            for (int i = 0; i < m; i++) {
                float ang = a0 + (float) (i * Math.PI * 2 / m) + (r.nextFloat() - 0.5f) * 0.9f;
                int segs = 2 + r.nextInt(4);
                float[] pts = new float[(segs + 1) * 2];
                float px = 0, py = 0;
                for (int s = 1; s <= segs; s++) {
                    float len = (8 + r.nextFloat() * 16) * d * (0.7f + r.nextFloat() * 0.8f);
                    ang += (r.nextFloat() - 0.5f) * 0.7f;
                    px += C(ang) * len;
                    py += S(ang) * len;
                    pts[s * 2] = px;
                    pts[s * 2 + 1] = py;
                }
                rays[i] = pts;
            }
            web = new float[m * 3 * 4];
            int rings = 1 + r.nextInt(3);
            for (int kk = 1; kk <= rings; kk++) {
                for (int i = 0; i < m; i++) {
                    if (r.nextFloat() > 0.75f) continue;
                    float[] A = rays[i], B = rays[(i + 1) % m];
                    int ka = Math.min(kk, A.length / 2 - 1), kb = Math.min(kk, B.length / 2 - 1);
                    web[wn++] = A[ka * 2];
                    web[wn++] = A[ka * 2 + 1];
                    web[wn++] = B[kb * 2];
                    web[wn++] = B[kb * 2 + 1];
                }
            }
            int sc = 8 + r.nextInt(8);
            shd = new float[sc * 6];
            shp = new Path[sc];
            for (int i = 0; i < sc; i++) {
                float ang = r.nextFloat() * 6.28f, dist = r.nextFloat() * base * 0.5f, sp = (50 + r.nextFloat() * 120) * d;
                shd[i * 6] = C(ang) * dist;
                shd[i * 6 + 1] = S(ang) * dist;
                shd[i * 6 + 2] = C(ang) * sp;
                shd[i * 6 + 3] = S(ang) * sp - 70 * d;
                shd[i * 6 + 4] = r.nextFloat() * 360f;
                shd[i * 6 + 5] = (r.nextFloat() - 0.5f) * 720f;
                float z = (3 + r.nextFloat() * 6) * d, b0 = r.nextFloat() * 6.28f;
                Path q = new Path();
                q.moveTo(C(b0) * z, S(b0) * z);
                q.lineTo(C(b0 + 1.7f + r.nextFloat()) * z * (0.6f + r.nextFloat() * 0.5f), S(b0 + 1.7f + r.nextFloat()) * z);
                q.lineTo(C(b0 + 3.8f + r.nextFloat()) * z, S(b0 + 3.8f + r.nextFloat()) * z * (0.6f + r.nextFloat() * 0.5f));
                q.close();
                shp[i] = q;
            }
        }

        // আঙুল টানলে ফাটল আঙুলের পথ ধরে চলে
        void addTrail(float px, float py) {
            if (tn >= 40) return;
            float jx = (r.nextFloat() - 0.5f) * 6 * d, jy = (r.nextFloat() - 0.5f) * 6 * d;
            float ba = r.nextFloat() * 6.28f, bl = (5 + r.nextFloat() * 9) * d;
            trail[tn * 4] = px + jx;
            trail[tn * 4 + 1] = py + jy;
            trail[tn * 4 + 2] = px + jx + C(ba) * bl;
            trail[tn * 4 + 3] = py + jy + S(ba) * bl;
            tn++;
        }

        void release(float t) { if (rel < 0) rel = t; }

        boolean done(float t) { return rel >= 0 && t >= rel + HOLD + MELT; }

        // যত বেশি চেপে ধরবেন, তত বড় ভাঙবে
        void update(float t) {
            if (rel < 0 && t - born > 5f) rel = t;
            float hold = (rel < 0 ? t : rel) - born;
            float target = 0.6f + 0.8f * Math.min(1f, hold / 0.7f);
            float dt = Math.min(0.05f, Math.max(0f, t - lastT));
            lastT = t;
            k += (target - k) * Math.min(1f, dt * 14f);
        }

        void shape(Path out, Matrix m) {
            m.setScale(k, k);
            m.postTranslate(x, y);
            poly.transform(m, out);
        }

        float skinA(float t) {
            float a = t - born;
            if (a < 0.08f) return 1f - 0.5f * (a / 0.08f);
            if (rel < 0 || t < rel + HOLD) return 0.5f;
            return Math.min(1f, 0.5f + 0.5f * (t - rel - HOLD) / MELT);
        }

        float lineA(float t) {
            if (rel < 0 || t < rel + HOLD) return 1f;
            return Math.max(0f, 1f - (t - rel - HOLD) / MELT);
        }

        void overlay(Canvas c, float t, Paint p, Paint st, Path edge) {
            float la = lineA(t), g = Math.min(1f, (t - born) / 0.1f) * k;
            st.setStrokeCap(Paint.Cap.ROUND);
            st.setStrokeWidth(1.5f * d);
            st.setColor(Color.argb((int) (210 * la), 255, 255, 255));
            c.drawPath(edge, st);
            for (float[] pts : rays) {
                for (int s = 0; s + 3 < pts.length; s += 2) {
                    float x1 = x + pts[s] * g, y1 = y + pts[s + 1] * g, x2 = x + pts[s + 2] * g, y2 = y + pts[s + 3] * g;
                    st.setStrokeWidth(2f * d);
                    st.setColor(Color.argb((int) (215 * la), 255, 255, 255));
                    c.drawLine(x1, y1, x2, y2, st);
                    st.setStrokeWidth(0.9f * d);
                    st.setColor(Color.argb((int) (200 * la), 100, 165, 225));
                    c.drawLine(x1, y1, x2, y2, st);
                }
            }
            st.setStrokeWidth(1.1f * d);
            st.setColor(Color.argb((int) (150 * la), 255, 255, 255));
            for (int i = 0; i + 3 < wn; i += 4) {
                c.drawLine(x + web[i] * g, y + web[i + 1] * g, x + web[i + 2] * g, y + web[i + 3] * g, st);
            }
            float px = x, py = y;
            for (int i = 0; i < tn; i++) {
                float qx = trail[i * 4], qy = trail[i * 4 + 1];
                st.setStrokeWidth(1.8f * d);
                st.setColor(Color.argb((int) (215 * la), 255, 255, 255));
                c.drawLine(px, py, qx, qy, st);
                st.setStrokeWidth(0.8f * d);
                st.setColor(Color.argb((int) (200 * la), 100, 165, 225));
                c.drawLine(px, py, qx, qy, st);
                st.setColor(Color.argb((int) (170 * la), 255, 255, 255));
                c.drawLine(qx, qy, trail[i * 4 + 2], trail[i * 4 + 3], st);
                px = qx;
                py = qy;
            }
        }

        void shards(Canvas c, float t, Paint p, Paint st) {
            float a = t - born;
            if (a > 1.0f) return;
            float fade = 1f - a;
            p.setColor(Color.argb((int) (210 * fade), 227, 243, 255));
            st.setStrokeWidth(1f * d);
            st.setColor(Color.argb((int) (230 * fade), 255, 255, 255));
            for (int i = 0; i < shp.length; i++) {
                float sx = x + shd[i * 6] + shd[i * 6 + 2] * a, sy = y + shd[i * 6 + 1] + shd[i * 6 + 3] * a + 520 * d * a * a;
                c.save();
                c.translate(sx, sy);
                c.rotate(shd[i * 6 + 4] + shd[i * 6 + 5] * a);
                c.drawPath(shp[i], p);
                c.drawPath(shp[i], st);
                c.restore();
            }
        }
    }

    static void clipOut(Canvas c, Path p) {
        if (Build.VERSION.SDK_INT >= 26) c.clipOutPath(p);
        else c.clipPath(p, Region.Op.DIFFERENCE);
    }

    // ============================ কাঁচের কার্ড (frosted glass) ============================
    static final class GlassCard extends FrameLayout {
        static final float INS = 14f, RAD = 28f;
        final float d;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Random rnd = new Random(11);
        final RectF rf = new RectF(), rh = new RectF();
        final Matrix mx = new Matrix(), hm = new Matrix();
        final Path hp = new Path(), heroP = new Path();
        float hb;
        LinearGradient baseG, heroH, heroV, shineG, skinG;
        RadialGradient halo;
        final ArrayList<Hole> holes = new ArrayList<Hole>();
        Hole act;
        float lx, ly;
        final long t0 = SystemClock.uptimeMillis();
        boolean live;
        int W, H;

        GlassCard(Context c) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;
            setWillNotDraw(false);
            setClipChildren(false);
            setClipToPadding(false);
            st.setStyle(Paint.Style.STROKE);
            setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View v, Outline o) {
                    o.setRoundRect((int) (INS * d), (int) (INS * d), v.getWidth() - (int) (INS * d), v.getHeight() - (int) (INS * d), RAD * d);
                }
            });
            setElevation(10 * d);
        }

        float now() { return (SystemClock.uptimeMillis() - t0) / 1000f; }

        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); live = true; invalidate(); }
        @Override protected void onDetachedFromWindow() { live = false; super.onDetachedFromWindow(); }

        static int lerp(int a, int b, float f) {
            int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * f);
            int g = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * f);
            int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * f);
            return 0xFF000000 | (r << 16) | (g << 8) | bl;
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            W = w;
            H = h;
            holes.clear();
            act = null;
            if (w <= 0 || h <= 0) return;
            float l = INS * d, t = INS * d, r = w - l, b = h - t, u = (r - l) / 330f, rr = RAD * d;
            int c0 = 0xFFEEF1F9, c1 = 0xFFE4E9F4;
            baseG = new LinearGradient(0, t, 0, b, c0, c1, Shader.TileMode.CLAMP);
            hb = Math.min(t + 190f * u, b - 40f * d);
            heroP.reset();
            heroP.moveTo(l, hb);
            heroP.lineTo(l, t + rr);
            rh.set(l, t, l + 2 * rr, t + 2 * rr);
            heroP.arcTo(rh, 180f, 90f, false);
            heroP.lineTo(r - rr, t);
            rh.set(r - 2 * rr, t, r, t + 2 * rr);
            heroP.arcTo(rh, 270f, 90f, false);
            heroP.lineTo(r, hb);
            heroP.close();
            heroH = new LinearGradient(l, 0, r, 0, new int[]{TH[0], TH[1], TH[2]}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
            int end = lerp(c0, c1, (hb - t) / (b - t));
            int rgb = end & 0x00FFFFFF;
            heroV = new LinearGradient(0, t, 0, hb, new int[]{rgb, 0x10000000 | rgb, 0x66000000 | rgb, 0xE6000000 | rgb, end},
                    new float[]{0f, 0.35f, 0.65f, 0.88f, 1f}, Shader.TileMode.CLAMP);
            skinG = new LinearGradient(0, t, 0, b, new int[]{0xFFC4E2EE, 0xFFE8ECF6, 0xFFE4E9F4}, null, Shader.TileMode.CLAMP);
            shineG = new LinearGradient(0, 0, w * 0.4f, h * 0.3f, new int[]{0x00FFFFFF, 0x55FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP);
            halo = new RadialGradient(w / 2f, t + 58 * u, 110 * u, new int[]{0x66FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP);
        }

        @Override protected void onDraw(Canvas c) {
            if (baseG == null) return;
            float t = now();
            float l = INS * d, tp = INS * d, r = W - l, b = H - tp, rad = RAD * d;
            float pulse = 0.6f + 0.4f * S(t * 2f);

            // বাইরের নীলচে আলো (glow)
            st.setStrokeWidth(3f * d);
            for (int i = 0; i < 4; i++) {
                float e = (i * 3f + 1.5f) * d;
                rf.set(l - e, tp - e, r + e, b + e);
                st.setColor(Color.argb((int) ((46 - i * 10) * pulse), 120, 235, 255));
                c.drawRoundRect(rf, rad + e, rad + e, st);
            }

            for (int i = holes.size() - 1; i >= 0; i--) {
                if (holes.get(i).done(t)) { if (holes.get(i) == act) act = null; holes.remove(i); }
            }
            boolean cut = !holes.isEmpty();
            if (cut) {
                c.save();
                for (int i = 0; i < holes.size(); i++) {
                    Hole hl = holes.get(i);
                    hl.update(t);
                    hl.shape(hp, hm);
                    clipOut(c, hp);
                }
            }
            rf.set(l, tp, r, b);
            sh.setShader(baseG);
            c.drawRoundRect(rf, rad, rad, sh);
            sh.setShader(heroH);
            c.drawPath(heroP, sh);
            sh.setShader(halo);
            c.drawPath(heroP, sh);
            sh.setShader(heroV);
            c.drawPath(heroP, sh);
            mx.setTranslate(((t % 4f) / 4f) * W * 2.0f - W * 0.7f, 0);
            shineG.setLocalMatrix(mx);
            sh.setShader(shineG);
            c.drawRoundRect(rf, rad, rad, sh);
            st.setStrokeWidth(1.8f * d);
            st.setColor(0xD9FFFFFF);
            rh.set(l + 0.9f * d, tp + 0.9f * d, r - 0.9f * d, b - 0.9f * d);
            c.drawRoundRect(rh, rad - d, rad - d, st);
            st.setStrokeWidth(1f * d);
            st.setColor(0x88B9E7F5);
            c.drawRoundRect(rf, rad, rad, st);
            if (cut) {
                c.restore();
                c.save();
                c.clipRect(l, tp, r, b);
                sh.setShader(skinG);
                for (int i = 0; i < holes.size(); i++) {
                    Hole hl = holes.get(i);
                    hl.shape(hp, hm);
                    sh.setAlpha((int) (255 * hl.skinA(t)));
                    c.drawPath(hp, sh);
                    p.setColor(Color.argb((int) (40 * hl.lineA(t)), 255, 255, 255));
                    c.drawPath(hp, p);
                }
                sh.setAlpha(255);
                c.restore();
            }
        }

        @Override protected void dispatchDraw(Canvas c) {
            super.dispatchDraw(c);
            if (baseG == null) return;
            float t = now();
            if (!holes.isEmpty()) {
                c.save();
                c.clipRect(INS * d, INS * d, W - INS * d, H - INS * d);
                for (int i = 0; i < holes.size(); i++) {
                    Hole hl = holes.get(i);
                    hl.shape(hp, hm);
                    hl.overlay(c, t, p, st, hp);
                    hl.shards(c, t, p, st);
                }
                c.restore();
            }
            if (live) postInvalidateOnAnimation();
        }

        @Override public boolean dispatchTouchEvent(MotionEvent e) {
            try {
                int a = e.getActionMasked();
                float t = now();
                if (a == MotionEvent.ACTION_DOWN) {
                    if (act != null) act.release(t);
                    if (holes.size() >= 3) holes.remove(0);
                    act = new Hole(e.getX(), e.getY(), t, d, rnd, e.getPressure());
                    holes.add(act);
                    lx = e.getX();
                    ly = e.getY();
                } else if (a == MotionEvent.ACTION_MOVE && act != null) {
                    float dx = e.getX() - lx, dy = e.getY() - ly;
                    if (dx * dx + dy * dy > 196 * d * d) {
                        act.addTrail(e.getX(), e.getY());
                        lx = e.getX();
                        ly = e.getY();
                    }
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    if (act != null) act.release(t);
                    act = null;
                }
            } catch (Throwable t) { }
            super.dispatchTouchEvent(e);
            return true;
        }
    }

    // ============================ হিরো: কয়েন লোগো + পেডেস্টাল + অরবিট + সার্কিট ============================
    static final class HeroView extends View {
        static final float CX = 165f, CY = 58f, CR = 35f, FR = 29f;
        final float d;
        final Bitmap a, b;
        int idx = 0;
        boolean swapped, downIn, live;
        float u = 1f, flipStart = -10f;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path wave = new Path(), star = new Path(), gear = new Path(), tri = new Path();
        final RectF rf = new RectF();
        final Matrix mx = new Matrix();
        final Handler h = new Handler(Looper.getMainLooper());
        final long t0 = SystemClock.uptimeMillis();
        final float[] pos = new float[2];
        BitmapShader sa, sb;
        final LinearGradient rimG, badgeG, discG1, discG2, robG, bShine;
        final RadialGradient glowG;
        final SweepGradient discSweep;
        final float[][] lines = {
            {125, 40, 96, 40, 96, 46, 84, 46}, {120, 66, 86, 66, 86, 80, 40, 80}, {122, 90, 84, 90, 84, 114, 82, 114},
            {140, 100, 110, 100, 110, 128, 70, 128, 70, 140},
            {205, 40, 234, 40, 234, 37, 248, 37}, {210, 66, 240, 66, 240, 78, 300, 78}, {208, 92, 246, 92, 246, 103, 250, 103},
            {190, 100, 222, 100, 222, 126, 262, 126, 262, 140}};
        final float[] lens = new float[8];
        final float[][] tiles = {{69, 46, 0}, {68, 114, 1}, {261, 37, 2}, {263, 103, 3}};
        final float[][] sparks = {{205, 27}, {126, 22}, {150, 12}, {284, 52}, {47, 56}, {236, 104}, {96, 98}, {185, 18}};
        final int[] sparkCol = {0xFFFFFFFF, 0xFFFFE08A, 0xFF9CF3FF, 0xFFFFFFFF, 0xFF9CF3FF, 0xFFFFE08A, 0xFFFFFFFF, 0xFFFFE08A};
        final Runnable flip = new Runnable() {
            @Override public void run() {
                doFlip();
                h.postDelayed(this, 3400);
            }
        };

        HeroView(Context c, Bitmap a, Bitmap b) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;
            this.a = a;
            this.b = b;
            st.setStyle(Paint.Style.STROKE);
            st.setStrokeCap(Paint.Cap.ROUND);
            st.setStrokeJoin(Paint.Join.ROUND);
            tp.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            tp.setTextAlign(Paint.Align.CENTER);
            // তারা
            for (int i = 0; i < 10; i++) {
                float ang = (float) (-Math.PI / 2 + i * Math.PI / 5), rr = (i % 2 == 0) ? 1f : 0.45f;
                if (i == 0) star.moveTo(C(ang) * rr, S(ang) * rr); else star.lineTo(C(ang) * rr, S(ang) * rr);
            }
            star.close();
            // গিয়ার (মাঝে ফুটো)
            gear.setFillType(Path.FillType.EVEN_ODD);
            boolean first = true;
            for (int i = 0; i < 8; i++) {
                float base = i * 45f;
                float[] ang = {base - 17f, base - 9f, base + 9f, base + 17f};
                float[] rad = {0.72f, 1f, 1f, 0.72f};
                for (int k = 0; k < 4; k++) {
                    double ar = Math.toRadians(ang[k]);
                    if (first) { gear.moveTo(C(ar) * rad[k], S(ar) * rad[k]); first = false; }
                    else gear.lineTo(C(ar) * rad[k], S(ar) * rad[k]);
                }
            }
            gear.close();
            gear.addCircle(0f, 0f, 0.36f, Path.Direction.CW);
            tri.moveTo(-0.45f, -0.7f);
            tri.lineTo(0.8f, 0f);
            tri.lineTo(-0.45f, 0.7f);
            tri.close();
            for (int i = 0; i < lines.length; i++) {
                float s = 0;
                for (int k = 0; k + 3 < lines[i].length; k += 2) {
                    float dx = lines[i][k + 2] - lines[i][k], dy = lines[i][k + 3] - lines[i][k + 1];
                    s += (float) Math.sqrt(dx * dx + dy * dy);
                }
                lens[i] = s;
            }
            rimG = new LinearGradient(0, -CR, 0, CR, new int[]{0xFFFFF3BF, 0xFFE8B13A, 0xFFFFE18B}, null, Shader.TileMode.CLAMP);
            glowG = new RadialGradient(0, 0, 64, new int[]{0x99FFE6A0, 0x00FFE6A0}, null, Shader.TileMode.CLAMP);
            badgeG = new LinearGradient(0, 110.5f, 0, 131.5f, 0xFFFFEBAE, 0xFFE9B04B, Shader.TileMode.CLAMP);
            bShine = new LinearGradient(0, 0, 24, 8, new int[]{0x00FFFFFF, 0xAAFFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP);
            discG1 = new LinearGradient(0, 104, 0, 126, 0xFFC9C4F2, 0xFF8582CC, Shader.TileMode.CLAMP);
            discG2 = new LinearGradient(0, 98, 0, 114, 0xFFFBF8FF, 0xFFC8C1EE, Shader.TileMode.CLAMP);
            robG = new LinearGradient(0, -24, 0, 28, 0xFF6EF5A0, 0xFF2FC4D8, Shader.TileMode.CLAMP);
            discSweep = new SweepGradient(CX, 115, new int[]{0xFF5DF2E6, 0xFFFF7BB0, 0xFFFFFFFF, 0xFF5DF2E6}, null);
            sa = faceShader(a);
            sb = faceShader(b);
        }

        static BitmapShader faceShader(Bitmap bm) {
            if (bm == null) return null;
            BitmapShader s = new BitmapShader(bm, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            float sc = (2 * FR) / Math.min(bm.getWidth(), bm.getHeight());
            Matrix m = new Matrix();
            m.setScale(sc, sc);
            m.postTranslate(-bm.getWidth() * sc / 2f, -bm.getHeight() * sc / 2f);
            s.setLocalMatrix(m);
            return s;
        }

        void doFlip() {
            flipStart = (SystemClock.uptimeMillis() - t0) / 1000f;
            swapped = false;
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            live = true;
            h.postDelayed(flip, 2800);
            invalidate();
        }

        @Override protected void onDetachedFromWindow() {
            live = false;
            h.removeCallbacks(flip);
            super.onDetachedFromWindow();
        }

        @Override protected void onSizeChanged(int w, int hh, int ow, int oh) {
            super.onSizeChanged(w, hh, ow, oh);
            u = w / 330f;
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX() / u - CX, y = e.getY() / u - CY;
            boolean in = x * x + y * y < (CR + 8) * (CR + 8);
            int ac = e.getActionMasked();
            if (ac == MotionEvent.ACTION_DOWN) { downIn = in; return in; }
            if (ac == MotionEvent.ACTION_UP && downIn && in) { doFlip(); downIn = false; return true; }
            return downIn;
        }

        void pointOn(int i, float dist) {
            float[] L = lines[i];
            for (int k = 0; k + 3 < L.length; k += 2) {
                float dx = L[k + 2] - L[k], dy = L[k + 3] - L[k + 1];
                float sl = (float) Math.sqrt(dx * dx + dy * dy);
                if (dist <= sl || k + 5 >= L.length) {
                    float f = sl == 0 ? 0 : Math.min(1f, dist / sl);
                    pos[0] = L[k] + dx * f;
                    pos[1] = L[k + 1] + dy * f;
                    return;
                }
                dist -= sl;
            }
        }

        void wave(Canvas c, float x0, float x1, float y0, float amp, int color, float t, float speed) {
            wave.reset();
            int n = 28;
            for (int i = 0; i <= n; i++) {
                float f = i / (float) n;
                float x = x0 + (x1 - x0) * f;
                float ph = (f + t * speed) % 1f;
                float e = (float) Math.exp(-Math.pow((ph - 0.5f) * 8f, 2));
                float y = y0 - amp * e * C((ph - 0.5f) * 26f);
                if (i == 0) wave.moveTo(x, y); else wave.lineTo(x, y);
            }
            st.setStrokeWidth(3.2f);
            st.setColor((color & 0x00FFFFFF) | 0x44000000);
            c.drawPath(wave, st);
            st.setStrokeWidth(1.2f);
            st.setColor(color);
            c.drawPath(wave, st);
        }

        void ring(Canvas c, int ri, boolean front, float t) {
            float rx = ri == 0 ? 80f : 64f, ry = ri == 0 ? 17f : 12f, rot = ri == 0 ? -9f : 7f;
            float phi = ri == 0 ? t * 1.9f : 2f - t * 1.4f;
            c.save();
            c.translate(CX, 84f);
            c.rotate(rot);
            rf.set(-rx, -ry, rx, ry);
            float s0 = front ? 0f : 180f;
            st.setStrokeWidth(4f);
            st.setColor(0x33FFD27A);
            c.drawArc(rf, s0, 180f, false, st);
            st.setStrokeWidth(1.3f);
            st.setColor(ri == 0 ? 0xCCFFFFFF : 0x99FFE7A8);
            c.drawArc(rf, s0, 180f, false, st);
            float sy = S(phi);
            if ((sy > 0) == front) {
                float x = rx * C(phi), y = ry * sy;
                p.setColor(0x66FFE18A);
                c.drawCircle(x, y, 5f, p);
                p.setColor(0xFFFFF2B8);
                c.drawCircle(x, y, 2.2f, p);
            }
            c.restore();
        }

        void icon(Canvas c, int kind, float t) {
            p.setColor(0xFF6A79AB);
            switch (kind) {
                case 0:
                    c.drawPath(tri, p);
                    break;
                case 1:
                    c.rotate(t * 30f);
                    c.drawPath(gear, p);
                    break;
                case 2:
                    c.drawRoundRect(-0.7f, -0.75f, 0.7f, 0.85f, 0.18f, 0.18f, p);
                    p.setColor(0xFF4F5F94);
                    c.drawRoundRect(-0.35f, -0.95f, 0.35f, -0.55f, 0.1f, 0.1f, p);
                    p.setColor(0xFFDDE3F6);
                    c.drawRect(-0.4f, -0.15f, 0.4f, -0.02f, p);
                    c.drawRect(-0.4f, 0.22f, 0.22f, 0.35f, p);
                    break;
                default:
                    c.drawRoundRect(-0.9f, -0.7f, 0.9f, 0.5f, 0.35f, 0.35f, p);
                    tmpTail(c);
                    st.setStrokeWidth(0.13f);
                    st.setColor(0xFFDDE3F6);
                    rf.set(-0.55f, -0.3f, -0.12f, 0.08f);
                    c.drawArc(rf, 200, 140, false, st);
                    rf.set(0.12f, -0.3f, 0.55f, 0.08f);
                    c.drawArc(rf, 200, 140, false, st);
                    break;
            }
        }

        void tmpTail(Canvas c) {
            wave.reset();
            wave.moveTo(-0.45f, 0.4f);
            wave.lineTo(-0.7f, 0.95f);
            wave.lineTo(0.05f, 0.4f);
            wave.close();
            c.drawPath(wave, p);
        }

        void robot(Canvas c) {
            sh.setShader(robG);
            c.drawRoundRect(-13f, -4f, 13f, 22f, 5f, 5f, sh);
            rf.set(-13f, -22f, 13f, 4f);
            c.drawArc(rf, 180f, 180f, true, sh);
            c.drawRoundRect(-19f, -3f, -15f, 13f, 2f, 2f, sh);
            c.drawRoundRect(15f, -3f, 19f, 13f, 2f, 2f, sh);
            c.drawRoundRect(-8f, 20f, -3f, 29f, 2f, 2f, sh);
            c.drawRoundRect(3f, 20f, 8f, 29f, 2f, 2f, sh);
            st.setStrokeWidth(2f);
            st.setColor(0xFF4DE08E);
            c.drawLine(-8f, -17f, -12f, -25f, st);
            c.drawLine(8f, -17f, 12f, -25f, st);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(-6f, -11f, 2f, p);
            c.drawCircle(6f, -11f, 2f, p);
            c.drawRoundRect(-11f, 3f, 11f, 15f, 3f, 3f, p);
            tp.setTextSize(9f);
            tp.setColor(0xFF1E5BD6);
            c.drawText("APK", 0f, 12f, tp);
        }

        @Override protected void onDraw(Canvas c) {
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            c.save();
            c.scale(u, u);

            // সার্কিট রেখা + চলন্ত আলোর বিন্দু
            for (int i = 0; i < lines.length; i++) {
                float[] L = lines[i];
                st.setStrokeWidth(0.9f);
                st.setColor(0x73FFFFFF);
                for (int k = 0; k + 3 < L.length; k += 2) c.drawLine(L[k], L[k + 1], L[k + 2], L[k + 3], st);
                p.setColor(0xB3FFFFFF);
                c.drawCircle(L[L.length - 2], L[L.length - 1], 1.8f, p);
                pointOn(i, (t * 38f + i * 0.37f * lens[i]) % lens[i]);
                p.setColor(0x4D9CF3FF);
                c.drawCircle(pos[0], pos[1], 4f, p);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(pos[0], pos[1], 1.5f, p);
            }
            p.setColor(0x55FFFFFF);
            for (int r = 0; r < 3; r++) for (int k = 0; k < 4; k++) {
                c.drawCircle(30 + k * 4f, 56 + r * 4f, 0.7f, p);
                c.drawCircle(284 + k * 4f, 62 + r * 4f, 0.7f, p);
            }
            wave(c, 22f, 70f, 82f, 9f, 0xFF5DF2E6, t, 0.45f);
            wave(c, 270f, 312f, 78f, 9f, 0xFFFF7BB0, t, 0.4f);

            // আইকন টাইল
            for (int i = 0; i < tiles.length; i++) {
                float bob = S(t * 1.6f + i * 1.3f) * 2f, x = tiles[i][0], y = tiles[i][1] + bob;
                rf.set(x - 13f, y - 13f, x + 13f, y + 13f);
                p.setColor(0x73FFFFFF);
                c.drawRoundRect(rf, 7f, 7f, p);
                st.setStrokeWidth(0.9f);
                st.setColor(0xB3FFFFFF);
                c.drawRoundRect(rf, 7f, 7f, st);
                c.save();
                c.translate(x, y);
                c.scale(7f, 7f);
                icon(c, (int) tiles[i][2], t);
                c.restore();
            }

            // মেঝের আলো + পেছনের অরবিট
            float pl = 0.7f + 0.3f * S(t * 2.4f);
            for (int k = 0; k < 3; k++) {
                float rxx = 70f - k * 9f, ryy = 15f - k * 3f;
                rf.set(CX - rxx, 113f - ryy, CX + rxx, 113f + ryy);
                p.setColor(Color.argb((int) ((26 + 14 * k) * pl), 90, 230, 235));
                c.drawOval(rf, p);
            }
            ring(c, 0, false, t);
            ring(c, 1, false, t);

            // পেডেস্টাল
            rf.set(CX - 52f, 104f, CX + 52f, 126f);
            sh.setShader(discG1);
            c.drawOval(rf, sh);
            mx.setRotate(t * 90f, CX, 115f);
            discSweep.setLocalMatrix(mx);
            st.setShader(discSweep);
            st.setStrokeWidth(1.8f);
            c.drawOval(rf, st);
            st.setShader(null);
            rf.set(CX - 40f, 98f, CX + 40f, 114f);
            sh.setShader(discG2);
            c.drawOval(rf, sh);
            st.setStrokeWidth(1.2f);
            st.setColor(0xCCFFD98A);
            c.drawOval(rf, st);

            // কয়েন
            float intro = 1f;
            if (t < 0.9f) { float x = t / 0.9f - 1f; intro = 1f + 2.70158f * x * x * x + 1.70158f * x * x; }
            float sx = 1f, ft = (t - flipStart) / 0.6f;
            if (ft >= 0f && ft <= 1f) {
                float ang = ft * 3.1416f;
                sx = Math.max(0.03f, Math.abs(C(ang)));
                if (!swapped && ang >= 1.5708f) { swapped = true; if (a != null && b != null) idx ^= 1; }
            }
            c.save();
            c.translate(CX, CY + S(t * 2f) * 2.5f);
            c.scale(sx * intro, intro);
            sh.setShader(glowG);
            sh.setAlpha((int) (255 * (0.7f + 0.3f * S(t * 2.6f))));
            c.drawCircle(0f, 0f, 64f, sh);
            sh.setAlpha(255);
            sh.setShader(rimG);
            c.drawCircle(0f, 0f, CR, sh);
            p.setColor(0xFFC98A22);
            c.drawCircle(0f, 0f, CR - 4.2f, p);
            p.setColor(0xFFFFF3C9);
            c.drawCircle(0f, 0f, CR - 5.4f, p);
            BitmapShader cur = idx == 0 ? (sa != null ? sa : sb) : (sb != null ? sb : sa);
            if (cur != null) {
                sh.setShader(cur);
                c.drawCircle(0f, 0f, FR, sh);
            } else {
                robot(c);
            }
            p.setColor(0x38FFFFFF);
            rf.set(-22f, -30f, 12f, -8f);
            c.drawOval(rf, p);
            st.setStrokeWidth(1.6f);
            st.setColor(0xCCFFFFFF);
            rf.set(-CR + 1.5f, -CR + 1.5f, CR - 1.5f, CR - 1.5f);
            c.drawArc(rf, t * 140f, 46f, false, st);
            c.restore();

            ring(c, 0, true, t);
            ring(c, 1, true, t);

            // MOD APK ব্যাজ
            c.save();
            c.translate(0f, S(t * 2.2f + 1f) * 1.2f);
            p.setColor(0x33000000);
            tp.setTextSize(10.5f);
            float bw = Math.max(74f, tp.measureText(BADGE_TEXT) + 26f);
            rf.set(CX - bw / 2f + 5f, 128f, CX + bw / 2f - 5f, 134f);
            c.drawOval(rf, p);
            rf.set(CX - bw / 2f, 110.5f, CX + bw / 2f, 131.5f);
            sh.setShader(badgeG);
            c.drawRoundRect(rf, 10.5f, 10.5f, sh);
            mx.setTranslate(CX - 50f + ((t % 2.4f) / 2.4f) * 110f, 111f);
            bShine.setLocalMatrix(mx);
            sh.setShader(bShine);
            c.drawRoundRect(rf, 10.5f, 10.5f, sh);
            st.setStrokeWidth(1f);
            st.setColor(0xE6FFFFFF);
            c.drawRoundRect(rf, 10.5f, 10.5f, st);
            tp.setTextSize(10.5f);
            tp.setColor(0xFF6B3E0E);
            c.drawText(BADGE_TEXT, CX, 125.2f, tp);
            c.restore();

            // তারা + ঝিকিমিকি
            float[][] stars = {{221f, 79f, 11f}, {111f, 49f, 7f}};
            for (int i = 0; i < stars.length; i++) {
                c.save();
                c.translate(stars[i][0], stars[i][1] + S(t * 1.7f + i * 2f) * 2f);
                c.rotate(S(t * 1.3f + i) * 14f);
                float k = stars[i][2] * (1f + 0.1f * S(t * 3f + i));
                c.scale(k, k);
                p.setColor(0xFFFFC73A);
                c.drawPath(star, p);
                st.setStrokeWidth(0.12f);
                st.setColor(0xFFFFE9A8);
                c.drawPath(star, st);
                c.restore();
            }
            st.setStrokeWidth(1f);
            for (int i = 0; i < sparks.length; i++) {
                float s = S(t * 2.2f + i * 1.7f);
                if (s <= 0f) continue;
                float L = 4.5f * s;
                st.setColor((sparkCol[i] & 0x00FFFFFF) | ((int) (230 * s) << 24));
                c.drawLine(sparks[i][0] - L, sparks[i][1], sparks[i][0] + L, sparks[i][1], st);
                c.drawLine(sparks[i][0], sparks[i][1] - L, sparks[i][0], sparks[i][1] + L, st);
            }
            c.restore();
            if (live) postInvalidateOnAnimation();
        }
    }

    // ============================ ফিচার লাইনের আইকন (কোড দিয়ে আঁকা, চলন্ত) ============================
    static final class FeatureIcon extends View {
        final float d;
        final int kind;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path star = new Path(), shL = new Path(), shR = new Path(), shAll = new Path(), bolt = new Path(), gear = new Path();
        final long t0 = SystemClock.uptimeMillis();
        boolean live;

        FeatureIcon(Context c, int kind) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;
            this.kind = kind % 4;
            st.setStyle(Paint.Style.STROKE);
            st.setStrokeCap(Paint.Cap.ROUND);
            st.setStrokeJoin(Paint.Join.ROUND);
            for (int i = 0; i < 10; i++) {
                float ang = (float) (-Math.PI / 2 + i * Math.PI / 5), rr = (i % 2 == 0) ? 1f : 0.45f;
                if (i == 0) star.moveTo(C(ang) * rr, S(ang) * rr); else star.lineTo(C(ang) * rr, S(ang) * rr);
            }
            star.close();
            shR.moveTo(0f, -1f); shR.lineTo(0.85f, -0.65f); shR.lineTo(0.85f, 0.1f); shR.quadTo(0.85f, 0.75f, 0f, 1f); shR.close();
            shL.moveTo(0f, -1f); shL.lineTo(-0.85f, -0.65f); shL.lineTo(-0.85f, 0.1f); shL.quadTo(-0.85f, 0.75f, 0f, 1f); shL.close();
            shAll.moveTo(0f, -1f); shAll.lineTo(0.85f, -0.65f); shAll.lineTo(0.85f, 0.1f); shAll.quadTo(0.85f, 0.75f, 0f, 1f);
            shAll.quadTo(-0.85f, 0.75f, -0.85f, 0.1f); shAll.lineTo(-0.85f, -0.65f); shAll.close();
            bolt.moveTo(0.2f, -1f); bolt.lineTo(-0.55f, 0.2f); bolt.lineTo(-0.05f, 0.2f); bolt.lineTo(-0.25f, 1f);
            bolt.lineTo(0.55f, -0.25f); bolt.lineTo(0.05f, -0.25f); bolt.close();
            gear.setFillType(Path.FillType.EVEN_ODD);
            boolean first = true;
            for (int i = 0; i < 8; i++) {
                float base = i * 45f;
                float[] ang = {base - 17f, base - 9f, base + 9f, base + 17f};
                float[] rad = {0.72f, 1f, 1f, 0.72f};
                for (int k = 0; k < 4; k++) {
                    double ar = Math.toRadians(ang[k]);
                    if (first) { gear.moveTo(C(ar) * rad[k], S(ar) * rad[k]); first = false; }
                    else gear.lineTo(C(ar) * rad[k], S(ar) * rad[k]);
                }
            }
            gear.close();
            gear.addCircle(0f, 0f, 0.38f, Path.Direction.CW);
        }

        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); live = true; invalidate(); }
        @Override protected void onDetachedFromWindow() { live = false; super.onDetachedFromWindow(); }

        @Override protected void onDraw(Canvas c) {
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            float cy = getHeight() / 2f, cx = 22 * d, s = 10.5f * d;
            p.setColor(0xFF9AA5C0);
            c.drawCircle(5 * d, cy, 2 * d, p);
            c.save();
            c.translate(cx, cy);
            if (kind == 0) {
                c.rotate(S(t * 1.8f) * 12f);
                float k = s * (1f + 0.09f * S(t * 3.2f));
                c.scale(k, k);
                p.setColor(0xFFFFC53D);
                c.drawPath(star, p);
                c.save();
                c.translate(-0.12f, -0.16f);
                c.scale(0.5f, 0.5f);
                p.setColor(0x77FFFFFF);
                c.drawPath(star, p);
                c.restore();
            } else if (kind == 1) {
                c.scale(s, s);
                p.setColor(0xFF8DC5FF);
                c.drawPath(shL, p);
                p.setColor(0xFF3F7DE0);
                c.drawPath(shR, p);
                c.save();
                c.clipPath(shAll);
                float x = -1.2f + ((t % 2.4f) / 2.4f) * 2.6f;
                st.setStrokeWidth(0.22f);
                st.setColor(0x99FFFFFF);
                c.drawLine(x, -1f, x - 0.5f, 1f, st);
                c.restore();
            } else if (kind == 2) {
                float f = 0.55f + 0.45f * Math.abs(S(t * 6f) * S(t * 2.3f));
                float k = s * (0.95f + 0.08f * S(t * 5f));
                c.scale(k, k);
                p.setColor(Color.argb((int) (255 * Math.max(0.65f, f)), 255, 196, 36));
                c.drawPath(bolt, p);
            } else {
                c.save();
                c.rotate(t * 40f);
                c.scale(s, s);
                p.setColor(0xFF8A99B8);
                c.drawPath(gear, p);
                c.restore();
                c.translate(0.55f * s, 0.55f * s);
                p.setColor(0xFF2F8CF0);
                c.drawCircle(0f, 0f, 0.42f * s, p);
                st.setStrokeWidth(0.12f * s);
                st.setColor(0xFFFFFFFF);
                c.drawLine(-0.18f * s, 0f, -0.04f * s, 0.14f * s, st);
                c.drawLine(-0.04f * s, 0.14f * s, 0.2f * s, -0.14f * s, st);
            }
            c.restore();
            if (live) postInvalidateOnAnimation();
        }
    }

    // ============================ চকচকে নীল-সবুজ বাটন ============================
    static final class GlowButton extends View {
        final float d;
        final String text;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint tsh = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF(), rf = new RectF();
        final Matrix mx = new Matrix();
        LinearGradient fill, shine;
        float rad, tw, gap, ic;
        final long t0 = SystemClock.uptimeMillis();
        boolean live;
        int W, H;

        GlowButton(Context c, String text) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;
            this.text = text == null ? "" : text;
            st.setStyle(Paint.Style.STROKE);
            st.setStrokeCap(Paint.Cap.ROUND);
            st.setStrokeJoin(Paint.Join.ROUND);
            Typeface tf = Typeface.create("sans-serif-medium", Typeface.BOLD);
            tp.setTypeface(tf);
            tsh.setTypeface(tf);
            tsh.setColor(0x66183B9A);
            setClickable(true);
            setCameraDistance(6000 * d);
        }

        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); live = true; invalidate(); }
        @Override protected void onDetachedFromWindow() { live = false; animate().cancel(); super.onDetachedFromWindow(); }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            W = w;
            H = h;
            if (w <= 0 || h <= 0) return;
            r.set(10 * d, 9 * d, w - 10 * d, h - 9 * d);
            rad = r.height() / 2f;
            fill = new LinearGradient(r.left, 0, r.right, 0, new int[]{TH[3], TH[4], TH[5]},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            shine = new LinearGradient(0, 0, r.height() * 1.1f, r.height(), new int[]{0x00FFFFFF, 0x88FFFFFF, 0x00FFFFFF},
                    null, Shader.TileMode.CLAMP);
            float ts = r.height() * 0.40f;
            tp.setTextSize(ts);
            tw = tp.measureText(text);
            gap = ts * 0.5f;
            ic = ts * 0.95f;
            float total = tw + gap + ic;
            if (total > r.width() * 0.86f && total > 0) {
                float k = r.width() * 0.86f / total;
                ts *= k;
                tp.setTextSize(ts);
                tw = tp.measureText(text);
                gap = ts * 0.5f;
                ic = ts * 0.95f;
            }
            tsh.setTextSize(ts);
        }

        @Override protected void onDraw(Canvas c) {
            if (fill == null) return;
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            float pulse = 0.5f + 0.5f * S(t * 3f);
            st.setStrokeWidth(2.4f * d);
            for (int i = 0; i < 4; i++) {
                float e = (i * 2.2f + 1f) * d;
                rf.set(r.left - e, r.top - e, r.right + e, r.bottom + e);
                st.setColor(Color.argb((int) ((60 - i * 13) * (0.6f + 0.4f * pulse)), 70, 210, 255));
                c.drawRoundRect(rf, rad + e, rad + e, st);
            }
            float sc = 1f + 0.02f * S(t * 3f);
            c.save();
            c.scale(sc, sc, W / 2f, H / 2f);
            sh.setShader(fill);
            c.drawRoundRect(r, rad, rad, sh);
            p.setColor(0x55FFFFFF);
            rf.set(r.left + 8 * d, r.top + 2.5f * d, r.right - 8 * d, r.centerY());
            c.drawRoundRect(rf, rad * 0.8f, rad * 0.5f, p);
            mx.setTranslate(r.left + ((t % 2.2f) / 2.2f) * (r.width() * 1.7f) - r.width() * 0.4f, 0);
            shine.setLocalMatrix(mx);
            sh.setShader(shine);
            c.drawRoundRect(r, rad, rad, sh);
            st.setStrokeWidth(2f * d);
            st.setColor(0xE6FFFFFF);
            rf.set(r.left + d, r.top + d, r.right - d, r.bottom - d);
            c.drawRoundRect(rf, rad - d, rad - d, st);
            st.setStrokeWidth(1.2f * d);
            st.setColor(0xFF2D5FD0);
            c.drawRoundRect(r, rad, rad, st);

            float total = tw + gap + ic, x0 = W / 2f - total / 2f;
            float ty = r.centerY() - (tp.descent() + tp.ascent()) / 2f;
            tsh.setTextAlign(Paint.Align.LEFT);
            tp.setTextAlign(Paint.Align.LEFT);
            tp.setColor(0xFFFFFFFF);
            c.drawText(text, x0, ty + 1.6f * d, tsh);
            c.drawText(text, x0, ty, tp);
            float ix = x0 + tw + gap + ic / 2f, iy = r.centerY() + S(t * 4f) * 1.4f * d;
            st.setStrokeWidth(2.2f * d);
            st.setColor(0xFFFFFFFF);
            c.drawLine(ix, iy - ic * 0.45f, ix, iy + ic * 0.15f, st);
            c.drawLine(ix - ic * 0.28f, iy - ic * 0.12f, ix, iy + ic * 0.18f, st);
            c.drawLine(ix + ic * 0.28f, iy - ic * 0.12f, ix, iy + ic * 0.18f, st);
            c.drawLine(ix - ic * 0.42f, iy + ic * 0.2f, ix - ic * 0.42f, iy + ic * 0.45f, st);
            c.drawLine(ix - ic * 0.42f, iy + ic * 0.45f, ix + ic * 0.42f, iy + ic * 0.45f, st);
            c.drawLine(ix + ic * 0.42f, iy + ic * 0.45f, ix + ic * 0.42f, iy + ic * 0.2f, st);
            c.restore();
            if (live) postInvalidateOnAnimation();
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                animate().scaleX(0.93f).scaleY(0.93f).rotationX(14f).setStartDelay(0).setDuration(110)
                        .setInterpolator(new DecelerateInterpolator()).start();
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                animate().scaleX(1f).scaleY(1f).rotationX(0f).setStartDelay(0).setDuration(420)
                        .setInterpolator(new OvershootInterpolator(3f)).start();
            }
            return super.onTouchEvent(e);
        }
    }
}
