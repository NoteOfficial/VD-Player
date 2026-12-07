package com.tk.timertkd;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * timertkD - রিমোট কন্ট্রোল আপডেট ডায়ালগ (টাইমার সহ)।
 * hook: invoke-static {p0}, Lcom/tk/timertkd/TimerTkD;->show(Landroid/app/Activity;)V
 * কোনো XML / ছবি / বাইরের লাইব্রেরি নেই। সব UI কোড দিয়ে আঁকা।
 */
public final class TimerTkD {

    // ====== শুধু এই লিংকটা নিজের JSON লিংক দিয়ে বদলাবেন ======
    static final String CONTROL_URL = "https://pastebin.com/raw/YOUR_ID";

    // কার্ডের বাইরের গ্লো-এর জায়গা (dp)
    static final float GLOW = 16f;
    private static final String PREF = "timertkd_prefs";

    private static final Handler H = new Handler(Looper.getMainLooper());
    private static Dialog sDialog;
    private static Runnable sPending;
    private static Cfg sCfg;
    private static WeakReference<Activity> sAct;
    private static volatile boolean sFetching;
    private static String sShownRaw;                 // এই মুহূর্তে যে কনফিগ দেখানো হচ্ছে (তুলনার জন্য)
    private static UI sUI;
    private static WeakReference<Activity> sOwner;     // ডায়ালগ কোন Activity র
    private static Runnable sEarly;                    // নেট ধীর হলে সংরক্ষিত কনফিগ দেখানোর টাইমার
    private static DisplayMetrics DM;

    private TimerTkD() {
    }

    // ============================================================
    //  ছোট সাহায্যকারী ফাংশন
    // ============================================================
    static float dp(float v) {
        return v * DM.density;
    }

    static float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, DM);
    }

    static float sin(float x) {
        return (float) Math.sin(x);
    }

    static float cos(float x) {
        return (float) Math.cos(x);
    }

    static int al(float v) {
        if (v < 0f) return 0;
        if (v > 255f) return 255;
        return (int) v;
    }

    static float easeOutBack(float x) {
        if (x <= 0f) return 0f;
        if (x >= 1f) return 1f;
        float c1 = 1.70158f;
        float c3 = c1 + 1f;
        float k = x - 1f;
        return 1f + c3 * k * k * k + c1 * k * k;
    }

    // ============================================================
    //  পাবলিক এন্ট্রি পয়েন্ট (hook এখানে ডাকে)
    // ============================================================
    public static void show(final Activity act) {
        try {
            if (act == null) return;
            sAct = new WeakReference<Activity>(act);
            if (sFetching) return;
            sFetching = true;

            // আগে সংরক্ষিত কনফিগ থাকলে: নেট ধীর হলে ২.৫ সেকেন্ড পর সেটাই দেখাবে
            cancelEarly();
            final String cached = loadCache(act);
            if (cached != null) {
                try {
                    final Cfg cc = Cfg.parse(cached);
                    if (cc.enabled) {
                        sEarly = new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    sEarly = null;
                                    if (alive(act)) handleCfg(act, cc, cached);
                                } catch (Throwable t) {
                                    // ignore
                                }
                            }
                        };
                        H.postDelayed(sEarly, 2500L);
                    }
                } catch (Throwable t) {
                    saveCache(act, null);
                }
            }

            new Thread(new Runnable() {
                @Override
                public void run() {
                    Res r = new Res();
                    try {
                        r = fetch();
                    } catch (Throwable t) {
                        r = new Res();
                    }
                    sFetching = false;
                    final Res fr = r;
                    try {
                        act.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    onFetch(act, fr);
                                } catch (Throwable t) {
                                    // কিছু করার নেই, অ্যাপ চলবে
                                }
                            }
                        });
                    } catch (Throwable t) {
                        // ignore
                    }
                }
            }).start();
        } catch (Throwable t) {
            sFetching = false;
        }
    }

    /** অনলাইনে JSON আনার ফল পেলে কী করবে। */
    private static void onFetch(Activity act, Res r) {
        cancelEarly();
        if (r.kind == 1 && r.cfg != null) {
            if (r.cfg.enabled) {
                // অনলাইনে আপডেট চালু: ফোনে সংরক্ষণ করে দেখাও
                saveCache(act, r.raw);
                handleCfg(act, r.cfg, r.raw);
            } else {
                // অনলাইনে আপডেট বন্ধ: সংরক্ষিত কনফিগও মুছে ফেলো
                removeAll(act);
            }
        } else if (r.kind == 2) {
            // লিংক/JSON সরিয়ে ফেলা হয়েছে
            removeAll(act);
        } else {
            // অফলাইন বা এরর: সংরক্ষিত কনফিগ থেকে দেখাও
            String cached = loadCache(act);
            if (cached == null) return;
            try {
                Cfg cc = Cfg.parse(cached);
                if (cc.enabled) handleCfg(act, cc, cached);
            } catch (Throwable t) {
                saveCache(act, null);
            }
        }
    }

    private static void handleCfg(Activity act, Cfg c, String raw) {
        sCfg = c;
        if (!alive(act)) return;
        Activity owner = sOwner == null ? null : sOwner.get();
        boolean showing = sDialog != null && sDialog.isShowing() && owner == act;
        if (showing && raw.equals(sShownRaw)) return;
        if (showing && sUI != null && sUI.timerOpen) {
            // ব্যবহারকারী টাইমার স্ক্রিনে আছে: ব্যাঘাত না করে নতুন কনফিগ পরের বার থেকে
            sShownRaw = raw;
            return;
        }
        sShownRaw = raw;
        long left = snoozeLeft(act);
        if (left > 0L) {
            schedule(left);
            return;
        }
        display(act, c);
    }

    /** আপডেট সরানো হলে: সংরক্ষিত কনফিগ, টাইমার সব মুছে ডায়ালগ বন্ধ। */
    private static void removeAll(Context ctx) {
        saveCache(ctx, null);
        try {
            ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                    .remove("until").remove("set_at").apply();
        } catch (Throwable t) {
            // ignore
        }
        cancelPending();
        sShownRaw = null;
        sCfg = null;
        try {
            if (sUI != null && sDialog != null && sDialog.isShowing()) sUI.closeAnimated();
            else dismissCurrent();
        } catch (Throwable t) {
            dismissCurrent();
        }
    }

    private static void cancelEarly() {
        try {
            if (sEarly != null) H.removeCallbacks(sEarly);
            sEarly = null;
        } catch (Throwable t) {
            // ignore
        }
    }

    static String loadCache(Context ctx) {
        try {
            return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("cfg", null);
        } catch (Throwable t) {
            return null;
        }
    }

    static void saveCache(Context ctx, String raw) {
        try {
            SharedPreferences.Editor e = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit();
            if (raw == null) e.remove("cfg");
            else e.putString("cfg", raw);
            e.apply();
        } catch (Throwable t) {
            // ignore
        }
    }

    static boolean alive(Activity a) {
        try {
            return a != null && !a.isFinishing() && !a.isDestroyed();
        } catch (Throwable t) {
            return false;
        }
    }

    // ============================================================
    //  নেটওয়ার্ক
    // ============================================================
    /** kind: 0 = নেট/এরর (অফলাইন ধরা হবে), 1 = ঠিকমতো JSON পাওয়া গেছে, 2 = লিংক/JSON সরানো। */
    static final class Res {
        int kind = 0;
        Cfg cfg;
        String raw;
    }

    private static Res fetch() {
        Res r = new Res();
        HttpURLConnection c = null;
        InputStream in = null;
        try {
            c = (HttpURLConnection) new URL(CONTROL_URL).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setUseCaches(false);
            c.setRequestMethod("GET");
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) timertkD");
            c.setRequestProperty("Cache-Control", "no-cache");
            int code = c.getResponseCode();
            if (code == 404 || code == 410) {
                r.kind = 2;
                return r;
            }
            if (code != 200) return r;
            in = c.getInputStream();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1) {
                bo.write(buf, 0, n);
            }
            String s = new String(bo.toByteArray(), "UTF-8");
            if (s.length() > 0 && s.charAt(0) == '\uFEFF') s = s.substring(1);
            s = s.trim();
            if (s.length() == 0) {
                r.kind = 2;
                return r;
            }
            Cfg cfg = Cfg.parse(s);
            r.cfg = cfg;
            r.raw = s;
            r.kind = 1;
            return r;
        } catch (Throwable t) {
            r.kind = 0;
            return r;
        } finally {
            try {
                if (in != null) in.close();
            } catch (Throwable t) {
                // ignore
            }
            try {
                if (c != null) c.disconnect();
            } catch (Throwable t) {
                // ignore
            }
        }
    }

    // ============================================================
    //  JSON কনফিগ
    // ============================================================
    static final class Cfg {
        boolean enabled;
        boolean laterEnabled;
        String theme;
        String title;
        String message;
        String updateUrl;
        String updateBtn;
        String laterBtn;
        String timerTitle;
        String cancelBtn;
        String latest;
        String curLabel;
        String newLabel;
        String footer;
        final List<String> points = new ArrayList<String>();
        final List<Long> opts = new ArrayList<Long>();

        static Cfg parse(String s) throws Exception {
            JSONObject j = new JSONObject(s);
            Cfg c = new Cfg();
            c.enabled = bool(j, "enabled", false);
            c.laterEnabled = bool(j, "later_enabled", true);
            c.theme = str(j, "theme", "auto").toLowerCase(Locale.US);
            c.title = str(j, "title", "Update Required");
            c.message = str(j, "message",
                    "For a better, faster, and more secure experience, install the latest version of the application.");
            c.updateUrl = str(j, "update_url", "");
            c.updateBtn = str(j, "update_button", "Update Application");
            c.laterBtn = str(j, "later_button", "Remind me later");
            c.timerTitle = str(j, "timer_title", "You can use the app for");
            c.cancelBtn = str(j, "cancel_button", "Cancel");
            c.latest = str(j, "latest_version", "");
            c.curLabel = str(j, "current_label", "CURRENT");
            c.newLabel = str(j, "latest_label", "NEW");
            c.footer = str(j, "footer", "");

            JSONArray pa = j.optJSONArray("points");
            if (pa == null) {
                c.points.add("Improved performance of security sections");
                c.points.add("Improved behaviors in existing processes");
                c.points.add("Bug fixes and stability improvements");
            } else {
                for (int i = 0; i < pa.length() && c.points.size() < 6; i++) {
                    String x = pa.optString(i, "").trim();
                    if (x.length() > 0) c.points.add(x);
                }
            }

            JSONArray oa = j.optJSONArray("later_options");
            if (oa != null) {
                for (int i = 0; i < oa.length() && c.opts.size() < 4; i++) {
                    long ms = parseDur(oa.optString(i, ""), 0L);
                    if (ms > 0L) c.opts.add(Long.valueOf(ms));
                }
            }
            if (c.opts.isEmpty()) {
                long one = parseDur(str(j, "later_time", ""), 0L);
                if (one > 0L) {
                    c.opts.add(Long.valueOf(one));
                } else {
                    c.opts.add(Long.valueOf(1800000L));
                    c.opts.add(Long.valueOf(3600000L));
                    c.opts.add(Long.valueOf(86400000L));
                }
            }
            return c;
        }
    }

    static boolean bool(JSONObject j, String k, boolean def) {
        if (!j.has(k) || j.isNull(k)) return def;
        Object o = j.opt(k);
        if (o instanceof Boolean) return ((Boolean) o).booleanValue();
        String s = String.valueOf(o).trim().toLowerCase(Locale.US);
        if (s.equals("true") || s.equals("1") || s.equals("yes") || s.equals("on")) return true;
        if (s.equals("false") || s.equals("0") || s.equals("no") || s.equals("off")) return false;
        return def;
    }

    static String str(JSONObject j, String k, String def) {
        if (!j.has(k) || j.isNull(k)) return def;
        String v = j.optString(k, def);
        if (v == null || v.trim().length() == 0) return def;
        return v.replace("\\n", "\n");
    }

    /** "30s" "1m" "2h" "1D" -> মিলিসেকেন্ড। শুধু সংখ্যা হলে মিনিট। */
    static long parseDur(String s, long def) {
        try {
            if (s == null) return def;
            s = s.trim().toLowerCase(Locale.US);
            if (s.length() == 0) return def;
            int i = 0;
            while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) i++;
            if (i == 0) return def;
            double n = Double.parseDouble(s.substring(0, i));
            String u = s.substring(i).trim();
            long unit = 60000L;
            if (u.length() > 0) {
                char ch = u.charAt(0);
                if (ch == 's') unit = 1000L;
                else if (ch == 'm') unit = 60000L;
                else if (ch == 'h') unit = 3600000L;
                else if (ch == 'd') unit = 86400000L;
            }
            long r = (long) (n * unit);
            return r > 0L ? r : def;
        } catch (Throwable t) {
            return def;
        }
    }

    static String label(long ms) {
        long sec = ms / 1000L;
        if (sec >= 86400L && sec % 86400L == 0L) {
            long d = sec / 86400L;
            return d + (d == 1L ? " Day" : " Days");
        }
        if (sec >= 3600L && sec % 3600L == 0L) {
            long h = sec / 3600L;
            return h + (h == 1L ? " Hour" : " Hours");
        }
        if (sec >= 60L && sec % 60L == 0L) {
            long m = sec / 60L;
            return m + (m == 1L ? " Minute" : " Minutes");
        }
        return sec + " Sec";
    }

    static String fmt(long left) {
        long sec = (left + 999L) / 1000L;
        long d = sec / 86400L;
        long hh = (sec % 86400L) / 3600L;
        long mm = (sec % 3600L) / 60L;
        long ss = sec % 60L;
        String t = String.format(Locale.US, "%02d:%02d:%02d", Long.valueOf(hh), Long.valueOf(mm), Long.valueOf(ss));
        if (d > 0L) return d + "d " + t;
        return t;
    }

    // ============================================================
    //  সময় সংরক্ষণ (Later চাপলে)
    // ============================================================
    static long snoozeLeft(Context ctx) {
        try {
            SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
            long until = sp.getLong("until", 0L);
            long setAt = sp.getLong("set_at", 0L);
            long now = System.currentTimeMillis();
            if (now < setAt) {
                sp.edit().remove("until").remove("set_at").apply();
                return 0L;
            }
            long left = until - now;
            return left > 0L ? left : 0L;
        } catch (Throwable t) {
            return 0L;
        }
    }

    static void setSnooze(Context ctx, long ms) {
        try {
            long now = System.currentTimeMillis();
            ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                    .putLong("until", now + ms).putLong("set_at", now).apply();
        } catch (Throwable t) {
            // ignore
        }
    }

    // ============================================================
    //  সময় শেষে নিজে থেকে আবার দেখানো
    // ============================================================
    private static void cancelPending() {
        try {
            if (sPending != null) H.removeCallbacks(sPending);
            sPending = null;
        } catch (Throwable t) {
            // ignore
        }
    }

    static void schedule(long left) {
        try {
            cancelPending();
            sPending = new Runnable() {
                @Override
                public void run() {
                    try {
                        sPending = null;
                        Activity a = sAct == null ? null : sAct.get();
                        if (a == null || !alive(a) || sCfg == null || !sCfg.enabled) return;
                        long l = snoozeLeft(a);
                        if (l > 0L) {
                            schedule(l);
                            return;
                        }
                        display(a, sCfg);
                    } catch (Throwable t) {
                        // ignore
                    }
                }
            };
            H.postDelayed(sPending, left + 200L);
        } catch (Throwable t) {
            // ignore
        }
    }

    static void dismissCurrent() {
        try {
            if (sDialog != null) {
                Dialog d = sDialog;
                sDialog = null;
                d.dismiss();
            }
        } catch (Throwable t) {
            sDialog = null;
        }
    }

    // ============================================================
    //  ডায়ালগ দেখানো
    // ============================================================
    private static void display(Activity act, Cfg cfg) {
        try {
            if (!alive(act)) return;
            cancelPending();
            dismissCurrent();
            DM = act.getResources().getDisplayMetrics();
            final UI ui = new UI(act, cfg);
            final Dialog d = new Dialog(act);
            ui.dlg = d;
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            d.setContentView(ui.root, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            d.setCancelable(false);
            d.setCanceledOnTouchOutside(false);
            d.setOnKeyListener(new DialogInterface.OnKeyListener() {
                @Override
                public boolean onKey(DialogInterface di, int keyCode, KeyEvent e) {
                    return keyCode == KeyEvent.KEYCODE_BACK;
                }
            });
            Window win = d.getWindow();
            if (win != null) {
                win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                win.setDimAmount(0.62f);
                int w = (int) Math.min(DM.widthPixels - dp(8), dp(330) + 2f * dp(GLOW));
                win.setLayout(w, ViewGroup.LayoutParams.WRAP_CONTENT);
                win.setGravity(Gravity.CENTER);
            }
            d.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface di) {
                    ui.stop();
                    if (sDialog == d) sDialog = null;
                    if (sUI == ui) sUI = null;
                }
            });
            sDialog = d;
            sUI = ui;
            sOwner = new WeakReference<Activity>(act);
            d.show();
            ui.start();
        } catch (Throwable t) {
            // ডায়ালগ ব্যর্থ হলেও অ্যাপ ক্র্যাশ করবে না
        }
    }

    // ============================================================
    //  থিমের রঙ
    // ============================================================
    static final class Pal {
        boolean dark;
        int cardBg, title, text, sub, accent;
        int banTop, banBot, cloudBack, cloudFront, star, puff;
        int scrim, glassTop, glassBot, glassBorder, chipFill, chipStroke;

        void set(boolean d) {
            dark = d;
            if (d) {
                cardBg = 0xFF1C1A2B;
                title = 0xFFFFFFFF;
                text = 0xFFD8D4EC;
                sub = 0xFF9F9ABF;
                accent = 0xFFA78BFA;
                banTop = 0xFF080915;
                banBot = 0xFF1B1935;
                cloudBack = 0xFF2A2646;
                cloudFront = 0xFF1C1A2B;
                star = 0xFFFFFFFF;
                puff = 0xFFC9B8FF;
                scrim = 0x55000000;
                glassTop = 0xD02B2752;
                glassBot = 0xD0141128;
                glassBorder = 0x66C4B5FD;
                chipFill = 0x26A78BFA;
                chipStroke = 0x66A78BFA;
            } else {
                cardBg = 0xFFFFFFFF;
                title = 0xFF17132B;
                text = 0xFF3B3656;
                sub = 0xFF6D6893;
                accent = 0xFF7C4DDB;
                banTop = 0xFFCDBBFF;
                banBot = 0xFFE6DCFF;
                cloudBack = 0xFFEFE8FF;
                cloudFront = 0xFFFFFFFF;
                star = 0xFFFFFFFF;
                puff = 0xFFFFFFFF;
                scrim = 0x44FFFFFF;
                glassTop = 0xE8FFFFFF;
                glassBot = 0xD6EAE1FF;
                glassBorder = 0x887C4DDB;
                chipFill = 0x1A7C4DDB;
                chipStroke = 0x667C4DDB;
            }
        }
    }

    // ============================================================
    //  বাইরের ঘূর্ণি গ্লো + বর্ডার
    // ============================================================
    static final class GlowFrame extends FrameLayout {
        final float g;
        final float r;
        final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rf = new RectF();
        final Matrix m = new Matrix();
        final long t0 = SystemClock.uptimeMillis();
        SweepGradient sweep;

        GlowFrame(Context c, float g, float r) {
            super(c);
            this.g = g;
            this.r = r;
            setWillNotDraw(false);
            int pad = (int) g;
            setPadding(pad, pad, pad, pad);
            setClipChildren(false);
            setClipToPadding(false);
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            sweep = new SweepGradient(w / 2f, h / 2f,
                    new int[]{0xFFE4DAFF, 0x00B388FF, 0xFF8E5CFF, 0x0040C4FF, 0xFFE4DAFF},
                    new float[]{0f, 0.25f, 0.5f, 0.75f, 1f});
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            if (sweep == null) return;
            float w = getWidth();
            float h = getHeight();
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            m.setRotate((t * 60f) % 360f, w / 2f, h / 2f);
            sweep.setLocalMatrix(m);
            float br = 0.5f + 0.5f * sin(t * 2.4f);
            rf.set(g, g, w - g, h - g);
            pt.setShader(sweep);
            pt.setStyle(Paint.Style.STROKE);
            for (int i = 5; i >= 0; i--) {
                pt.setStrokeWidth(dp(1.6f) + i * dp(2.6f));
                pt.setAlpha(al((52 - i * 8) * (0.55f + 0.45f * br)));
                c.drawRoundRect(rf, r, r, pt);
            }
        }

        @Override
        protected void dispatchDraw(Canvas c) {
            super.dispatchDraw(c);
            if (sweep == null) return;
            pt.setShader(sweep);
            pt.setStyle(Paint.Style.STROKE);
            pt.setStrokeWidth(dp(1.8f));
            pt.setAlpha(255);
            c.drawRoundRect(rf, r, r, pt);
            postInvalidateOnAnimation();
        }
    }

    // ============================================================
    //  কার্ড (গোল কোণা + ভেতরে ভাসমান আলোর বৃত্ত)
    // ============================================================
    static final class Card extends FrameLayout {
        final Pal p;
        final float r;
        final Path clip = new Path();
        final Paint orbP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RadialGradient[] orbG = new RadialGradient[3];
        final float[] orbR = new float[3];
        final long t0 = SystemClock.uptimeMillis();

        Card(Context c, Pal p, float r) {
            super(c);
            this.p = p;
            this.r = r;
            setWillNotDraw(false);
            orbR[0] = dp(110);
            orbR[1] = dp(90);
            orbR[2] = dp(120);
            orbG[0] = new RadialGradient(0, 0, orbR[0], 0xFFB388FF, 0x00B388FF, Shader.TileMode.CLAMP);
            orbG[1] = new RadialGradient(0, 0, orbR[1], 0xFF40C4FF, 0x0040C4FF, Shader.TileMode.CLAMP);
            orbG[2] = new RadialGradient(0, 0, orbR[2], 0xFF7C4DFF, 0x007C4DFF, Shader.TileMode.CLAMP);
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            clip.reset();
            clip.addRoundRect(0, 0, w, h, r, r, Path.Direction.CW);
        }

        void orb(Canvas c, int i, float x, float y) {
            c.save();
            c.translate(x, y);
            orbP.setShader(orbG[i]);
            orbP.setAlpha(p.dark ? 80 : 56);
            c.drawCircle(0, 0, orbR[i], orbP);
            c.restore();
        }

        @Override
        protected void dispatchDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            int sc = c.save();
            c.clipPath(clip);
            c.drawColor(p.cardBg);
            orb(c, 0, w * (0.25f + 0.2f * sin(t * 0.45f)), h * (0.62f + 0.12f * cos(t * 0.4f)));
            orb(c, 1, w * (0.8f + 0.1f * cos(t * 0.35f)), h * (0.5f + 0.15f * sin(t * 0.5f)));
            orb(c, 2, w * (0.5f + 0.3f * sin(t * 0.3f + 1f)), h * (0.88f + 0.06f * cos(t * 0.6f)));
            super.dispatchDraw(c);
            c.restoreToCount(sc);
            postInvalidateOnAnimation();
        }
    }

    // ============================================================
    //  ব্যানার: আগুনের ঈগল + লোগো + তারা + ফায়ার + ঢেউ-মেঘ
    // ============================================================
    static final class Banner extends View {
        final Pal p;
        final Bitmap logo;
        final long t0 = SystemClock.uptimeMillis();
        final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint lp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path = new Path();
        final Path starPath = new Path();
        final RectF rf = new RectF();
        final float[] sx = new float[18];
        final float[] sy = new float[18];
        final float[] sph = new float[18];
        final float[] ssz = new float[18];
        final float[] sspd = new float[18];
        LinearGradient bgG;
        int gTop, gBot, gH;
        final Path featherP = new Path();
        final Path bodyP = new Path();
        final Path scaleP = new Path();
        final Path beakUp = new Path();
        final Path beakLow = new Path();
        final LinearGradient shA;
        final LinearGradient shB;
        final LinearGradient shC;
        final LinearGradient shT;
        final LinearGradient bodyG2;
        final LinearGradient beakG;
        final RadialGradient chestG;
        final RadialGradient neckG;
        final RadialGradient headG;
        final RadialGradient fireY;
        final RadialGradient fireO;
        final RadialGradient fireR;
        final RadialGradient glow;
        BitmapShader logoShader;

        Banner(Context c, Pal p, Bitmap logo) {
            super(c);
            this.p = p;
            this.logo = logo;
            Random r = new Random(11);
            for (int i = 0; i < 18; i++) {
                sx[i] = r.nextFloat();
                sy[i] = r.nextFloat() * 0.62f;
                sph[i] = r.nextFloat() * 6.28f;
                ssz[i] = 0.6f + r.nextFloat() * 0.9f;
                sspd[i] = 1.2f + r.nextFloat() * 2f;
            }
            if (logo != null) {
                logoShader = new BitmapShader(logo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                lp.setFilterBitmap(true);
            }
            // ঈগলের পালকের আকার (লম্বা বরাবর x = 0..1)
            featherP.moveTo(0f, -0.10f);
            featherP.quadTo(0.55f, -0.17f, 1f, -0.03f);
            featherP.quadTo(0.55f, 0.11f, 0f, 0.10f);
            featherP.close();
            shA = new LinearGradient(0, 0, 1, 0,
                    new int[]{0xFF5E2000, 0xFFC8400F, 0xFFFF9800, 0xFFFFD54F, 0xFFFFF3C4},
                    new float[]{0f, 0.30f, 0.62f, 0.88f, 1f}, Shader.TileMode.CLAMP);
            shB = new LinearGradient(0, 0, 1, 0,
                    new int[]{0xFF7A2A00, 0xFFE64A19, 0xFFFFB300, 0xFFFFE082},
                    new float[]{0f, 0.35f, 0.75f, 1f}, Shader.TileMode.CLAMP);
            shC = new LinearGradient(0, 0, 1, 0,
                    new int[]{0xFF9A3C00, 0xFFFF8F00, 0xFFFFCA28, 0xFFFFF59D},
                    new float[]{0f, 0.35f, 0.75f, 1f}, Shader.TileMode.CLAMP);
            shT = new LinearGradient(0, 0, 1, 0,
                    new int[]{0xFF6A2400, 0xFFD1470F, 0xFFFF8A00, 0xFFFFD54F},
                    new float[]{0f, 0.4f, 0.78f, 1f}, Shader.TileMode.CLAMP);
            // শরীর
            bodyP.moveTo(0f, -26f);
            bodyP.cubicTo(18f, -24f, 17f, 22f, 0f, 38f);
            bodyP.cubicTo(-17f, 22f, -18f, -24f, 0f, -26f);
            bodyP.close();
            bodyG2 = new LinearGradient(0, -26, 0, 38,
                    new int[]{0xFFFFD54F, 0xFFFF9800, 0xFFB23C00},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
            for (int rr = 0; rr < 8; rr++) {
                float yy = -18f + rr * 6.6f;
                for (int cc = -2; cc <= 2; cc++) {
                    float xx = cc * 5.6f + (rr % 2) * 2.8f;
                    float ex1 = xx / 16f;
                    float ey1 = (yy - 6f) / 30f;
                    if (ex1 * ex1 + ey1 * ey1 < 0.62f) {
                        scaleP.moveTo(xx - 2.6f, yy);
                        scaleP.quadTo(xx, yy + 4.6f, xx + 2.6f, yy);
                    }
                }
            }
            chestG = new RadialGradient(0, -8, 16, 0x88FFF3C4, 0x00FFF3C4, Shader.TileMode.CLAMP);
            neckG = new RadialGradient(4, -24, 13, 0xFFFFE9A0, 0xFFFFB300, Shader.TileMode.CLAMP);
            headG = new RadialGradient(8, -35, 11,
                    new int[]{0xFFFFF8DC, 0xFFFFE082, 0xFFFFA000},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
            // ঠোঁট (বাঁকানো)
            beakUp.moveTo(15f, -40f);
            beakUp.cubicTo(25f, -43.5f, 35f, -38f, 33.5f, -25.5f);
            beakUp.cubicTo(30f, -30.5f, 23f, -31.5f, 15.5f, -31.5f);
            beakUp.close();
            beakLow.moveTo(16f, -30.5f);
            beakLow.cubicTo(22f, -29f, 27f, -27f, 29f, -25.5f);
            beakLow.lineTo(27f, -24f);
            beakLow.cubicTo(22f, -25.5f, 18f, -27f, 15f, -28.5f);
            beakLow.close();
            beakG = new LinearGradient(15, -40, 33, -26, 0xFFFFD54F, 0xFFFF9800, Shader.TileMode.CLAMP);
            float[] fp = new float[]{0f, 0.45f, 1f};
            fireY = new RadialGradient(0, 0, 1f, new int[]{0xFFFFF3B0, 0xFFFFC107, 0x00FF9800}, fp, Shader.TileMode.CLAMP);
            fireO = new RadialGradient(0, 0, 1f, new int[]{0xFFFFB300, 0xFFFF6D00, 0x00E65100}, fp, Shader.TileMode.CLAMP);
            fireR = new RadialGradient(0, 0, 1f, new int[]{0xFFFF6D00, 0xFFD50000, 0x00B71C1C}, fp, Shader.TileMode.CLAMP);
            glow = new RadialGradient(0, 0, 1f, 0x99FF8A00, 0x00FF3D00, Shader.TileMode.CLAMP);
        }

        void sparkle(Canvas c, float x, float y, float r) {
            starPath.reset();
            starPath.moveTo(x, y - r);
            starPath.quadTo(x, y, x + r, y);
            starPath.quadTo(x, y, x, y + r);
            starPath.quadTo(x, y, x - r, y);
            starPath.quadTo(x, y, x, y - r);
            starPath.close();
            c.drawPath(starPath, pt);
        }

        void fill(int color, float alpha) {
            pt.setShader(null);
            pt.setStyle(Paint.Style.FILL);
            pt.setColor(color);
            pt.setAlpha(al(255f * alpha));
        }

        void cloud(Canvas c, float w, float h, float t, float base, float amp, float period, float speed, int color) {
            path.reset();
            path.moveTo(0, h);
            float step = Math.max(2f, 3f * DM.density);
            for (float x = 0; x <= w + step; x += step) {
                float y = h - base - amp * Math.abs(sin(x / period * 3.14159f + t * speed));
                path.lineTo(x, y);
            }
            path.lineTo(w + step, h);
            path.close();
            pt.setShader(null);
            pt.setStyle(Paint.Style.FILL);
            pt.setColor(color);
            pt.setAlpha(255);
            c.drawPath(path, pt);
        }

        static float rnd(float a, float b, float k1, float k2, float k3) {
            double v = Math.sin(a * k1 + b * k2) * k3;
            return (float) (v - Math.floor(v));
        }

        /** একটা পালক আঁকে। ang = ডিগ্রি (ডানদিক থেকে উপরে ঘুরে)। */
        void feather(Canvas c, float bx, float by, float ang, float len, float wid, Shader sh, float a) {
            c.save();
            c.translate(bx, by);
            c.rotate(-ang);
            c.scale(len, len * wid);
            pt.setStyle(Paint.Style.FILL);
            pt.setShader(sh);
            pt.setAlpha(al(255f * a));
            c.drawPath(featherP, pt);
            pt.setShader(null);
            pt.setStyle(Paint.Style.STROKE);
            pt.setColor(0x66B03A00);
            pt.setAlpha(al(100f * a));
            pt.setStrokeWidth(0.8f / (len * wid));
            c.drawPath(featherP, pt);
            pt.setStyle(Paint.Style.FILL);
            c.restore();
        }

        /** ডান ডানা (বাম ডানা আয়না-উল্টে একই ফাংশনে)। ডানা ওঠানামা করে, ডগা পরে নড়ে। */
        void wing(Canvas c, float t, float a) {
            float sx = 8f;
            float sy = -14f;
            float phi = t * 6f;
            for (int i = 9; i >= 0; i--) {
                float ai = -40f + i * (92f / 9f);
                float len = 98f * (1f - 0.40f * (float) Math.pow(Math.abs(i - 6.5f) / 6.5f, 1.4));
                float d = 28f * sin(phi - 0.6f * len / 98f);
                feather(c, sx, sy, ai + d, len, 1f, shA, a);
            }
            for (int i = 8; i >= 0; i--) {
                float ai = -30f + i * (86f / 8f);
                float len = 64f * (1f - 0.35f * (float) Math.pow(Math.abs(i - 5f) / 5f, 1.4));
                float d = 28f * sin(phi - 0.6f * len / 98f);
                feather(c, sx, sy, ai + d, len, 1f, shB, a);
            }
            for (int i = 7; i >= 0; i--) {
                float ai = -44f + i * (108f / 7f);
                float len = 34f;
                float d = 28f * sin(phi - 0.6f * len / 98f);
                feather(c, sx, sy + 1f, ai + d, len, 1.05f, shC, a);
            }
        }

        void tail(Canvas c, float t, float a) {
            for (int i = 0; i < 7; i++) {
                float ai = -90f + (i - 3) * 13f + 7f * sin(t * 2.2f - i * 0.4f);
                float len = 58f - Math.abs(i - 3) * 5f;
                feather(c, 0f, 26f, ai, len, 1.05f, shT, a);
            }
        }

        void bodyDraw(Canvas c, float a) {
            pt.setStyle(Paint.Style.FILL);
            pt.setShader(bodyG2);
            pt.setAlpha(al(255f * a));
            c.drawPath(bodyP, pt);
            pt.setShader(null);
            pt.setStyle(Paint.Style.STROKE);
            pt.setColor(0xFF8E3000);
            pt.setAlpha(al(140f * a));
            pt.setStrokeWidth(0.9f);
            c.drawPath(scaleP, pt);
            pt.setStyle(Paint.Style.FILL);
            pt.setShader(chestG);
            pt.setAlpha(al(255f * a));
            c.drawCircle(0f, -8f, 16f, pt);
        }

        void legs(Canvas c, float a) {
            pt.setShader(null);
            pt.setStyle(Paint.Style.STROKE);
            pt.setStrokeCap(Paint.Cap.ROUND);
            pt.setColor(0xFFE59A00);
            pt.setAlpha(al(255f * a));
            pt.setStrokeWidth(4.2f);
            c.drawLine(-6f, 33f, -6.6f, 47f, pt);
            c.drawLine(6f, 33f, 6.6f, 47f, pt);
            pt.setColor(0xFFFFE9A0);
            pt.setAlpha(al(255f * a));
            pt.setStrokeWidth(1.8f);
            for (int s2 = -1; s2 <= 1; s2 += 2) {
                float fx = s2 * 6.6f;
                for (int k = -1; k <= 1; k++) {
                    path.reset();
                    path.moveTo(fx, 47f);
                    path.quadTo(fx + k * 5f, 52f, fx + k * 6.5f, 58f);
                    c.drawPath(path, pt);
                }
            }
            pt.setStrokeCap(Paint.Cap.BUTT);
            pt.setStyle(Paint.Style.FILL);
        }

        void head(Canvas c, float t, float a) {
            c.save();
            c.translate(0f, sin(t * 3f) * 1.2f);
            pt.setStyle(Paint.Style.FILL);
            pt.setShader(neckG);
            pt.setAlpha(al(255f * a));
            c.drawCircle(4f, -24f, 11f, pt);
            feather(c, 3f, -40f, 140f, 14f, 0.9f, shC, a);
            feather(c, 3f, -40f, 158f, 11f, 0.9f, shC, a);
            feather(c, 3f, -40f, 120f, 12f, 0.9f, shC, a);
            pt.setStyle(Paint.Style.FILL);
            pt.setShader(headG);
            pt.setAlpha(al(255f * a));
            c.drawCircle(8f, -35f, 9.6f, pt);
            pt.setShader(beakG);
            pt.setAlpha(al(255f * a));
            c.drawPath(beakUp, pt);
            fill(0xFFE65100, a);
            c.drawPath(beakLow, pt);
            fill(0xFFFFF3B0, a);
            c.drawCircle(11.2f, -37.4f, 3.3f, pt);
            fill(0xFF2A1000, a);
            c.drawCircle(11.8f, -37.4f, 2.1f, pt);
            fill(0xFFFFFFFF, a);
            c.drawCircle(11.1f, -38.1f, 0.7f, pt);
            pt.setShader(null);
            pt.setStyle(Paint.Style.STROKE);
            pt.setStrokeCap(Paint.Cap.ROUND);
            pt.setColor(0xFF8D2E00);
            pt.setAlpha(al(255f * a));
            pt.setStrokeWidth(2f);
            c.drawLine(6.5f, -42.5f, 15.5f, -39.8f, pt);
            pt.setStrokeCap(Paint.Cap.BUTT);
            pt.setStyle(Paint.Style.FILL);
            c.restore();
        }

        /** পুরো ঈগল (শরীরের কেন্দ্র = 0,0)। */
        void eagleDraw(Canvas c, float t, float a) {
            c.save();
            c.translate(0f, sin(t * 6f) * 2.5f);
            wing(c, t, a);
            c.save();
            c.scale(-1f, 1f);
            wing(c, t, a);
            c.restore();
            tail(c, t, a);
            bodyDraw(c, a);
            legs(c, a);
            head(c, t, a);
            c.restore();
        }

        /** শরীর থেকে চারদিকে আগুন ছিটকে যায়। pass 0 = পেছনে (আভা + শিখা), pass 1 = সামনে (শিখা + স্ফুলিঙ্গ)। */
        void fire(Canvas c, float ex, float ey, float u, float t, float ra, int pass) {
            if (ra < 0.01f) return;
            pt.setStyle(Paint.Style.FILL);
            if (pass == 0) {
                c.save();
                c.translate(ex, ey);
                c.scale(95f * u, 80f * u);
                pt.setShader(glow);
                pt.setAlpha(al(255f * ra * (0.7f + 0.3f * sin(t * 7f))));
                c.drawCircle(0f, 0f, 1f, pt);
                c.restore();
            }
            for (int i = pass; i < 46; i += 2) {
                float cyc = t * 0.95f + i * 0.6180339f;
                float lap = (float) Math.floor(cyc);
                float ph = cyc - lap;
                float r1 = rnd(lap, i, 12.9898f, 78.233f, 43758.5453f);
                float r2 = rnd(lap, i, 39.346f, 11.135f, 24634.6345f);
                float r3 = rnd(lap, i, 73.156f, 52.235f, 96314.4133f);
                float ox = ex + (r1 - 0.5f) * 26f * u;
                float oy = ey + (r2 - 0.5f) * 48f * u;
                float ang = r3 * 6.28318f;
                float e = 1f - (1f - ph) * (1f - ph);
                float dist = (34f + 72f * r2) * u * e;
                float px = ox + cos(ang) * dist;
                float py = oy + sin(ang) * dist - ph * 10f * u;
                float rr = (5f + 5f * r1) * u * (1f - ph * 0.55f);
                float fa = (float) Math.pow(Math.max(0f, sin(ph * 3.14159f)), 0.7) * 0.72f * ra;
                pt.setShader(ph < 0.33f ? fireY : (ph < 0.66f ? fireO : fireR));
                pt.setAlpha(al(255f * fa));
                c.save();
                c.translate(px, py);
                c.rotate((float) Math.toDegrees(ang));
                c.scale(rr * (2.1f - 1.0f * ph), rr * 0.75f * (1f - 0.4f * ph));
                c.drawCircle(0f, 0f, 1f, pt);
                c.restore();
            }
            if (pass == 1) {
                for (int i = 0; i < 30; i++) {
                    float cyc = t * 1.3f + i * 0.37f;
                    float lap = (float) Math.floor(cyc);
                    float ph = cyc - lap;
                    float r1 = rnd(lap, i, 17.13f, 91.7f, 43758.5453f);
                    float r3 = rnd(lap, i, 31.7f, 27.3f, 12345.678f);
                    float ang = r3 * 6.28318f;
                    float dist = (40f + 95f * r1) * u * (1f - (float) Math.pow(1f - ph, 2.2));
                    float x = ex + cos(ang) * dist;
                    float y = ey + sin(ang) * dist + ph * ph * 14f * u;
                    fill(0xFFFFD54F, (1f - ph) * ra);
                    c.drawCircle(x, y, (0.8f + (i % 3) * 0.45f) * u, pt);
                }
            }
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float s = h / 170f;
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            float br = 0.5f + 0.5f * sin(t * 2.4f);

            // ব্যাকগ্রাউন্ড
            if (bgG == null || gTop != p.banTop || gBot != p.banBot || gH != (int) h) {
                gTop = p.banTop;
                gBot = p.banBot;
                gH = (int) h;
                bgG = new LinearGradient(0, 0, 0, h, gTop, gBot, Shader.TileMode.CLAMP);
            }
            bg.setShader(bgG);
            c.drawRect(0, 0, w, h, bg);

            // তারা (মিটমিট)
            for (int i = 0; i < sx.length; i++) {
                float tw = 0.5f + 0.5f * sin(t * sspd[i] + sph[i]);
                float x = sx[i] * w;
                float y = sy[i] * h + 6f * s;
                fill(p.star, (40f + 215f * tw) / 255f);
                if (i % 4 == 0) {
                    sparkle(c, x, y, (3.5f + 3f * ssz[i]) * s * (0.6f + 0.6f * tw));
                } else {
                    c.drawCircle(x, y, (0.8f + 0.7f * ssz[i]) * s, pt);
                }
            }

            // ঈগল: উড়ে আসবে, চারদিকে ঘুরবে, উড়ে চলে যাবে
            final float period = 9f;
            final float enter = 0.12f;
            final float exitS = 0.86f;
            float q = (t % period) / period;
            float ya = 0f;
            float ra = 1f;
            float en = 1f;
            if (q < enter) {
                float e = q / enter;
                float eo = 1f - (1f - e) * (1f - e) * (1f - e);
                ya = (1f - eo) * 90f * s;
                ra = Math.min(1f, e * 3f);
                en = eo;
            } else if (q > exitS) {
                float k = (q - exitS) / (1f - exitS);
                ya = -k * k * 150f * s;
                ra = Math.max(0f, 1f - k * 1.15f);
                en = 1f - k;
            }
            float th = t * 1.25f;
            float ex = w / 2f + w * 0.11f * en * sin(th);
            float ey = h * 0.42f + ya - 8f * s * en * cos(th);
            float u = s * (1f - 0.10f * en * cos(th));
            float turn = Math.max(-1f, Math.min(1f, cos(th) * 5f));

            fire(c, ex, ey, u, t, ra, 0);
            if (ra > 0.01f) {
                c.save();
                c.translate(ex, ey);
                c.rotate(sin(th) * 6f);
                c.scale(turn * 0.6f * u, 0.6f * u);
                eagleDraw(c, t, ra);
                c.restore();
            }
            fire(c, ex, ey, u, t, ra, 1);

            // ঢেউ-মেঘ (দুই স্তর, উল্টো দিকে সরে)
            cloud(c, w, h, t, 34f * s, 7f * s, 62f * s, 0.8f, p.cloudBack);
            cloud(c, w, h, t, 18f * s, 6f * s, 48f * s, -1.1f, p.cloudFront);

            // অ্যাপের লোগো
            if (logo != null && logoShader != null) {
                float ls;
                if (q < 0.10f) {
                    ls = 0f;
                } else if (q < 0.20f) {
                    ls = easeOutBack((q - 0.10f) / 0.10f);
                } else if (q < exitS) {
                    ls = 1f;
                } else {
                    ls = Math.max(0f, 1f - (q - exitS) / (1f - exitS) * 1.25f);
                }
                if (ls > 0.02f) {
                    float size = logo.getWidth();
                    float f = 40f * s / size;
                    float lx = w / 2f + 78f * s;
                    float ly = h * 0.36f + sin(t * 1.7f + 1f) * 4f * s;
                    c.save();
                    c.translate(lx, ly);
                    c.rotate(sin(t * 1.3f) * 5f);
                    c.scale(ls * f, ls * f);
                    c.translate(-size / 2f, -size / 2f);
                    float rad = size * 0.24f;
                    rf.set(0, 0, size, size);
                    pt.setShader(null);
                    pt.setStyle(Paint.Style.STROKE);
                    pt.setColor(0xFFB388FF);
                    for (int i = 3; i >= 1; i--) {
                        pt.setStrokeWidth(i * size * 0.07f);
                        pt.setAlpha(al(70f / i * (0.6f + 0.4f * br)));
                        c.drawRoundRect(rf, rad, rad, pt);
                    }
                    lp.setShader(logoShader);
                    lp.setStyle(Paint.Style.FILL);
                    c.drawRoundRect(rf, rad, rad, lp);
                    pt.setShader(null);
                    pt.setStyle(Paint.Style.STROKE);
                    pt.setStrokeWidth(size * 0.03f);
                    pt.setColor(0xFFFFFFFF);
                    pt.setAlpha(190);
                    c.drawRoundRect(rf, rad, rad, pt);
                    c.restore();
                    pt.setStyle(Paint.Style.FILL);
                }
            }
            postInvalidateOnAnimation();
        }
    }

    // ============================================================
    //  বাটন (নিয়ন গ্লো + চকচকে ফিতা)
    // ============================================================
    static final class Btn extends View {
        final Pal p;
        final boolean filled;
        final String text;
        final long t0 = SystemClock.uptimeMillis();
        final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rf = new RectF();
        final Path clip = new Path();
        final Matrix m = new Matrix();
        LinearGradient fillG;
        LinearGradient shineG;

        Btn(Context c, Pal p, boolean filled, String text) {
            super(c);
            this.p = p;
            this.filled = filled;
            this.text = text;
            setClickable(true);
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            float pad = dp(5);
            rf.set(pad, pad, w - pad, h - pad);
            fillG = new LinearGradient(rf.left, 0, rf.right, 0, 0xFFC8AEFF, 0xFF7B4DDB, Shader.TileMode.CLAMP);
            shineG = new LinearGradient(0, 0, dp(70), 0,
                    new int[]{0x00FFFFFF, 0x77FFFFFF, 0x00FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
            clip.reset();
            clip.addRoundRect(rf, dp(12), dp(12), Path.Direction.CW);
        }

        @Override
        protected void onDraw(Canvas c) {
            if (fillG == null) return;
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            float br = 0.5f + 0.5f * sin(t * 2.6f + (filled ? 0f : 1.5f));
            float rr = dp(12);

            // বাইরের গ্লো
            pt.setShader(null);
            pt.setStyle(Paint.Style.STROKE);
            pt.setColor(0xFFB388FF);
            for (int i = 3; i >= 1; i--) {
                pt.setStrokeWidth(i * dp(1.5f));
                pt.setAlpha(al((filled ? 98f : 64f) * (0.5f + 0.5f * br) / i));
                c.drawRoundRect(rf, rr, rr, pt);
            }

            if (filled) {
                pt.setStyle(Paint.Style.FILL);
                pt.setShader(fillG);
                pt.setAlpha(255);
                c.drawRoundRect(rf, rr, rr, pt);
                float cyc = (t % 2.8f) / 1.6f;
                if (cyc < 1f) {
                    float e = cyc * cyc * (3f - 2f * cyc);
                    float x = rf.left - dp(70) + (rf.width() + dp(140)) * e;
                    m.setSkew(-0.4f, 0f, 0f, rf.centerY());
                    m.postTranslate(x, 0f);
                    shineG.setLocalMatrix(m);
                    c.save();
                    c.clipPath(clip);
                    pt.setShader(shineG);
                    pt.setAlpha(255);
                    c.drawRect(rf, pt);
                    c.restore();
                }
            } else {
                pt.setStyle(Paint.Style.FILL);
                pt.setShader(null);
                pt.setColor(p.accent);
                pt.setAlpha(p.dark ? 20 : 12);
                c.drawRoundRect(rf, rr, rr, pt);
                pt.setStyle(Paint.Style.STROKE);
                pt.setStrokeWidth(dp(1.4f));
                pt.setColor(p.accent);
                pt.setAlpha(235);
                c.drawRoundRect(rf, rr, rr, pt);
            }

            // লেখা
            pt.setShader(null);
            pt.setStyle(Paint.Style.FILL);
            pt.setTypeface(Typeface.DEFAULT_BOLD);
            pt.setTextAlign(Paint.Align.CENTER);
            float ts = sp(15);
            pt.setTextSize(ts);
            while (pt.measureText(text) > rf.width() - dp(20) && ts > sp(9)) {
                ts -= sp(0.5f);
                pt.setTextSize(ts);
            }
            pt.setColor(filled ? 0xFFFFFFFF : p.accent);
            pt.setAlpha(255);
            float ty = rf.centerY() - (pt.descent() + pt.ascent()) / 2f;
            c.drawText(text, rf.centerX(), ty, pt);
            postInvalidateOnAnimation();
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    animate().cancel();
                    animate().scaleX(0.94f).scaleY(0.94f).setDuration(110).start();
                    return true;
                case MotionEvent.ACTION_UP:
                    animate().scaleX(1f).scaleY(1f).setDuration(260)
                            .setInterpolator(new OvershootInterpolator(3f)).start();
                    if (e.getX() >= 0 && e.getX() <= getWidth() && e.getY() >= 0 && e.getY() <= getHeight()) {
                        performClick();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    animate().scaleX(1f).scaleY(1f).setDuration(200).start();
                    return true;
                default:
                    return true;
            }
        }

        @Override
        public boolean performClick() {
            return super.performClick();
        }
    }

    // ============================================================
    //  বুলেট পয়েন্টের জ্বলে-নেভা বিন্দু
    // ============================================================
    static final class Dot extends View {
        final Pal p;
        final float ph;
        final long t0 = SystemClock.uptimeMillis();
        final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);

        Dot(Context c, Pal p, float ph) {
            super(c);
            this.p = p;
            this.ph = ph;
        }

        @Override
        protected void onDraw(Canvas c) {
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            float pulse = 0.5f + 0.5f * sin(t * 2.2f + ph);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            pt.setStyle(Paint.Style.FILL);
            pt.setColor(0xFFB388FF);
            pt.setAlpha(al(90f * pulse));
            c.drawCircle(cx, cy, dp(2.6f) + dp(2.6f) * (0.4f + 0.6f * pulse), pt);
            pt.setColor(p.accent);
            pt.setAlpha(255);
            c.drawCircle(cx, cy, dp(2.4f), pt);
            postInvalidateOnAnimation();
        }
    }

    // ============================================================
    //  ঘড়ি (টাইমার স্ক্রিনের আইকন)
    // ============================================================
    static final class ClockView extends View {
        final Pal p;
        final long t0 = SystemClock.uptimeMillis();
        final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rf = new RectF();

        ClockView(Context c, Pal p) {
            super(c);
            this.p = p;
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            float r = Math.min(w, h) / 2f - dp(6);
            float cx = w / 2f;
            float cy = h / 2f;
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            float br = 0.5f + 0.5f * sin(t * 2.4f);

            pt.setShader(null);
            pt.setStyle(Paint.Style.STROKE);
            pt.setColor(0xFFB388FF);
            for (int i = 3; i >= 1; i--) {
                pt.setStrokeWidth(dp(2f) + i * dp(2.4f));
                pt.setAlpha(al(14f + 10f * br + (4 - i) * 6f));
                c.drawCircle(cx, cy, r, pt);
            }
            pt.setStrokeWidth(dp(2.2f));
            pt.setColor(p.accent);
            pt.setAlpha(120);
            c.drawCircle(cx, cy, r, pt);

            rf.set(cx - r, cy - r, cx + r, cy + r);
            pt.setStrokeCap(Paint.Cap.ROUND);
            pt.setStrokeWidth(dp(3.2f));
            pt.setColor(0xFFB388FF);
            pt.setAlpha(255);
            c.drawArc(rf, (t * 140f) % 360f, 95f, false, pt);
            pt.setStrokeCap(Paint.Cap.BUTT);

            pt.setStrokeWidth(dp(1.4f));
            pt.setColor(p.sub);
            pt.setAlpha(200);
            for (int i = 0; i < 12; i++) {
                c.save();
                c.rotate(i * 30f, cx, cy);
                c.drawLine(cx, cy - r + dp(5), cx, cy - r + dp(i % 3 == 0 ? 10 : 8), pt);
                c.restore();
            }

            pt.setStrokeCap(Paint.Cap.ROUND);
            pt.setStrokeWidth(dp(2.4f));
            pt.setColor(p.title);
            pt.setAlpha(255);
            c.save();
            c.rotate(t * 90f, cx, cy);
            c.drawLine(cx, cy, cx, cy - r * 0.62f, pt);
            c.restore();
            c.save();
            c.rotate(t * 7.5f, cx, cy);
            c.drawLine(cx, cy, cx, cy - r * 0.42f, pt);
            c.restore();
            pt.setStrokeCap(Paint.Cap.BUTT);
            pt.setStyle(Paint.Style.FILL);
            pt.setColor(p.accent);
            c.drawCircle(cx, cy, dp(3.2f), pt);
            postInvalidateOnAnimation();
        }
    }

    // ============================================================
    //  বাকি সময়ের বার
    // ============================================================
    static final class Bar extends View {
        final Pal p;
        final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rf = new RectF();
        final long t0 = SystemClock.uptimeMillis();
        float frac = 1f;
        LinearGradient g;
        int gw;

        Bar(Context c, Pal p) {
            super(c);
            this.p = p;
        }

        void set(float f) {
            frac = f < 0f ? 0f : (f > 1f ? 1f : f);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            if (g == null || gw != (int) w) {
                gw = (int) w;
                g = new LinearGradient(0, 0, w, 0, 0xFFC8AEFF, 0xFF7B4DDB, Shader.TileMode.CLAMP);
            }
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            float rr = h / 2f;
            pt.setShader(null);
            pt.setStyle(Paint.Style.FILL);
            pt.setColor(p.chipFill);
            rf.set(0, 0, w, h);
            c.drawRoundRect(rf, rr, rr, pt);
            float fw = Math.max(h, w * frac);
            pt.setShader(g);
            pt.setAlpha(255);
            rf.set(0, 0, fw, h);
            c.drawRoundRect(rf, rr, rr, pt);
            pt.setShader(null);
            pt.setColor(0xFFFFFFFF);
            pt.setAlpha(al(70f + 60f * (0.5f + 0.5f * sin(t * 4f))));
            c.drawCircle(fw - rr, h / 2f, h * 1.1f, pt);
            pt.setAlpha(230);
            c.drawCircle(fw - rr, h / 2f, h * 0.38f, pt);
            postInvalidateOnAnimation();
        }
    }

    // ============================================================
    //  গ্লাস (কাচের মতো স্বচ্ছ) প্যানেল - টাইমার স্ক্রিন
    // ============================================================
    static final class Glass extends FrameLayout {
        final Pal p;
        final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rf = new RectF();
        final Path clip = new Path();
        final Matrix m = new Matrix();
        final long t0 = SystemClock.uptimeMillis();
        LinearGradient panelG;
        LinearGradient streakG;
        int gh;
        boolean gd;

        Glass(Context c, Pal p) {
            super(c);
            this.p = p;
            setWillNotDraw(false);
            setClickable(true);
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            float br = 0.5f + 0.5f * sin(t * 2.2f);
            c.drawColor(p.scrim);
            float mg = dp(10);
            float rr = dp(18);
            rf.set(mg, mg, w - mg, h - mg);
            if (panelG == null || gh != (int) h || gd != p.dark) {
                gh = (int) h;
                gd = p.dark;
                panelG = new LinearGradient(0, mg, 0, h - mg, p.glassTop, p.glassBot, Shader.TileMode.CLAMP);
                streakG = new LinearGradient(0, 0, dp(90), 0,
                        new int[]{0x00FFFFFF, 0x30FFFFFF, 0x00FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
            }
            pt.setStyle(Paint.Style.FILL);
            pt.setShader(panelG);
            pt.setAlpha(255);
            c.drawRoundRect(rf, rr, rr, pt);

            clip.reset();
            clip.addRoundRect(rf, rr, rr, Path.Direction.CW);
            c.save();
            c.clipPath(clip);
            float prog = (t % 3.8f) / 3.8f;
            float x = -dp(120) + (w + dp(240)) * prog;
            m.setSkew(-0.35f, 0f, 0f, h / 2f);
            m.postTranslate(x, 0f);
            streakG.setLocalMatrix(m);
            pt.setShader(streakG);
            pt.setAlpha(255);
            c.drawRect(0, 0, w, h, pt);
            c.restore();

            pt.setShader(null);
            pt.setStyle(Paint.Style.STROKE);
            pt.setStrokeWidth(dp(3.2f));
            pt.setColor(0xFFB388FF);
            pt.setAlpha(al(26f + 34f * br));
            c.drawRoundRect(rf, rr, rr, pt);
            pt.setStrokeWidth(dp(1.2f));
            pt.setColor(p.glassBorder);
            c.drawRoundRect(rf, rr, rr, pt);
            postInvalidateOnAnimation();
        }
    }

    // ============================================================
    //  বড় মেসেজ হলে সর্বোচ্চ উচ্চতা সীমা
    // ============================================================
    static final class MaxScroll extends ScrollView {
        final int max;

        MaxScroll(Context c, int max) {
            super(c);
            this.max = max;
        }

        @Override
        protected void onMeasure(int w, int h) {
            super.onMeasure(w, View.MeasureSpec.makeMeasureSpec(max, View.MeasureSpec.AT_MOST));
        }
    }

    // ============================================================
    //  পুরো UI সাজানো
    // ============================================================
    static final class UI {
        final Activity act;
        final Cfg cfg;
        final Pal pal = new Pal();
        Dialog dlg;

        final GlowFrame root;
        final Card card;
        final LinearLayout main;
        final Glass glass;
        final Banner banner;

        final List<View> intro = new ArrayList<View>();
        final List<View> gKids = new ArrayList<View>();
        final List<TextView> bulletTvs = new ArrayList<TextView>();
        final List<TextView> chips = new ArrayList<TextView>();
        TextView capTv, titleTv, msgTv, curPill, newPill, footTv, gLabel, gCount;
        Bar bar;

        int selIdx = 0;
        long until = 0L;
        long total = 0L;
        boolean timerOpen = false;

        final Runnable tick = new Runnable() {
            @Override
            public void run() {
                try {
                    long left = until - System.currentTimeMillis();
                    if (left < 0L) left = 0L;
                    gCount.setText(fmt(left));
                    bar.set(total > 0L ? (float) left / (float) total : 0f);
                    if (left > 0L) H.postDelayed(this, 250);
                } catch (Throwable t) {
                    // ignore
                }
            }
        };

        final Runnable themeTick = new Runnable() {
            @Override
            public void run() {
                try {
                    boolean d = isDark();
                    if (d != pal.dark) {
                        pal.set(d);
                        restyle();
                    }
                    H.postDelayed(this, 700);
                } catch (Throwable t) {
                    // ignore
                }
            }
        };

        boolean isDark() {
            if ("dark".equals(cfg.theme)) return true;
            if ("light".equals(cfg.theme)) return false;
            int m = act.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            return m == Configuration.UI_MODE_NIGHT_YES;
        }

        TextView tv(String s, float size, boolean bold, int gravity) {
            TextView t = new TextView(act);
            t.setText(s);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
            t.setGravity(gravity);
            if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setIncludeFontPadding(false);
            return t;
        }

        TextView pill(String s) {
            TextView t = tv(s, 10f, true, Gravity.CENTER);
            t.setLetterSpacing(0.08f);
            return t;
        }

        void stylePill(TextView t) {
            if (t == null) return;
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(10));
            g.setColor(pal.chipFill);
            g.setStroke((int) dp(1), pal.chipStroke);
            t.setBackground(g);
            t.setPadding((int) dp(10), (int) dp(4), (int) dp(10), (int) dp(4));
            t.setTextColor(pal.accent);
        }

        void styleChips() {
            for (int i = 0; i < chips.size(); i++) {
                TextView c = chips.get(i);
                GradientDrawable g = new GradientDrawable();
                g.setCornerRadius(dp(14));
                if (i == selIdx) {
                    g.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
                    g.setColors(new int[]{0xFFC8AEFF, 0xFF7B4DDB});
                    c.setTextColor(0xFFFFFFFF);
                } else {
                    g.setColor(pal.chipFill);
                    g.setStroke((int) dp(1), pal.chipStroke);
                    c.setTextColor(pal.title);
                }
                c.setBackground(g);
                c.setPadding((int) dp(13), (int) dp(8), (int) dp(13), (int) dp(8));
            }
        }

        void restyle() {
            capTv.setTextColor(pal.accent);
            titleTv.setTextColor(pal.title);
            msgTv.setTextColor(pal.text);
            for (int i = 0; i < bulletTvs.size(); i++) bulletTvs.get(i).setTextColor(pal.text);
            stylePill(curPill);
            stylePill(newPill);
            if (footTv != null) footTv.setTextColor(pal.sub);
            gLabel.setTextColor(pal.text);
            gCount.setTextColor(pal.title);
            styleChips();
            root.invalidate();
            card.invalidate();
        }

        UI(Activity a, Cfg c) {
            act = a;
            cfg = c;
            pal.set(isDark());
            final Context ctx = a;
            final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
            final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

            String appName = "App";
            String ver = "1.0";
            try {
                PackageManager pm = a.getPackageManager();
                CharSequence cs = pm.getApplicationLabel(a.getApplicationInfo());
                if (cs != null) appName = cs.toString();
                String v = pm.getPackageInfo(a.getPackageName(), 0).versionName;
                if (v != null && v.length() > 0) ver = v;
            } catch (Throwable t) {
                // ডিফল্ট থাকবে
            }

            root = new GlowFrame(ctx, dp(GLOW), dp(22));
            card = new Card(ctx, pal, dp(22));
            root.addView(card, new FrameLayout.LayoutParams(MATCH, WRAP));

            main = new LinearLayout(ctx);
            main.setOrientation(LinearLayout.VERTICAL);
            card.addView(main, new FrameLayout.LayoutParams(MATCH, WRAP));

            int sh = DM.heightPixels;
            float bh = Math.min(dp(170), Math.max(dp(96), sh * 0.26f));
            banner = new Banner(ctx, pal, makeLogo(a));
            main.addView(banner, new LinearLayout.LayoutParams(MATCH, (int) bh));

            LinearLayout body = new LinearLayout(ctx);
            body.setOrientation(LinearLayout.VERTICAL);
            body.setGravity(Gravity.CENTER_HORIZONTAL);
            body.setPadding((int) dp(22), (int) dp(2), (int) dp(22), (int) dp(14));
            main.addView(body, new LinearLayout.LayoutParams(MATCH, WRAP));

            // ভার্সন পিল
            LinearLayout pills = new LinearLayout(ctx);
            pills.setOrientation(LinearLayout.HORIZONTAL);
            pills.setGravity(Gravity.CENTER);
            curPill = pill(cfg.curLabel + "  v" + ver);
            pills.addView(curPill, new LinearLayout.LayoutParams(WRAP, WRAP));
            if (cfg.latest.length() > 0) {
                newPill = pill(cfg.newLabel + "  v" + cfg.latest);
                LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(WRAP, WRAP);
                nl.leftMargin = (int) dp(8);
                pills.addView(newPill, nl);
            }
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(WRAP, WRAP);
            pl.bottomMargin = (int) dp(10);
            body.addView(pills, pl);
            intro.add(pills);

            capTv = tv(appName.toUpperCase(Locale.US), 11f, true, Gravity.CENTER);
            capTv.setLetterSpacing(0.16f);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(MATCH, WRAP);
            cl.bottomMargin = (int) dp(4);
            body.addView(capTv, cl);
            intro.add(capTv);

            titleTv = tv(cfg.title, 19f, true, Gravity.CENTER);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(MATCH, WRAP);
            tl.bottomMargin = (int) dp(8);
            body.addView(titleTv, tl);
            intro.add(titleTv);

            // মেসেজ + পয়েন্ট (স্ক্রল করবে, সর্বোচ্চ ১৫০dp)
            int maxMsg = (int) Math.min(dp(150), Math.max(dp(60), sh - dp(360)));
            MaxScroll sc = new MaxScroll(ctx, maxMsg);
            sc.setVerticalScrollBarEnabled(false);
            sc.setOverScrollMode(View.OVER_SCROLL_NEVER);
            LinearLayout scBody = new LinearLayout(ctx);
            scBody.setOrientation(LinearLayout.VERTICAL);
            sc.addView(scBody, new FrameLayout.LayoutParams(MATCH, WRAP));
            body.addView(sc, new LinearLayout.LayoutParams(MATCH, WRAP));

            msgTv = tv(cfg.message, 13f, false, Gravity.CENTER);
            msgTv.setLineSpacing(0f, 1.18f);
            scBody.addView(msgTv, new LinearLayout.LayoutParams(MATCH, WRAP));
            intro.add(msgTv);

            for (int i = 0; i < cfg.points.size(); i++) {
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.addView(new Dot(ctx, pal, i * 0.9f), new LinearLayout.LayoutParams((int) dp(14), (int) dp(14)));
                TextView bt = tv(cfg.points.get(i), 12f, false, Gravity.LEFT | Gravity.CENTER_VERTICAL);
                bulletTvs.add(bt);
                LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, WRAP, 1f);
                bl.leftMargin = (int) dp(4);
                row.addView(bt, bl);
                LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(MATCH, WRAP);
                rl.topMargin = (int) dp(i == 0 ? 12 : 6);
                rl.leftMargin = (int) dp(6);
                scBody.addView(row, rl);
                intro.add(row);
            }

            // বাটন
            Btn upd = new Btn(ctx, pal, true, cfg.updateBtn);
            LinearLayout.LayoutParams ul = new LinearLayout.LayoutParams(MATCH, (int) dp(50));
            ul.topMargin = (int) dp(14);
            ul.leftMargin = -(int) dp(5);
            ul.rightMargin = -(int) dp(5);
            body.addView(upd, ul);
            intro.add(upd);
            upd.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openUrl();
                }
            });

            if (cfg.laterEnabled) {
                Btn later = new Btn(ctx, pal, false, cfg.laterBtn);
                LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(MATCH, (int) dp(50));
                ll.leftMargin = -(int) dp(5);
                ll.rightMargin = -(int) dp(5);
                body.addView(later, ll);
                intro.add(later);
                later.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        openTimer();
                    }
                });
            }

            if (cfg.footer.length() > 0) {
                footTv = tv(cfg.footer, 10f, true, Gravity.CENTER);
                footTv.setLetterSpacing(0.14f);
                LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(MATCH, WRAP);
                fl.topMargin = (int) dp(8);
                body.addView(footTv, fl);
                intro.add(footTv);
            }

            // গ্লাস টাইমার স্ক্রিন
            glass = new Glass(ctx, pal);
            glass.setVisibility(View.GONE);
            card.addView(glass, new FrameLayout.LayoutParams(MATCH, MATCH));
            LinearLayout gl = new LinearLayout(ctx);
            gl.setOrientation(LinearLayout.VERTICAL);
            gl.setGravity(Gravity.CENTER);
            gl.setPadding((int) dp(26), (int) dp(22), (int) dp(26), (int) dp(22));
            glass.addView(gl, new FrameLayout.LayoutParams(MATCH, MATCH));

            ClockView clock = new ClockView(ctx, pal);
            gl.addView(clock, new LinearLayout.LayoutParams((int) dp(68), (int) dp(68)));
            gKids.add(clock);

            gLabel = tv(cfg.timerTitle, 13f, false, Gravity.CENTER);
            LinearLayout.LayoutParams g1 = new LinearLayout.LayoutParams(MATCH, WRAP);
            g1.topMargin = (int) dp(12);
            gl.addView(gLabel, g1);
            gKids.add(gLabel);

            gCount = tv("00:00:00", 32f, true, Gravity.CENTER);
            gCount.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            gCount.setShadowLayer(dp(12), 0f, 0f, 0xCCB388FF);
            LinearLayout.LayoutParams g2 = new LinearLayout.LayoutParams(MATCH, WRAP);
            g2.topMargin = (int) dp(6);
            gl.addView(gCount, g2);
            gKids.add(gCount);

            bar = new Bar(ctx, pal);
            LinearLayout.LayoutParams g3 = new LinearLayout.LayoutParams(MATCH, (int) dp(6));
            g3.topMargin = (int) dp(12);
            g3.leftMargin = (int) dp(6);
            g3.rightMargin = (int) dp(6);
            gl.addView(bar, g3);
            gKids.add(bar);

            if (cfg.opts.size() > 1) {
                LinearLayout chipRow = new LinearLayout(ctx);
                chipRow.setOrientation(LinearLayout.HORIZONTAL);
                chipRow.setGravity(Gravity.CENTER);
                for (int i = 0; i < cfg.opts.size(); i++) {
                    final int idx = i;
                    TextView ch = tv(label(cfg.opts.get(i).longValue()), 12f, true, Gravity.CENTER);
                    chips.add(ch);
                    LinearLayout.LayoutParams chl = new LinearLayout.LayoutParams(WRAP, WRAP);
                    if (i > 0) chl.leftMargin = (int) dp(8);
                    chipRow.addView(ch, chl);
                    ch.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            pickChip(idx, v);
                        }
                    });
                }
                LinearLayout.LayoutParams g4 = new LinearLayout.LayoutParams(MATCH, WRAP);
                g4.topMargin = (int) dp(16);
                gl.addView(chipRow, g4);
                gKids.add(chipRow);
            }

            Btn cancel = new Btn(ctx, pal, false, cfg.cancelBtn);
            LinearLayout.LayoutParams g5 = new LinearLayout.LayoutParams(MATCH, (int) dp(50));
            g5.topMargin = (int) dp(14);
            gl.addView(cancel, g5);
            gKids.add(cancel);
            cancel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    closeAnimated();
                }
            });

            restyle();

            // শুরুর অবস্থা (অ্যানিমেশনের জন্য)
            root.setAlpha(0f);
            root.setScaleX(0.6f);
            root.setScaleY(0.6f);
            for (int i = 0; i < intro.size(); i++) {
                View v = intro.get(i);
                v.setAlpha(0f);
                v.setTranslationY(dp(14));
            }
        }

        static Bitmap makeLogo(Activity a) {
            try {
                Drawable d = a.getApplicationInfo().loadIcon(a.getPackageManager());
                if (d == null) return null;
                int s = 128;
                Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
                Canvas cv = new Canvas(b);
                d.setBounds(0, 0, s, s);
                d.draw(cv);
                return b;
            } catch (Throwable t) {
                return null;
            }
        }

        void start() {
            root.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(520)
                    .setInterpolator(new OvershootInterpolator(1.15f)).start();
            for (int i = 0; i < intro.size(); i++) {
                intro.get(i).animate().alpha(1f).translationY(0f)
                        .setStartDelay(260 + i * 85).setDuration(430)
                        .setInterpolator(new DecelerateInterpolator()).start();
            }
            H.postDelayed(themeTick, 700);
        }

        void stop() {
            try {
                H.removeCallbacks(tick);
                H.removeCallbacks(themeTick);
                root.animate().cancel();
                main.animate().cancel();
                glass.animate().cancel();
                for (int i = 0; i < intro.size(); i++) intro.get(i).animate().cancel();
                for (int i = 0; i < gKids.size(); i++) gKids.get(i).animate().cancel();
            } catch (Throwable t) {
                // ignore
            }
        }

        void openUrl() {
            try {
                if (cfg.updateUrl.length() == 0) return;
                Intent it = new Intent(Intent.ACTION_VIEW, Uri.parse(cfg.updateUrl));
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                act.startActivity(it);
            } catch (Throwable t) {
                // ignore
            }
        }

        /** Later চাপলে: গ্লাস টাইমার স্ক্রিন + সময় চালু। */
        void openTimer() {
            try {
                if (timerOpen) return;
                timerOpen = true;
                selIdx = 0;
                commit();
                styleChips();
                glass.setVisibility(View.VISIBLE);
                glass.setAlpha(0f);
                glass.setScaleX(0.9f);
                glass.setScaleY(0.9f);
                glass.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(430)
                        .setInterpolator(new OvershootInterpolator(1.1f)).start();
                main.animate().alpha(0.14f).scaleX(0.95f).scaleY(0.95f).setDuration(380).start();
                for (int i = 0; i < gKids.size(); i++) {
                    View v = gKids.get(i);
                    v.setAlpha(0f);
                    v.setTranslationY(dp(16));
                    v.animate().alpha(1f).translationY(0f).setStartDelay(160 + i * 80).setDuration(420)
                            .setInterpolator(new DecelerateInterpolator()).start();
                }
                H.removeCallbacks(tick);
                H.post(tick);
            } catch (Throwable t) {
                // ignore
            }
        }

        void pickChip(int idx, View v) {
            try {
                selIdx = idx;
                styleChips();
                commit();
                v.animate().cancel();
                v.setScaleX(0.9f);
                v.setScaleY(0.9f);
                v.animate().scaleX(1f).scaleY(1f).setDuration(300)
                        .setInterpolator(new OvershootInterpolator(3f)).start();
                H.removeCallbacks(tick);
                H.post(tick);
            } catch (Throwable t) {
                // ignore
            }
        }

        void commit() {
            long ms = cfg.opts.get(selIdx).longValue();
            total = ms;
            until = System.currentTimeMillis() + ms;
            setSnooze(act, ms);
            schedule(ms);
        }

        void closeAnimated() {
            try {
                root.animate().alpha(0f).scaleX(0.88f).scaleY(0.88f).setDuration(260)
                        .setInterpolator(new DecelerateInterpolator())
                        .withEndAction(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    if (dlg != null) dlg.dismiss();
                                } catch (Throwable t) {
                                    // ignore
                                }
                            }
                        }).start();
            } catch (Throwable t) {
                try {
                    if (dlg != null) dlg.dismiss();
                } catch (Throwable t2) {
                    // ignore
                }
            }
        }
    }
}
