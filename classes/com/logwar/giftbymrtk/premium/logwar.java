package com.logwar.giftbymrtk.premium;

import android.animation.ValueAnimator;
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
import android.graphics.Outline;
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
import android.view.ViewOutlineProvider;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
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
 * logwar - প্রিমিয়াম গিফট ডায়ালগ (লাল সফট 3D UI, আসল 3D ঈগল, টাইমার, রিমোট JSON, অফলাইন সাপোর্ট)।
 * hook: invoke-static {p0}, Lcom/logwar/giftbymrtk/premium/logwar;->show(Landroid/app/Activity;)V
 * কোনো XML / ছবি / বাইরের লাইব্রেরি নেই। সব কিছু কোড দিয়ে আঁকা।
 */
public final class logwar {

    // ====== শুধু এই লিংকটা নিজের JSON লিংক দিয়ে বদলাবেন ======
    static final String CONTROL_URL = "https://pastebin.com/raw/YOUR_ID";

    static final float GLOW = 16f;
    private static final String PREF = "logwar_prefs";

    private static final Handler H = new Handler(Looper.getMainLooper());
    private static Dialog sDialog;
    private static Runnable sPending;
    private static Runnable sEarly;
    private static Cfg sCfg;
    private static WeakReference<Activity> sAct;
    private static volatile boolean sFetching;
    private static boolean sDecided;
    private static DisplayMetrics DM;

    private logwar() {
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

    static float sqrt(float x) {
        return (float) Math.sqrt(x);
    }

    static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    static float clamp(float x, float a, float b) {
        return x < a ? a : (x > b ? b : x);
    }

    static float sm(float x) {
        x = clamp(x, 0f, 1f);
        return x * x * (3f - 2f * x);
    }

    static int al(float v) {
        if (v < 0f) return 0;
        if (v > 255f) return 255;
        return (int) v;
    }

    static int rgb(int r, int g, int b) {
        return 0xFF000000 | (r << 16) | (g << 8) | b;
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
            sDecided = false;

            // নেট ধীর হলে সেভ করা কপি দিয়ে ২.৫ সেকেন্ড পর আগেই দেখাবে
            try {
                String cs = loadCache(act);
                if (cs != null) {
                    final Cfg ce = Cfg.parse(cs);
                    if (ce.enabled) {
                        cancelEarly();
                        sEarly = new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    sEarly = null;
                                    if (!sDecided) handle(act, ce);
                                } catch (Throwable t) {
                                    // ignore
                                }
                            }
                        };
                        H.postDelayed(sEarly, 700L);
                    }
                }
            } catch (Throwable t) {
                // ignore
            }

            new Thread(new Runnable() {
                @Override
                public void run() {
                    Cfg c = null;
                    String raw = null;
                    boolean gone = false;
                    try {
                        raw = download(CONTROL_URL);
                        c = Cfg.parse(raw);
                    } catch (Throwable t) {
                        c = null;
                        if (t instanceof GoneException) gone = true;
                    }
                    sFetching = false;
                    final Cfg fc = c;
                    final String fraw = raw;
                    final boolean fgone = gone;
                    try {
                        act.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    finish(act, fc, fgone, fraw);
                                } catch (Throwable t) {
                                    // ignore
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

    private static void finish(Activity act, Cfg c, boolean gone, String raw) {
        sDecided = true;
        cancelEarly();
        if (c != null) {
            saveCache(act, raw);
            applyFinal(act, c);
            return;
        }
        if (gone) {
            clearCache(act);
            clearSnooze(act);
            cancelPending();
            dismissCurrent();
            return;
        }
        // নেট নেই / সার্ভার সমস্যা: সর্বশেষ সেভ করা কপি দিয়ে চলবে
        String cs = loadCache(act);
        if (cs != null) {
            try {
                applyFinal(act, Cfg.parse(cs));
            } catch (Throwable t) {
                // ignore
            }
        }
    }

    private static void applyFinal(Activity act, Cfg c) {
        if (!c.enabled) {
            cancelPending();
            dismissCurrent();
            clearSnooze(act);
            return;
        }
        if (sDialog != null) {
            sCfg = c;
            return;
        }
        handle(act, c);
    }

    private static void handle(Activity act, Cfg c) {
        sCfg = c;
        if (!alive(act)) return;
        long left = snoozeLeft(act);
        if (left > 0L) {
            schedule(left);
            return;
        }
        display(act, c);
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
    static final class GoneException extends IOException {
        private static final long serialVersionUID = 1L;
    }

    private static String download(String u) throws Exception {
        HttpURLConnection c = null;
        InputStream in = null;
        try {
            c = (HttpURLConnection) new URL(u).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setUseCaches(false);
            c.setRequestMethod("GET");
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) logwar");
            c.setRequestProperty("Cache-Control", "no-cache");
            int code = c.getResponseCode();
            if (code == 404 || code == 410) throw new GoneException();
            if (code != 200) throw new IOException("http");
            in = c.getInputStream();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1) {
                bo.write(buf, 0, n);
            }
            String s = new String(bo.toByteArray(), "UTF-8");
            if (s.length() > 0 && s.charAt(0) == '\uFEFF') s = s.substring(1);
            return s.trim();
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
    //  সেভ করা কপি (অফলাইন) + টাইমার
    // ============================================================
    static void saveCache(Context ctx, String raw) {
        try {
            ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("cfg_json", raw).apply();
        } catch (Throwable t) {
            // ignore
        }
    }

    static String loadCache(Context ctx) {
        try {
            return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("cfg_json", null);
        } catch (Throwable t) {
            return null;
        }
    }

    static void clearCache(Context ctx) {
        try {
            ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove("cfg_json").apply();
        } catch (Throwable t) {
            // ignore
        }
    }

    static void clearSnooze(Context ctx) {
        try {
            ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove("until").remove("set_at").apply();
        } catch (Throwable t) {
            // ignore
        }
    }

    static long snoozeLeft(Context ctx) {
        try {
            SharedPreferences prefs = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
            long until = prefs.getLong("until", 0L);
            long setAt = prefs.getLong("set_at", 0L);
            long now = System.currentTimeMillis();
            if (now < setAt) {
                prefs.edit().remove("until").remove("set_at").apply();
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

    private static void cancelEarly() {
        try {
            if (sEarly != null) H.removeCallbacks(sEarly);
            sEarly = null;
        } catch (Throwable t) {
            // ignore
        }
    }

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
    //  JSON কনফিগ
    // ============================================================
    static final class Cfg {
        boolean enabled;
        boolean laterEnabled;
        String theme;
        String badge;
        String title;
        String message;
        String claimUrl;
        String claimBtn;
        String laterBtn;
        String timerTitle;
        String cancelBtn;
        String footer;
        final List<String> points = new ArrayList<String>();
        final List<Long> opts = new ArrayList<Long>();

        static Cfg parse(String s) throws Exception {
            JSONObject j = new JSONObject(s);
            Cfg c = new Cfg();
            c.enabled = bool(j, "enabled", false);
            c.laterEnabled = bool(j, "later_enabled", true);
            c.theme = str(j, "theme", "auto").toLowerCase(Locale.US);
            c.badge = str(j, "badge", "PREMIUM GIFT");
            c.title = str(j, "title", "Your Premium Gift");
            c.message = str(j, "message", "A special gift is waiting for you. Claim it now and enjoy premium features.");
            c.claimUrl = str(j, "claim_url", "");
            c.claimBtn = str(j, "claim_button", "Claim Gift");
            c.laterBtn = str(j, "later_button", "Remind me later");
            c.timerTitle = str(j, "timer_title", "You can use the app for");
            c.cancelBtn = str(j, "cancel_button", "Cancel");
            c.footer = str(j, "footer", "");

            JSONArray pa = j.optJSONArray("points");
            if (pa == null) {
                c.points.add("Unlock all premium features");
                c.points.add("No ads, faster and smoother");
                c.points.add("Exclusive gift from MRTK");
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
                win.setDimAmount(0.66f);
                int w = (int) Math.min(DM.widthPixels - dp(8), dp(340) + 2f * dp(GLOW));
                win.setLayout(w, ViewGroup.LayoutParams.WRAP_CONTENT);
                win.setGravity(Gravity.CENTER);
            }
            d.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface di) {
                    ui.stop();
                    if (sDialog == d) sDialog = null;
                }
            });
            sDialog = d;
            d.show();
            ui.start();
        } catch (Throwable t) {
            // ডায়ালগ ব্যর্থ হলেও অ্যাপ ক্র্যাশ করবে না
        }
    }

    // ============================================================
    //  থিমের রঙ (লাল সফট UI)
    // ============================================================
    static final class Pal {
        boolean dark;
        int cardTop, cardBot, title, text, sub, accent, accentHi, accentLo;
        int scrim, glassTop, glassBot, glassBorder, chipFill, chipStroke, fieldBg, edgeLight, edgeDark;
        int softTop, softBot;

        void set(boolean d) {
            dark = d;
            if (d) {
                cardTop = 0xFF3C131C;
                cardBot = 0xFF1E0A10;
                title = 0xFFFFF1F1;
                text = 0xFFEBCBCE;
                sub = 0xFFB98A90;
                accent = 0xFFFF4D5E;
                accentHi = 0xFFFF7A86;
                accentLo = 0xFFC70F24;
                scrim = 0x55000000;
                glassTop = 0xD0451823;
                glassBot = 0xD01C0A10;
                glassBorder = 0x66FF8A93;
                chipFill = 0x26FF4D5E;
                chipStroke = 0x66FF4D5E;
                fieldBg = 0xFF16060B;
                edgeLight = 0x33FFFFFF;
                edgeDark = 0x88000000;
                softTop = 0xFF42171F;
                softBot = 0xFF2B0E14;
            } else {
                cardTop = 0xFFFFF6F5;
                cardBot = 0xFFFAD9D9;
                title = 0xFF3A0D12;
                text = 0xFF5A2A30;
                sub = 0xFF8C5A60;
                accent = 0xFFE53935;
                accentHi = 0xFFFF6F6B;
                accentLo = 0xFFB71C1C;
                scrim = 0x44FFFFFF;
                glassTop = 0xE8FFFFFF;
                glassBot = 0xD6FAD2D2;
                glassBorder = 0x88E53935;
                chipFill = 0x1AE53935;
                chipStroke = 0x66E53935;
                fieldBg = 0xFFF1C4C4;
                edgeLight = 0xCCFFFFFF;
                edgeDark = 0x55B07070;
                softTop = 0xFFFFFFFF;
                softBot = 0xFFF8D2D2;
            }
        }
    }

    // ============================================================
    //  বাইরের ঘূর্ণি নিয়ন গ্লো + বর্ডার
    // ============================================================
    static final class GlowFrame extends FrameLayout {
        final float g;
        final float r;
        final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rf = new RectF();
        final Matrix m = new Matrix();
        final Matrix m2 = new Matrix();
        final long t0 = SystemClock.uptimeMillis();
        SweepGradient sweep;
        SweepGradient comet;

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
                    new int[]{0xFFFFB3A7, 0x00FF1744, 0xFFFF3D3D, 0x00FF9100, 0xFFFFB3A7},
                    new float[]{0f, 0.25f, 0.5f, 0.75f, 1f});
            comet = new SweepGradient(w / 2f, h / 2f,
                    new int[]{0x00FFD0D4, 0x00FFD0D4, 0xFFFFFFFF, 0x00FFD0D4},
                    new float[]{0f, 0.78f, 0.975f, 1f});
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            if (sweep == null) return;
            float w = getWidth();
            float h = getHeight();
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            m.setRotate((t * 55f) % 360f, w / 2f, h / 2f);
            sweep.setLocalMatrix(m);
            m2.setRotate((t * 150f) % 360f, w / 2f, h / 2f);
            comet.setLocalMatrix(m2);
            float br = 0.5f + 0.5f * sin(t * 2.4f);
            rf.set(g, g, w - g, h - g);
            pt.setShader(sweep);
            pt.setStyle(Paint.Style.STROKE);
            for (int i = 3; i >= 1; i--) {
                pt.setStrokeWidth(dp(1.6f) + i * dp(3.8f));
                pt.setAlpha(al((64 - i * 16) * (0.55f + 0.45f * br)));
                c.drawRoundRect(rf, r, r, pt);
            }
            // ঘুরন্ত উজ্জ্বল আলোর ধূমকেতু (শাইনিং গ্লো)
            pt.setShader(comet);
            pt.setStrokeWidth(dp(8f));
            pt.setAlpha(120);
            c.drawRoundRect(rf, r, r, pt);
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
            pt.setShader(comet);
            pt.setStrokeWidth(dp(2.6f));
            pt.setAlpha(255);
            c.drawRoundRect(rf, r, r, pt);
            postInvalidateOnAnimation();
        }
    }

    // ============================================================
    //  কার্ড (গোল কোণা, 3D কিনারা, ভেতরে ভাসমান লাল আলো)
    // ============================================================
    static final class Card extends FrameLayout {
        final Pal p;
        final float r;
        final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint orbP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint edgeP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint spP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rf = new RectF();
        final Matrix m = new Matrix();
        final RadialGradient orbG;
        final float orbR;
        final float[] spx = new float[10];
        final float[] spy = new float[10];
        final float[] sph = new float[10];
        final long t0 = SystemClock.uptimeMillis();
        LinearGradient bodyG;
        LinearGradient edgeG;
        LinearGradient shineG;
        int gh;
        int gk;

        Card(Context c, Pal p, final float r) {
            super(c);
            this.p = p;
            this.r = r;
            setWillNotDraw(false);
            // GPU দিয়ে গোল কোণায় কাটা (দ্রুত ও স্মুথ)
            setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View v, Outline o) {
                    o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), r);
                }
            });
            setClipToOutline(true);
            orbR = dp(130);
            orbG = new RadialGradient(0, 0, orbR, 0xFFFF3D4F, 0x00FF3D4F, Shader.TileMode.CLAMP);
            Random rr = new Random(21);
            for (int i = 0; i < 10; i++) {
                spx[i] = 0.06f + rr.nextFloat() * 0.88f;
                spy[i] = 0.30f + rr.nextFloat() * 0.66f;
                sph[i] = rr.nextFloat();
            }
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            edgeG = new LinearGradient(0, 0, w, h,
                    new int[]{0x66FFFFFF, 0x00FFFFFF, 0x00000000, 0x77000000},
                    new float[]{0f, 0.35f, 0.65f, 1f}, Shader.TileMode.CLAMP);
            shineG = new LinearGradient(0, 0, dp(120), 0,
                    new int[]{0x00FFFFFF, 0x30FFFFFF, 0x00FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
        }

        @Override
        protected void dispatchDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            int key = p.dark ? 1 : 2;
            if (bodyG == null || gh != (int) h || gk != key) {
                gh = (int) h;
                gk = key;
                bodyG = new LinearGradient(0, 0, w * 0.4f, h, p.cardTop, p.cardBot, Shader.TileMode.CLAMP);
            }
            fillP.setShader(bodyG);
            fillP.setStyle(Paint.Style.FILL);
            c.drawRect(0, 0, w, h, fillP);
            c.save();
            c.translate(w * (0.25f + 0.5f * (0.5f + 0.5f * sin(t * 0.45f))), h * (0.62f + 0.1f * cos(t * 0.4f)));
            orbP.setShader(orbG);
            orbP.setAlpha(p.dark ? 66 : 44);
            c.drawCircle(0, 0, orbR, orbP);
            c.restore();
            super.dispatchDraw(c);
            // 3D কিনারার আলো-ছায়া
            if (edgeG != null) {
                rf.set(dp(1.2f), dp(1.2f), w - dp(1.2f), h - dp(1.2f));
                edgeP.setShader(edgeG);
                edgeP.setStyle(Paint.Style.STROKE);
                edgeP.setStrokeWidth(dp(2.4f));
                c.drawRoundRect(rf, r - dp(1.2f), r - dp(1.2f), edgeP);
            }
            // ঝিকমিক তারা
            spP.setStyle(Paint.Style.STROKE);
            spP.setStrokeCap(Paint.Cap.ROUND);
            spP.setStrokeWidth(dp(1.1f));
            for (int i = 0; i < spx.length; i++) {
                float tw = Math.max(0f, sin(t * 1.5f + sph[i] * 6.2831f));
                tw = tw * tw * tw;
                int a = al(230f * tw);
                if (a < 10) continue;
                float x = spx[i] * w;
                float y = spy[i] * h;
                float len = dp(2.5f + 4.5f * tw);
                spP.setColor(p.dark ? 0xFFFFD0D4 : 0xFFFF5A68);
                spP.setAlpha(a);
                c.drawLine(x - len, y, x + len, y, spP);
                c.drawLine(x, y - len, x, y + len, spP);
            }
            spP.setStrokeCap(Paint.Cap.BUTT);
            // কার্ডের উপর দিয়ে চকচকে আলোর ফিতা
            float prog = (t % 5.5f) / 5.5f;
            if (prog < 0.5f && shineG != null) {
                float e = prog / 0.5f;
                float x = -dp(140) + (w + dp(280)) * e;
                m.setSkew(-0.35f, 0f, 0f, h / 2f);
                m.postTranslate(x, 0f);
                shineG.setLocalMatrix(m);
                fillP.setShader(shineG);
                fillP.setAlpha(p.dark ? 255 : 190);
                c.drawRect(0, 0, w, h, fillP);
            }
            postInvalidateOnAnimation();
        }
    }

    // ============================================================
    //  দৃশ্য: আকাশ, সূর্য, পাহাড়, গাছ + আসল 3D ঈগল
    // ============================================================
    static final class Scene extends View {
        static final float PERIOD = 20f;
        static final float SC = 0.76f;
        static final float DC = 420f;
        static final int MAXI = 460;
        static final int MAXV = 2800;
        static final float CA = 0.9397f;
        static final float SA = 0.342f;
        static final float LX = -0.4467f;
        static final float LY = 0.7444f;
        static final float LZ = 0.4963f;

        final Pal p;
        final long t0 = SystemClock.uptimeMillis();
        final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pf = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rf = new RectF();
        final Path path = new Path();
        final Path[] ridgeFill = new Path[3];
        final Path[] ridgeTop = new Path[3];
        final Path rockP = new Path();
        final Path trunkP = new Path();
        final Path branchP = new Path();
        final Path hiP = new Path();
        final Path twigP = new Path();
        final float[] stx = new float[26];
        final float[] sty = new float[26];
        final float[] lfx = new float[34];
        final float[] lfy = new float[34];
        final float[] lfr = new float[34];
        LinearGradient skyG;
        int skyKey;
        int geoW;
        int geoH;
        float fadeY;
        LinearGradient fadeG;

        // 3D আইটেম
        final float[] ivx = new float[MAXV];
        final float[] ivy = new float[MAXV];
        final int[] ibeg = new int[MAXI];
        final int[] icnt = new int[MAXI];
        final int[] ikind = new int[MAXI];
        final int[] icol = new int[MAXI];
        final float[] idep = new float[MAXI];
        final float[] iw = new float[MAXI];
        final int[] ord = new int[MAXI];
        int nI;
        int nV;
        final float[] tvx = new float[10];
        final float[] tvy = new float[10];
        final float[] tvz = new float[10];
        final float[] tsx = new float[10];
        final float[] tsy = new float[10];
        int tn;

        // রূপান্তর
        float oX, oY, oZ, scl;
        final float[] bX = new float[3];
        final float[] bY = new float[3];
        final float[] bZ = new float[3];
        float camX, camY, camS;
        float wx, wy, wz;

        // হেড ঘোরানো
        float hCy, hSy, hCz, hSz;
        float hox, hoy, hoz;

        // পোজ
        float pAmp, pPhase, pFold, pLegs, pTail, pHy, pHp, pBrake, pGlide;

        // জয়েন্ট
        final float[] jS = new float[3];
        final float[] jE = new float[3];
        final float[] jW = new float[3];
        final float[] jH = new float[3];
        final float[] dU = new float[3];
        final float[] dF = new float[3];
        final float[] dH = new float[3];
        float ftx, fty, ftz;
        float fdx, fdy, fdz;
        final float[] tmp = new float[3];

        // পথ
        final float[] kt = new float[26];
        final float[][] kp = new float[26][3];
        final boolean[] kz = new boolean[26];
        int nk;
        final float[] pth = new float[3];
        final float[] perchC = new float[3];
        final float[] fPerch = new float[3];
        float perchFx, perchFy, perchFz;

        // ঈগলের রঙ
        static final int[] PL = {42, 52, 56, 55, 52, 48, 44, 40, 36, 32};
        static final float[] PR_Y = {3.6f, 4.6f, 3.6f, -3.2f};
        static final float[] PR_Z = {-2.2f, 0f, 2.2f, 0f};

        Scene(Context c, Pal p) {
            super(c);
            this.p = p;
            Random r = new Random(3);
            for (int i = 0; i < stx.length; i++) {
                stx[i] = r.nextFloat();
                sty[i] = r.nextFloat() * 0.45f;
            }
            Random r2 = new Random(9);
            for (int i = 0; i < lfx.length; i++) {
                lfx[i] = 108f + r2.nextFloat() * 44f;
                lfy[i] = 22f + r2.nextFloat() * 40f;
                lfr[i] = 5f + r2.nextFloat() * 5f;
            }
            buildKeys();
        }

        // ---------------- পথ ও পোজ ----------------
        void circ(float th, float[] out) {
            float a = th * 0.0174533f;
            out[0] = -6f + 58f * cos(a);
            out[1] = 12f + 8f * sin(2f * a);
            out[2] = -30f + 40f * sin(a);
        }

        void addKey(float t, float x, float y, float z, boolean zero) {
            kt[nk] = t;
            kp[nk][0] = x;
            kp[nk][1] = y;
            kp[nk][2] = z;
            kz[nk] = zero;
            nk++;
        }

        void buildKeys() {
            nk = 0;
            // বসার ভঙ্গি: শরীর প্রায় সোজা, মুখ দর্শকের দিকে-বাঁয়ে
            float fx = -0.224f, fy = 0.914f, fz = 0.342f;
            float n = sqrt(fx * fx + fy * fy + fz * fz);
            fPerch[0] = fx / n;
            fPerch[1] = fy / n;
            fPerch[2] = fz / n;
            basis(fPerch[0], fPerch[1], fPerch[2], 0f);
            // পা সোজা নিচে 20 একক নেমে ডালের উপর (x=68, y=0.2) ছোঁয়, তাই শরীরের কেন্দ্র বের করা
            perchC[0] = 68f - SC * (bX[0] * 1f + bY[0] * -9f);
            perchC[1] = 0.2f + 20f * SC - SC * (bX[1] * 1f + bY[1] * -9f);
            perchC[2] = 0f - SC * (bX[2] * 1f + bY[2] * -9f);

            addKey(0f, -70f, -64f, -140f, false);
            addKey(1.6f, -68f, -22f, -132f, false);
            for (int th = 200; th <= 560; th += 30) {
                circ(th, tmp);
                addKey(3f + (th - 200) / 360f * 5.2f, tmp[0], tmp[1], tmp[2], false);
            }
            for (int th = 590; th <= 690; th += 30) {
                circ(th, tmp);
                addKey(8.2f + (th - 560) / 130f * 1.8f, tmp[0], tmp[1], tmp[2], false);
            }
            addKey(11f, 64f, 15f, -18f, false);
            addKey(11.9f, perchC[0], perchC[1], perchC[2], true);
            addKey(15f, perchC[0], perchC[1], perchC[2], true);
            addKey(15.7f, perchC[0] + 8f, perchC[1] + 14f, perchC[2] + 6f, false);
            addKey(17.2f, 112f, 36f, -40f, false);
            addKey(19f, 175f, 70f, -150f, false);
        }

        float tang(int j, int comp) {
            if (kz[j]) return 0f;
            int a = Math.max(0, j - 1);
            int b = Math.min(nk - 1, j + 1);
            return (kp[b][comp] - kp[a][comp]) / (kt[b] - kt[a]);
        }

        void path(float t, float[] out) {
            t = clamp(t, 0f, 19f);
            int i = 0;
            while (i < nk - 2 && t > kt[i + 1]) i++;
            float h = kt[i + 1] - kt[i];
            float u = (t - kt[i]) / h;
            float h00 = 2f * u * u * u - 3f * u * u + 1f;
            float h10 = u * u * u - 2f * u * u + u;
            float h01 = -2f * u * u * u + 3f * u * u;
            float h11 = u * u * u - u * u;
            for (int k = 0; k < 3; k++) {
                out[k] = h00 * kp[i][k] + h10 * h * tang(i, k) + h01 * kp[i + 1][k] + h11 * h * tang(i + 1, k);
            }
        }

        /** bX,bY,bZ = ঈগলের সামনে/উপর/ডান দিক। roll = কাত হওয়া। */
        void basis(float fx, float fy, float fz, float roll) {
            float n = sqrt(fx * fx + fy * fy + fz * fz);
            if (n < 1e-6f) {
                fx = 1f;
                fy = 0f;
                fz = 0f;
                n = 1f;
            }
            fx /= n;
            fy /= n;
            fz /= n;
            float zx = -fz;
            float zy = 0f;
            float zz = fx;
            float zn = sqrt(zx * zx + zz * zz);
            if (zn < 1e-6f) {
                zx = 0f;
                zz = 1f;
                zn = 1f;
            }
            zx /= zn;
            zz /= zn;
            float yx = zy * fz - zz * fy;
            float yy = zz * fx - zx * fz;
            float yz = zx * fy - zy * fx;
            float c = cos(roll);
            float s = sin(roll);
            bX[0] = fx;
            bX[1] = fy;
            bX[2] = fz;
            bY[0] = yx * c - zx * s;
            bY[1] = yy * c - zy * s;
            bY[2] = yz * c - zz * s;
            bZ[0] = zx * c + yx * s;
            bZ[1] = zy * c + yy * s;
            bZ[2] = zz * c + yz * s;
        }

        final float[] pa = new float[3];
        final float[] pb = new float[3];

        void orient(float t) {
            path(t, pth);
            path(t + 0.15f, pa);
            path(t - 0.15f, pb);
            float fx = pa[0] - pb[0];
            float fy = pa[1] - pb[1];
            float fz = pa[2] - pb[2];
            float n = sqrt(fx * fx + fy * fy + fz * fz);
            if (n > 1e-6f) {
                fx /= n;
                fy /= n;
                fz /= n;
            } else {
                fx = 0f;
                fy = 0f;
                fz = 0f;
            }
            float wp = sm((t - 11f) / 0.9f) * (1f - sm((t - 15f) / 0.8f));
            float flare = sm((t - 10.4f) / 1.3f) * (1f - sm((t - 11.9f) / 0.3f));
            fy += 0.9f * flare;
            n = sqrt(fx * fx + fy * fy + fz * fz);
            if (n > 1e-6f) {
                fx /= n;
                fy /= n;
                fz /= n;
            }
            float gx = lerp(fx, fPerch[0], wp);
            float gy = lerp(fy, fPerch[1], wp);
            float gz = lerp(fz, fPerch[2], wp);
            // বাঁক নেওয়ার হার -> কাত
            path(t - 0.25f, pa);
            path(t - 0.55f, pb);
            float ax = pa[0] - pb[0];
            float az = pa[2] - pb[2];
            float an = sqrt(ax * ax + az * az + 1e-9f);
            ax /= an;
            az /= an;
            path(t + 0.25f, pa);
            path(t - 0.05f, pb);
            float cx2 = pa[0] - pb[0];
            float cz2 = pa[2] - pb[2];
            float cn = sqrt(cx2 * cx2 + cz2 * cz2 + 1e-9f);
            cx2 /= cn;
            cz2 /= cn;
            float turn = (az * cx2 - ax * cz2) / 0.3f;
            float roll = clamp(1.5f * turn, -0.75f, 0.75f) * (1f - wp);
            basis(gx, gy, gz, roll);
        }

        void poseAt(float t) {
            pFold = clamp(sm((t - 11.6f) / 0.6f) - sm((t - 15f) / 0.5f), 0f, 1f);
            if (pFold > 0.97f) {
                float sh = Math.max(0f, sin(t * 2.1f));
                sh = sh * sh * sh * sh * sh * sh;
                pFold = 1f - 0.10f * sh;
            }
            float land = sm((t - 10.2f) / 1.7f) * (1f - sm((t - 12.2f) / 0.4f));
            float pulse = Math.max(0f, sin(t * 1.3f));
            pulse = pulse * pulse;
            float amp;
            if (t < 3f) amp = 30f;
            else if (t < 9.6f) amp = 9f + 20f * pulse;
            else if (t < 11.9f) amp = 32f;
            else if (t < 15f) amp = 0f;
            else if (t < 17.5f) amp = 32f;
            else amp = 16f;
            pAmp = amp;
            pPhase = 7f * t;
            pLegs = clamp(sm((t - 10.3f) / 1.6f) - sm((t - 15f) / 1f), 0f, 1f);
            pTail = 0.6f + 0.4f * land;
            pBrake = land;
            pGlide = clamp(1f - amp / 32f, 0f, 1f);
            pHy = 0f;
            pHp = 0f;
            if (pFold > 0.85f) {
                pHy = 38f * sin(t * 0.9f);
                pHp = 7f * sin(t * 1.3f);
            }
        }

        float emitAt(float t) {
            if (t < 0.8f || t > 18.6f) return 0f;
            float fold = clamp(sm((t - 11.6f) / 0.6f) - sm((t - 15f) / 0.5f), 0f, 1f);
            float amp;
            if (t < 3f) amp = 30f;
            else if (t < 9.6f) {
                float pl = Math.max(0f, sin(t * 1.3f));
                amp = 9f + 20f * pl * pl;
            } else if (t < 11.9f) amp = 32f;
            else if (t < 15f) amp = 0f;
            else if (t < 17.5f) amp = 32f;
            else amp = 16f;
            return (1f - fold) * (0.35f + amp / 45f);
        }

        // ---------------- 3D আঁকার সরঞ্জাম ----------------
        void wxf(float lx, float ly, float lz) {
            wx = oX + scl * (bX[0] * lx + bY[0] * ly + bZ[0] * lz);
            wy = oY + scl * (bX[1] * lx + bY[1] * ly + bZ[1] * lz);
            wz = oZ + scl * (bX[2] * lx + bY[2] * ly + bZ[2] * lz);
        }

        /** ক্যামেরা সামান্য উপর থেকে দেখছে: ডানার চ্যাপ্টা দিক বোঝা যায়। */
        void rotCam() {
            float y2 = wy * CA - wz * SA;
            float z2 = wz * CA + wy * SA;
            wy = y2;
            wz = z2;
        }

        void startPoly() {
            tn = 0;
        }

        void v(float lx, float ly, float lz) {
            if (tn >= 10) return;
            wxf(lx, ly, lz);
            rotCam();
            float k = DC / (DC - wz);
            tvx[tn] = wx;
            tvy[tn] = wy;
            tvz[tn] = wz;
            tsx[tn] = camX + wx * k * camS;
            tsy[tn] = camY - wy * k * camS;
            tn++;
        }

        void endPoly(int r, int g, int b, float bias, int cull, boolean edge) {
            if (tn < 3 || nI >= MAXI || nV + tn > MAXV) {
                tn = 0;
                return;
            }
            if (cull != 0) {
                float a = 0f;
                for (int i = 0; i < tn; i++) {
                    int j = (i + 1) % tn;
                    a += tsx[i] * tsy[j] - tsx[j] * tsy[i];
                }
                if (a * cull < 0f) {
                    tn = 0;
                    return;
                }
            }
            float ux = tvx[1] - tvx[0];
            float uy = tvy[1] - tvy[0];
            float uz = tvz[1] - tvz[0];
            float vx = tvx[2] - tvx[0];
            float vy = tvy[2] - tvy[0];
            float vz = tvz[2] - tvz[0];
            float nx = uy * vz - uz * vy;
            float ny = uz * vx - ux * vz;
            float nz = ux * vy - uy * vx;
            float nn = sqrt(nx * nx + ny * ny + nz * nz);
            float d = 0.5f;
            if (nn > 1e-9f) d = Math.abs((nx * LX + ny * LY + nz * LZ) / nn);
            float sh = 0.6f + 0.5f * d;
            int cr = (int) clamp(r * sh, 0f, 255f);
            int cg = (int) clamp(g * sh, 0f, 255f);
            int cb = (int) clamp(b * sh, 0f, 255f);
            float dep = 0f;
            for (int i = 0; i < tn; i++) {
                ivx[nV + i] = tsx[i];
                ivy[nV + i] = tsy[i];
                dep += tvz[i];
            }
            ibeg[nI] = nV;
            icnt[nI] = tn;
            ikind[nI] = 0;
            icol[nI] = rgb(cr, cg, cb);
            idep[nI] = dep / tn + bias;
            iw[nI] = edge ? 1f : 0f;
            nV += tn;
            nI++;
            tn = 0;
        }

        void addLine(float ax, float ay, float az, float bx, float by, float bz, float wd, int col, float bias) {
            if (nI >= MAXI || nV + 2 > MAXV) return;
            wxf(ax, ay, az);
            rotCam();
            float ka = DC / (DC - wz);
            float sx0 = camX + wx * ka * camS;
            float sy0 = camY - wy * ka * camS;
            float z0 = wz;
            wxf(bx, by, bz);
            rotCam();
            float kb = DC / (DC - wz);
            float sx1 = camX + wx * kb * camS;
            float sy1 = camY - wy * kb * camS;
            ivx[nV] = sx0;
            ivy[nV] = sy0;
            ivx[nV + 1] = sx1;
            ivy[nV + 1] = sy1;
            ibeg[nI] = nV;
            icnt[nI] = 2;
            ikind[nI] = 1;
            icol[nI] = col;
            idep[nI] = (z0 + wz) / 2f + bias;
            iw[nI] = wd * ka * camS * scl;
            nV += 2;
            nI++;
        }

        /** kind 2 = ছোট বৃত্ত, kind 3 = আগুনের আভা। */
        void addDisc(float lx, float ly, float lz, float r, int col, float bias, int kind) {
            if (nI >= MAXI || nV + 1 > MAXV) return;
            wxf(lx, ly, lz);
            rotCam();
            float k = DC / (DC - wz);
            ivx[nV] = camX + wx * k * camS;
            ivy[nV] = camY - wy * k * camS;
            ibeg[nI] = nV;
            icnt[nI] = 1;
            ikind[nI] = kind;
            icol[nI] = col;
            idep[nI] = wz + bias;
            iw[nI] = r * k * camS * scl;
            nV += 1;
            nI++;
        }

        void hx(float x, float y, float z) {
            float qx = x - 19f;
            float qy = y - 1.5f;
            float nx = hCy * qx + hSy * z;
            float nz = -hSy * qx + hCy * z;
            float mx = hCz * nx - hSz * qy;
            float my = hSz * nx + hCz * qy;
            hox = mx + 19f;
            hoy = my + 1.5f;
            hoz = nz;
        }

        void segdir(float al, float be, float sz, float[] out) {
            float a = al * 0.0174533f;
            float b = be * 0.0174533f;
            out[0] = -sin(b);
            out[1] = sin(a) * cos(b);
            out[2] = sz * cos(a) * cos(b);
        }

        void joints(float sz) {
            float amp = pAmp;
            float ph = pPhase;
            float fold = pFold;
            jS[0] = 8f;
            jS[1] = 6.5f + 2f * fold;
            jS[2] = sz * (6.5f + 5.2f * fold);
            float aU = lerp(8f + amp * sin(ph), -6f, fold);
            float bU = lerp(12f, 72f, fold);
            float aF = lerp(2f + 1.25f * amp * sin(ph - 0.9f), -10f, fold);
            float bF = lerp(8f, 80f, fold);
            float aH = lerp(-9f + 1.7f * amp * sin(ph - 1.8f), -12f, fold);
            float bH = lerp(34f - 14f * pGlide, 84f, fold);
            segdir(aU, bU, sz, dU);
            segdir(aF, bF, sz, dF);
            segdir(aH, bH, sz, dH);
            float lu = lerp(20f, 14f, fold);
            float lf = lerp(22f, 15f, fold);
            float lh = lerp(12f, 8f, fold);
            for (int k = 0; k < 3; k++) {
                jE[k] = jS[k] + dU[k] * lu;
                jW[k] = jE[k] + dF[k] * lf;
                jH[k] = jW[k] + dH[k] * lh;
            }
        }

        /** পালকের দিক fdx.. তে। a = অক্ষ, theta = ডিগ্রি। */
        void fdir(float[] a, float theta, float droop, boolean wantPerp, float[] perp) {
            float ax = a[0];
            float ay = a[1];
            float az = a[2];
            float cx = -1f + ax * ax;
            float cy = ax * ay - 0.12f - droop;
            float cz = ax * az;
            float cn = sqrt(cx * cx + cy * cy + cz * cz);
            if (cn < 1e-6f) cn = 1f;
            cx /= cn;
            cy /= cn;
            cz /= cn;
            float th = theta * 0.0174533f;
            float ct = cos(th);
            float st = sin(th);
            float fx = ct * ax + st * cx;
            float fy = ct * ay + st * cy;
            float fz = ct * az + st * cz;
            float fn = sqrt(fx * fx + fy * fy + fz * fz);
            if (fn < 1e-6f) fn = 1f;
            fdx = fx / fn;
            fdy = fy / fn;
            fdz = fz / fn;
            if (wantPerp) {
                float qx = -st * ax + ct * cx;
                float qy = -st * ay + ct * cy;
                float qz = -st * az + ct * cz;
                float qn = sqrt(qx * qx + qy * qy + qz * qz);
                if (qn < 1e-6f) qn = 1f;
                perp[0] = qx / qn;
                perp[1] = qy / qn;
                perp[2] = qz / qn;
            }
        }

        final float[] prp = new float[3];

        void feather(float rx, float ry, float rz, float[] a, float theta, float len, float hw,
                     int r, int g, int b, float bias, float droop) {
            fdir(a, theta, droop, true, prp);
            float tx = rx + fdx * len;
            float ty = ry + fdy * len;
            float tz = rz + fdz * len;
            startPoly();
            v(rx - prp[0] * hw * 0.9f, ry - prp[1] * hw * 0.9f, rz - prp[2] * hw * 0.9f);
            v(tx - prp[0] * hw * 0.8f, ty - prp[1] * hw * 0.8f, tz - prp[2] * hw * 0.8f);
            v(tx + fdx * hw * 1.2f, ty + fdy * hw * 1.2f, tz + fdz * hw * 1.2f);
            v(tx + prp[0] * hw * 0.8f, ty + prp[1] * hw * 0.8f, tz + prp[2] * hw * 0.8f);
            v(rx + prp[0] * hw * 0.9f, ry + prp[1] * hw * 0.9f, rz + prp[2] * hw * 0.9f);
            endPoly(r, g, b, bias, 0, true);
            ftx = tx;
            fty = ty;
            ftz = tz;
        }

        void buildWing(float sz, float t) {
            joints(sz);
            float amp = pAmp;
            float ph = pPhase;
            float fold = pFold;
            float lk = lerp(1f, 0.52f, fold);
            float trl = 1f - 0.85f * fold;
            // ঝিল্লি
            float dfb = -dF[0];
            float tx = -1f + dF[0] * dF[0];
            float ty = dF[0] * dF[1];
            float tz = dF[0] * dF[2];
            float tnn = sqrt(tx * tx + ty * ty + tz * tz);
            if (tnn < 1e-6f) tnn = 1f;
            tx /= tnn;
            ty /= tnn;
            tz /= tnn;
            float hx2 = -1f + dH[0] * dH[0];
            float hy2 = dH[0] * dH[1];
            float hz2 = dH[0] * dH[2];
            float hn = sqrt(hx2 * hx2 + hy2 * hy2 + hz2 * hz2);
            if (hn < 1e-6f) hn = 1f;
            hx2 /= hn;
            hy2 /= hn;
            hz2 /= hn;
            startPoly();
            v(jS[0], jS[1], jS[2]);
            v(jE[0], jE[1], jE[2]);
            v(jW[0], jW[1], jW[2]);
            v(jH[0], jH[1], jH[2]);
            v(jH[0] + hx2 * 24f * trl, jH[1] + hy2 * 24f * trl, jH[2] + hz2 * 24f * trl);
            v(jW[0] + tx * 33f * trl, jW[1] + ty * 33f * trl, jW[2] + tz * 33f * trl);
            v(jE[0] + tx * 34f * trl, jE[1] + ty * 34f * trl, jE[2] + tz * 34f * trl);
            v(jS[0] + tx * 29f * trl, jS[1] + ty * 29f * trl, jS[2] + tz * 29f * trl);
            endPoly(44, 28, 15, -6f, 0, false);

            // প্রাইমারি (আঙুলের মতো লম্বা পালক)
            float splay = 0.75f + 0.55f * pGlide;
            for (int i = 0; i < 10; i++) {
                float u = i / 9f * 0.92f;
                float rx = lerp(jH[0], jW[0], u);
                float ry = lerp(jH[1], jW[1], u);
                float rz = lerp(jH[2], jW[2], u);
                float theta = lerp((5f + i * (58f / 9f)) * splay, 3f + i * 1.1f, fold);
                boolean ev = (i % 2) == 0;
                feather(rx, ry, rz, dH, theta, PL[i] * 0.97f * lk, 3.9f,
                        ev ? 58 : 66, ev ? 37 : 43, ev ? 19 : 22, -3f + 0.01f * i,
                        0.05f * sin(ph - 2.2f) * amp / 30f);
                if (i >= 2 && i <= 5) {
                    float fl = 0.6f + 0.4f * sin(t * 13f + i * 1.7f + sz);
                    int a = (int) (170f * fl * (fold < 0.5f ? 1f : 0f));
                    if (a > 0) addDisc(ftx, fty, ftz, 4.4f, (a << 24) | 0xFF7A18, -2f, 3);
                }
            }
            // সেকেন্ডারি
            for (int i = 0; i < 8; i++) {
                float u = i / 7f;
                float rx;
                float ry;
                float rz;
                float[] a;
                if (u < 0.5f) {
                    float w2 = u * 2f;
                    rx = lerp(jW[0], jE[0], w2);
                    ry = lerp(jW[1], jE[1], w2);
                    rz = lerp(jW[2], jE[2], w2);
                    a = dF;
                } else {
                    float w2 = (u - 0.5f) * 2f;
                    rx = lerp(jE[0], jS[0], w2);
                    ry = lerp(jE[1], jS[1], w2);
                    rz = lerp(jE[2], jS[2], w2);
                    a = dU;
                }
                boolean od = (i % 2) == 1;
                feather(rx, ry, rz, a, lerp(84f + i * 0.9f, 6f, fold), (27f - Math.abs(i - 3) * 0.6f) * lk, 4.6f,
                        od ? 58 : 66, od ? 37 : 43, od ? 19 : 22, -2f + 0.01f * i,
                        0.06f * sin(ph - 1.2f) * amp / 30f);
            }
            // কভার্ট (ছোট ওপরের পালক)
            for (int i = 0; i < 8; i++) {
                float u = i / 7f;
                float rx;
                float ry;
                float rz;
                float[] a;
                if (u < 0.5f) {
                    float w2 = u * 2f * 0.8f;
                    rx = lerp(jH[0], jW[0], w2);
                    ry = lerp(jH[1], jW[1], w2);
                    rz = lerp(jH[2], jW[2], w2);
                    a = dH;
                } else {
                    float w2 = (u - 0.5f) * 2f;
                    rx = lerp(jW[0], jS[0], w2);
                    ry = lerp(jW[1], jS[1], w2);
                    rz = lerp(jW[2], jS[2], w2);
                    a = u < 0.75f ? dF : dU;
                }
                feather(rx, ry + 0.8f, rz, a, lerp(78f, 8f, fold), 15f * lk, 4.2f, 86, 58, 32, -1f, 0.03f);
            }
            for (int i = 0; i < 6; i++) {
                float u = i / 5f;
                float rx = lerp(jW[0], jS[0], u);
                float ry = lerp(jW[1], jS[1], u);
                float rz = lerp(jW[2], jS[2], u);
                feather(rx, ry + 1.4f, rz, u < 0.5f ? dF : dU, lerp(70f, 10f, fold), 9f * lk, 3.8f, 98, 68, 38, -0.5f, 0f);
            }
        }

        static final float[] PX = {-27f, -20f, -10f, 0f, 9f, 15f, 19.5f, 21f, 24f, 28f, 31.5f, 33f};
        static final float[] PRY = {2.5f, 7f, 11.5f, 12.8f, 11.5f, 9.5f, 7.6f, 7f, 7.2f, 7.6f, 6.2f, 3.8f};
        static final float[] PRZ = {2.2f, 6f, 9.5f, 10.8f, 9.8f, 8.2f, 6.8f, 6.5f, 6.8f, 7.2f, 5.8f, 3.4f};
        final float[] rg = new float[12 * 10 * 3];
        final float[] bk = new float[4 * 6 * 3];

        void ringCol(int i, int[] out) {
            if (i <= 6) {
                out[0] = 58;
                out[1] = 37;
                out[2] = 19;
            } else if (i == 7) {
                out[0] = 190;
                out[1] = 175;
                out[2] = 150;
            } else {
                out[0] = 244;
                out[1] = 241;
                out[2] = 232;
            }
        }

        final int[] ca = new int[3];
        final int[] cb2 = new int[3];

        final float[] wl = new float[3];

        /** ওয়ার্ল্ড দিক -> ঈগলের নিজের দিকে। */
        void w2l(float dx, float dy, float dz) {
            wl[0] = bX[0] * dx + bX[1] * dy + bX[2] * dz;
            wl[1] = bY[0] * dx + bY[1] * dy + bY[2] * dz;
            wl[2] = bZ[0] * dx + bZ[1] * dy + bZ[2] * dz;
        }

        void buildEagle(float t) {
            float breathe = 1f + 0.02f * sin(t * 2.3f) * pFold;
            hCy = cos(pHy * 0.0174533f);
            hSy = sin(pHy * 0.0174533f);
            hCz = cos(pHp * 0.0174533f);
            hSz = sin(pHp * 0.0174533f);
            final int N = 8;
            for (int i = 0; i < 12; i++) {
                for (int j = 0; j < N; j++) {
                    float a = 6.2831853f * j / N;
                    float x = PX[i];
                    float y = 1.2f + PRY[i] * breathe * cos(a);
                    float z = PRZ[i] * breathe * sin(a);
                    if (x >= 19.5f) {
                        hx(x, y, z);
                        x = hox;
                        y = hoy;
                        z = hoz;
                    }
                    int o = (i * N + j) * 3;
                    rg[o] = x;
                    rg[o + 1] = y;
                    rg[o + 2] = z;
                }
            }
            for (int i = 0; i < 11; i++) {
                ringCol(i, ca);
                ringCol(i + 1, cb2);
                for (int j = 0; j < N; j++) {
                    int j2 = (j + 1) % N;
                    int o0 = (i * N + j) * 3;
                    int o1 = ((i + 1) * N + j) * 3;
                    int o2 = ((i + 1) * N + j2) * 3;
                    int o3 = (i * N + j2) * 3;
                    int cr = (ca[0] + cb2[0]) / 2;
                    int cg = (ca[1] + cb2[1]) / 2;
                    int cbb = (ca[2] + cb2[2]) / 2;
                    if ((j == 3 || j == 4) && cr < 150) {
                        cr = Math.min(255, (int) (cr * 1.12f));
                        cg = Math.min(255, (int) (cg * 1.12f));
                        cbb = Math.min(255, (int) (cbb * 1.12f));
                    }
                    startPoly();
                    v(rg[o0], rg[o0 + 1], rg[o0 + 2]);
                    v(rg[o1], rg[o1 + 1], rg[o1 + 2]);
                    v(rg[o2], rg[o2 + 1], rg[o2 + 2]);
                    v(rg[o3], rg[o3 + 1], rg[o3 + 2]);
                    endPoly(cr, cg, cbb, 0f, 1, false);
                }
            }
            // ঠোঁট
            final float[] bx = {31.2f, 35.2f, 38.4f, 40.2f};
            final float[] bcy = {1.4f, 1.8f, 0.9f, -0.6f};
            final float[] bry = {3.6f, 2.9f, 1.9f, 0.9f};
            final float[] brz = {3.1f, 2.3f, 1.3f, 0.5f};
            for (int i = 0; i < 4; i++) {
                for (int j = 0; j < 6; j++) {
                    float a = 6.2831853f * j / 6f;
                    hx(bx[i], bcy[i] + bry[i] * cos(a), brz[i] * sin(a));
                    int o = (i * 6 + j) * 3;
                    bk[o] = hox;
                    bk[o + 1] = hoy;
                    bk[o + 2] = hoz;
                }
            }
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 6; j++) {
                    int j2 = (j + 1) % 6;
                    int o0 = (i * 6 + j) * 3;
                    int o1 = ((i + 1) * 6 + j) * 3;
                    int o2 = ((i + 1) * 6 + j2) * 3;
                    int o3 = (i * 6 + j2) * 3;
                    startPoly();
                    v(bk[o0], bk[o0 + 1], bk[o0 + 2]);
                    v(bk[o1], bk[o1 + 1], bk[o1 + 2]);
                    v(bk[o2], bk[o2 + 1], bk[o2 + 2]);
                    v(bk[o3], bk[o3 + 1], bk[o3 + 2]);
                    endPoly(236, 182, 22, 0.6f, 1, false);
                }
            }
            hx(41.2f, -3f, 0f);
            float tipx = hox;
            float tipy = hoy;
            float tipz = hoz;
            for (int j = 0; j < 6; j++) {
                int j2 = (j + 1) % 6;
                int o0 = (3 * 6 + j) * 3;
                int o1 = (3 * 6 + j2) * 3;
                startPoly();
                v(bk[o0], bk[o0 + 1], bk[o0 + 2]);
                v(tipx, tipy, tipz);
                v(bk[o1], bk[o1 + 1], bk[o1 + 2]);
                endPoly(222, 160, 12, 0.6f, 1, false);
            }
            // চোখ + ভুরু
            for (int sg = -1; sg <= 1; sg += 2) {
                hx(29.2f, 3.8f, sg * 5.9f);
                float ex = hox;
                float ey = hoy;
                float ez = hoz;
                addDisc(ex, ey, ez, 1.9f, rgb(255, 214, 64), 1.5f, 2);
                addDisc(ex + 0.3f, ey, ez + sg * 0.4f, 1f, rgb(15, 8, 4), 1.6f, 2);
                hx(27.2f, 6f, sg * 5.4f);
                float bx0 = hox;
                float by0 = hoy;
                float bz0 = hoz;
                hx(31.4f, 5.2f, sg * 5.2f);
                addLine(bx0, by0, bz0, hox, hoy, hoz, 1.5f, rgb(230, 226, 214), 1.7f);
            }
            // লেজ
            for (int k = 0; k < 12; k++) {
                float psi = (k - 5.5f) * (5.2f + 4f * pTail) * (1f - 0.55f * pFold) * 0.0174533f;
                float dx = -cos(psi);
                float dy = -0.10f + 0.28f * pBrake;
                float dz = sin(psi);
                float dn = sqrt(dx * dx + dy * dy + dz * dz);
                dx /= dn;
                dy /= dn;
                dz /= dn;
                float rx = -24f;
                float ry = 1f;
                float rz = sin(psi) * 3f;
                float len = 40f + 3f * cos(psi * 3f);
                float wvx = -dz;
                float wvz = dx;
                float wn = sqrt(wvx * wvx + wvz * wvz);
                if (wn < 1e-6f) wn = 1f;
                wvx /= wn;
                wvz /= wn;
                float tx = rx + dx * len;
                float ty = ry + dy * len;
                float tz = rz + dz * len;
                float hw = 3.4f;
                startPoly();
                v(rx - wvx * hw * 0.8f, ry, rz - wvz * hw * 0.8f);
                v(tx - wvx * hw * 1.1f, ty, tz - wvz * hw * 1.1f);
                v(tx + dx * 1.5f, ty + dy * 1.5f, tz + dz * 1.5f);
                v(tx + wvx * hw * 1.1f, ty, tz + wvz * hw * 1.1f);
                v(rx + wvx * hw * 0.8f, ry, rz + wvz * hw * 0.8f);
                if (k == 0 || k == 11) endPoly(225, 222, 212, -0.4f, 0, true);
                else endPoly(240, 238, 230, -0.4f, 0, true);
            }
            // পা: উড়ার সময় পেছনে গুটানো, নামার সময় সোজা নিচে, বসলে ডাল জড়িয়ে ধরে
            final int yel = rgb(236, 182, 22);
            w2l(0f, -1f, 0f);
            float dnx = wl[0] * 20f;
            float dny = wl[1] * 20f;
            float dnz = wl[2] * 20f;
            float hxw = bX[0];
            float hzw = bX[2];
            float hnn = sqrt(hxw * hxw + hzw * hzw);
            if (hnn < 1e-4f) {
                hxw = 0f;
                hzw = 1f;
                hnn = 1f;
            }
            hxw /= hnn;
            hzw /= hnn;
            for (int sg = -1; sg <= 1; sg += 2) {
                float thx = 1f;
                float thy = -9f;
                float thz = sg * 4.2f;
                float fx = lerp(-15f, thx + dnx, pLegs);
                float fy = lerp(-8.5f, thy + dny, pLegs);
                float fz = lerp(sg * 3.6f, thz + dnz, pLegs);
                addLine(thx, thy, thz, fx, fy, fz, 3.4f, yel, 0.3f);
                addDisc(thx, thy - 1f, thz, 4.4f, rgb(86, 58, 32), 0.2f, 2);
                for (int kk = 0; kk < 4; kk++) {
                    float ox;
                    float oy;
                    float oz;
                    float bxx = kk == 0 ? 3.5f : (kk == 1 ? 4.6f : (kk == 2 ? 3.5f : -3.2f));
                    float bzz = PR_Z[kk] * sg;
                    if (kk < 3) {
                        ox = bxx * 0.7f;
                        oy = -3f;
                        oz = bzz * 0.9f;
                    } else {
                        ox = bxx;
                        oy = -2f;
                        oz = bzz;
                    }
                    // বসার সময়: সামনের ৩টা নখ ডালের উপর দিয়ে সামনে, ১টা পেছনে
                    float ang = (kk - 1) * 0.5f;
                    float wdx;
                    float wdz;
                    float wlen;
                    float wcurl;
                    if (kk < 3) {
                        wdx = hxw * cos(ang) - hzw * sin(ang);
                        wdz = hxw * sin(ang) + hzw * cos(ang);
                        wlen = 7.2f;
                        wcurl = -3.4f;
                    } else {
                        wdx = -hxw;
                        wdz = -hzw;
                        wlen = 5f;
                        wcurl = -2.4f;
                    }
                    w2l(wdx * wlen, wcurl, wdz * wlen);
                    float vx = lerp(ox, wl[0], pLegs);
                    float vy = lerp(oy, wl[1], pLegs);
                    float vz = lerp(oz, wl[2], pLegs);
                    addLine(fx, fy, fz, fx + vx, fy + vy, fz + vz, 1.7f, yel, 0.35f);
                    w2l(0f, -1.6f, 0f);
                    addLine(fx + vx, fy + vy, fz + vz, fx + vx * 1.15f + wl[0], fy + vy * 1.15f + wl[1],
                            fz + vz * 1.15f + wl[2], 1.2f, rgb(40, 28, 18), 0.36f);
                }
            }
            // ডানা (ডান ও বাম)
            buildWing(1f, t);
            buildWing(-1f, t);
        }

        // ---------------- আগুনের ছিটা (ডানার ডগা থেকে) ----------------
        static float rnd(float a, float b, float k1, float k2, float k3) {
            double vv = Math.sin(a * k1 + b * k2) * k3;
            return (float) (vv - Math.floor(vv));
        }

        final float[] sb = new float[3];
        final float[] sbX = new float[3];
        final float[] sbY = new float[3];
        final float[] sbZ = new float[3];

        void drawSparks(Canvas c, float t, float s) {
            float cX = camX;
            float cY = camY;
            for (int i = 0; i < 22; i++) {
                float cyc = t * 1.6f + i * 0.6180339f;
                float lap = (float) Math.floor(cyc);
                float ph = cyc - lap;
                float t0e = (lap - i * 0.6180339f) / 1.6f;
                if (t0e < 0.5f || t0e > 18.6f) continue;
                float e0 = emitAt(t0e);
                float r1 = rnd(lap, i, 12.9898f, 78.233f, 43758.5453f);
                if (r1 > e0) continue;
                float r2 = rnd(lap, i, 39.346f, 11.135f, 24634.6345f);
                float r3 = rnd(lap, i, 73.156f, 52.235f, 96314.4133f);
                float r4 = rnd(lap, i, 17.13f, 91.7f, 31415.926f);
                // ঐ সময়ের ঈগলের অবস্থা
                orient(t0e);
                float ox = pth[0];
                float oy = pth[1];
                float oz = pth[2];
                poseAt(t0e);
                float sz = r2 < 0.5f ? 1f : -1f;
                scl = SC;
                oX = ox;
                oY = oy;
                oZ = oz;
                joints(sz);
                int idx = 1 + (int) (r3 * 5f);
                float u = idx / 9f * 0.92f;
                float rx = lerp(jH[0], jW[0], u);
                float ry = lerp(jH[1], jW[1], u);
                float rz = lerp(jH[2], jW[2], u);
                float theta = (5f + idx * (58f / 9f)) * (0.75f + 0.55f * pGlide);
                fdir(dH, theta, 0f, false, null);
                wxf(rx + fdx * PL[idx] * 0.97f, ry + fdy * PL[idx] * 0.97f, rz + fdz * PL[idx] * 0.97f);
                float sx0 = wx;
                float sy0 = wy;
                float sz0 = wz;
                // বেগ: বাইরের দিকে + এলোমেলো + একটু নিচে
                float outx = bZ[0] * sz;
                float outy = bZ[1] * sz;
                float outz = bZ[2] * sz;
                float vx = outx * 22f + (r4 - 0.5f) * 40f;
                float vy = outy * 22f + (r1 / (e0 + 0.001f) - 0.5f) * 30f + 6f;
                float vz = outz * 22f + (r2 * 2f - 1f) * 30f;
                float age = ph * 1.2f;
                float px = sx0 + vx * age;
                float py = sy0 + vy * age - 0.5f * 38f * age * age;
                float pz = sz0 + vz * age;
                float age2 = Math.max(0f, age - 0.07f);
                float qx = sx0 + vx * age2;
                float qy = sy0 + vy * age2 - 0.5f * 38f * age2 * age2;
                float qz = sz0 + vz * age2;
                float py2 = py * CA - pz * SA;
                float pz2 = pz * CA + py * SA;
                float qy2 = qy * CA - qz * SA;
                float qz2 = qz * CA + qy * SA;
                float k = DC / (DC - pz2);
                float k2 = DC / (DC - qz2);
                float scx = cX + px * k * camS;
                float scy = cY - py2 * k * camS;
                float qcx = cX + qx * k2 * camS;
                float qcy = cY - qy2 * k2 * camS;
                float fa = (1f - ph) * (1f - ph * 0.3f);
                int colr = ph < 0.35f ? 0xFFFFE082 : (ph < 0.7f ? 0xFFFF9A2E : 0xFFFF3D2E);
                pt.setShader(null);
                pt.setStyle(Paint.Style.STROKE);
                pt.setStrokeCap(Paint.Cap.ROUND);
                pt.setStrokeWidth((1.4f + 1.1f * (1f - ph)) * k * camS * 0.9f);
                pt.setColor(colr);
                pt.setAlpha(al(230f * fa));
                c.drawLine(qcx, qcy, scx, scy, pt);
                pt.setStyle(Paint.Style.FILL);
                pt.setAlpha(al(90f * fa));
                c.drawCircle(scx, scy, (2.2f + 1.6f * (1f - ph)) * k * camS * 0.9f, pt);
                pt.setStrokeCap(Paint.Cap.BUTT);
            }
        }

        // ---------------- আইটেম আঁকা ----------------
        RadialGradient fireO;

        void drawItems(Canvas c) {
            for (int i = 0; i < nI; i++) ord[i] = i;
            for (int i = 1; i < nI; i++) {
                int key = ord[i];
                float kd = idep[key];
                int j = i - 1;
                while (j >= 0 && idep[ord[j]] > kd) {
                    ord[j + 1] = ord[j];
                    j--;
                }
                ord[j + 1] = key;
            }
            for (int q = 0; q < nI; q++) {
                int i = ord[q];
                int b = ibeg[i];
                int cnt = icnt[i];
                int col = icol[i];
                switch (ikind[i]) {
                    case 0:
                        path.reset();
                        path.moveTo(ivx[b], ivy[b]);
                        for (int k = 1; k < cnt; k++) path.lineTo(ivx[b + k], ivy[b + k]);
                        path.close();
                        pf.setShader(null);
                        pf.setStyle(Paint.Style.FILL);
                        pf.setColor(col);
                        c.drawPath(path, pf);
                        if (iw[i] > 0f) {
                            pf.setStyle(Paint.Style.STROKE);
                            pf.setStrokeWidth(Math.max(0.6f, dp(0.45f)));
                            pf.setColor(0xFF000000 | ((((col >> 16) & 255) * 5 / 10) << 16)
                                    | ((((col >> 8) & 255) * 5 / 10) << 8) | (((col) & 255) * 5 / 10));
                            c.drawPath(path, pf);
                        }
                        break;
                    case 1:
                        pf.setShader(null);
                        pf.setStyle(Paint.Style.STROKE);
                        pf.setStrokeCap(Paint.Cap.ROUND);
                        pf.setStrokeWidth(Math.max(0.8f, iw[i]));
                        pf.setColor(col);
                        c.drawLine(ivx[b], ivy[b], ivx[b + 1], ivy[b + 1], pf);
                        pf.setStrokeCap(Paint.Cap.BUTT);
                        break;
                    case 2:
                        pf.setShader(null);
                        pf.setStyle(Paint.Style.FILL);
                        pf.setColor(col);
                        c.drawCircle(ivx[b], ivy[b], Math.max(0.6f, iw[i]), pf);
                        break;
                    default:
                        if (fireO != null) {
                            c.save();
                            c.translate(ivx[b], ivy[b]);
                            c.scale(iw[i], iw[i]);
                            pf.setStyle(Paint.Style.FILL);
                            pf.setShader(fireO);
                            pf.setAlpha((col >>> 24) & 255);
                            c.drawCircle(0f, 0f, 1f, pf);
                            c.restore();
                        }
                        break;
                }
            }
        }

        void drawEagle(Canvas c, float t, float s, float cx, float cy) {
            if (t > 19.2f) return;
            orient(t);
            oX = pth[0];
            oY = pth[1];
            oZ = pth[2];
            scl = SC;
            camX = cx;
            camY = cy;
            camS = s;
            poseAt(t);
            nI = 0;
            nV = 0;
            buildEagle(t);
            drawItems(c);
            drawSparks(c, t, s);
        }

        // ---------------- দৃশ্যের জ্যামিতি ----------------
        static final int[] RC_D = {0xFF701C2E, 0xFF4A1222, 0xFF260A14};
        static final int[] RC_L = {0xFFE89696, 0xFFCE707A, 0xFF964252};
        static final int[] RH_D = {0x96FF785A, 0x6EFF6E50, 0x5AFF6446};
        static final int[] RH_L = {0xAAFFFFFF, 0x96FFF0F0, 0x82FFE6E6};

        final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);
        Bitmap bmSky;
        Bitmap bmBack;
        Bitmap bmFront;
        boolean bmOk;
        int bmKey;

        float tri(float z) {
            z = z - (float) Math.floor(z);
            return Math.abs(z - 0.5f) * 2f;
        }

        void ridge(int idx, float w, float h, float s, float cy, float base, float amp, float f, float ph, float peakx) {
            Path fp = ridgeFill[idx];
            Path tp = ridgeTop[idx];
            fp.reset();
            tp.reset();
            fp.moveTo(0f, h);
            boolean first = true;
            for (float xx = 0f; xx <= w / s + 8f; xx += 3f) {
                float u = xx * s / w;
                float y = base - amp * (0.62f * tri(u * f + ph) + 0.28f * tri(u * f * 2.3f + ph * 1.7f)
                        + 0.10f * tri(u * f * 5.1f + ph * 0.3f));
                if (peakx > 0f) {
                    float dz = (xx - peakx) / 26f;
                    y -= 40f * (float) Math.exp(-dz * dz);
                }
                float sy = cy + (y - 95f) * s;
                fp.lineTo(xx * s, sy);
                if (first) {
                    tp.moveTo(xx * s, sy);
                    first = false;
                } else {
                    tp.lineTo(xx * s, sy);
                }
            }
            fp.lineTo(w, h);
            fp.close();
        }

        void buildGeo(float w, float h, float s, float cx, float cy) {
            geoW = (int) w;
            geoH = (int) h;
            for (int i = 0; i < 3; i++) {
                if (ridgeFill[i] == null) {
                    ridgeFill[i] = new Path();
                    ridgeTop[i] = new Path();
                }
            }
            ridge(0, w, h, s, cy, 138f, 50f, 1.6f, 0.1f, -1f);
            ridge(1, w, h, s, cy, 152f, 56f, 1.1f, 0.55f, -1f);
            ridge(2, w, h, s, cy, 168f, 58f, 0.8f, 0.2f, 76f);
            // গোল পাথুরে টিলা
            rockP.reset();
            rockP.moveTo(cx + 92f * s, h);
            rockP.lineTo(cx + 92f * s, cy + 70f * s);
            rockP.quadTo(cx + 100f * s, cy + 52f * s, cx + 120f * s, cy + 52f * s);
            rockP.quadTo(cx + 142f * s, cy + 50f * s, cx + 152f * s, cy + 60f * s);
            rockP.lineTo(w, cy + 64f * s);
            rockP.lineTo(w, h);
            rockP.close();
            // কাণ্ড
            trunkP.reset();
            trunkP.moveTo(cx + 110f * s, cy + 62f * s);
            trunkP.lineTo(cx + 128f * s, cy + 62f * s);
            trunkP.lineTo(cx + 124f * s, cy + 8f * s);
            trunkP.lineTo(cx + 122f * s, cy - 16f * s);
            trunkP.lineTo(cx + 114f * s, cy - 36f * s);
            trunkP.lineTo(cx + 107f * s, cy - 38f * s);
            trunkP.lineTo(cx + 112f * s, cy - 12f * s);
            trunkP.lineTo(cx + 112f * s, cy + 14f * s);
            trunkP.close();
            // মূল ডাল (উপরটা সমান, এখানে ঈগল বসে: x=68, y=0)
            branchP.reset();
            branchP.moveTo(cx + 120f * s, cy - 8f * s);
            branchP.lineTo(cx + 94f * s, cy - 1.2f * s);
            branchP.lineTo(cx + 70f * s, cy);
            branchP.lineTo(cx + 34f * s, cy + 0.4f * s);
            branchP.lineTo(cx + 29f * s, cy + 3.6f * s);
            branchP.lineTo(cx + 34f * s, cy + 7f * s);
            branchP.lineTo(cx + 70f * s, cy + 8f * s);
            branchP.lineTo(cx + 100f * s, cy + 9f * s);
            branchP.lineTo(cx + 120f * s, cy + 6f * s);
            branchP.close();
            hiP.reset();
            hiP.moveTo(cx + 118f * s, cy - 7f * s);
            hiP.lineTo(cx + 94f * s, cy - 1f * s);
            hiP.lineTo(cx + 70f * s, cy + 0.2f * s);
            hiP.lineTo(cx + 36f * s, cy + 0.6f * s);
            twigP.reset();
            twigP.moveTo(cx + 90f * s, cy);
            twigP.lineTo(cx + 84f * s, cy - 14f * s);
            twigP.lineTo(cx + 80f * s, cy - 22f * s);
            twigP.moveTo(cx + 106f * s, cy - 4f * s);
            twigP.lineTo(cx + 103f * s, cy - 24f * s);
            twigP.lineTo(cx + 107f * s, cy - 34f * s);
            twigP.moveTo(cx + 118f * s, cy - 30f * s);
            twigP.lineTo(cx + 135f * s, cy - 44f * s);
            twigP.lineTo(cx + 146f * s, cy - 48f * s);
            twigP.moveTo(cx + 34f * s, cy + 4f * s);
            twigP.lineTo(cx + 26f * s, cy + 12f * s);
            fireO = new RadialGradient(0, 0, 1f, new int[]{0xFFFFD08A, 0xFFFF7A18, 0x00E65100},
                    new float[]{0f, 0.4f, 1f}, Shader.TileMode.CLAMP);
        }

        void freeBm() {
            try {
                if (bmSky != null) bmSky.recycle();
                if (bmBack != null) bmBack.recycle();
                if (bmFront != null) bmFront.recycle();
            } catch (Throwable t) {
                // ignore
            }
            bmSky = null;
            bmBack = null;
            bmFront = null;
            bmOk = false;
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            freeBm();
        }

        /** layer 0 = আকাশ, 1 = পেছনের পাহাড়, 2 = সামনের পাহাড় + পাথর + গাছ। */
        void drawStatic(Canvas c, int layer, float w, float h, float s) {
            boolean dk = p.dark;
            bp.setShader(null);
            if (layer == 0) {
                bp.setStyle(Paint.Style.FILL);
                bp.setShader(skyG);
                bp.setAlpha(255);
                c.drawRect(0, 0, w, h, bp);
                bp.setShader(null);
                return;
            }
            int[] rc = dk ? RC_D : RC_L;
            int[] rh = dk ? RH_D : RH_L;
            if (layer == 1) {
                for (int i = 0; i < 2; i++) {
                    bp.setStyle(Paint.Style.FILL);
                    bp.setColor(rc[i]);
                    c.drawPath(ridgeFill[i], bp);
                    bp.setStyle(Paint.Style.STROKE);
                    bp.setStrokeWidth(1.4f * s);
                    bp.setColor(rh[i]);
                    c.drawPath(ridgeTop[i], bp);
                }
                return;
            }
            bp.setStyle(Paint.Style.FILL);
            bp.setColor(rc[2]);
            c.drawPath(ridgeFill[2], bp);
            bp.setStyle(Paint.Style.STROKE);
            bp.setStrokeWidth(1.4f * s);
            bp.setColor(rh[2]);
            c.drawPath(ridgeTop[2], bp);
            bp.setStyle(Paint.Style.FILL);
            bp.setColor(dk ? 0xFF1A080E : 0xFF7A3846);
            c.drawPath(rockP, bp);
            bp.setColor(dk ? 0xFF28101A : 0xFF602E30);
            c.drawPath(trunkP, bp);
            c.drawPath(branchP, bp);
            bp.setStyle(Paint.Style.STROKE);
            bp.setStrokeCap(Paint.Cap.ROUND);
            bp.setStrokeWidth(3.2f * s);
            c.drawPath(twigP, bp);
            bp.setStrokeWidth(1.4f * s);
            bp.setColor(dk ? 0xC8783228 : 0xC8AA645A);
            c.drawPath(hiP, bp);
            bp.setStrokeCap(Paint.Cap.BUTT);
            bp.setStyle(Paint.Style.FILL);
        }

        void ensureStatic(float w, float h, float s, float cx, float cy) {
            int key = p.dark ? 1 : 2;
            if (geoW == (int) w && geoH == (int) h && bmKey == key && skyG != null) return;
            buildGeo(w, h, s, cx, cy);
            bmKey = key;
            if (p.dark) {
                skyG = new LinearGradient(0, 0, 0, h,
                        new int[]{0xFF18060E, 0xFF601022, 0xFFD6461E, 0xFFFF9628},
                        new float[]{0f, 0.45f, 0.72f, 1f}, Shader.TileMode.CLAMP);
            } else {
                skyG = new LinearGradient(0, 0, 0, h,
                        new int[]{0xFFFFD6D2, 0xFFFFB0A0, 0xFFFFD0AA, 0xFFFFE8BE},
                        new float[]{0f, 0.5f, 0.78f, 1f}, Shader.TileMode.CLAMP);
            }
            fadeG = new LinearGradient(0, h * 0.84f, 0, h, 0x00000000, p.cardTop, Shader.TileMode.CLAMP);
            freeBm();
            try {
                bmSky = Bitmap.createBitmap((int) w, (int) h, Bitmap.Config.ARGB_8888);
                bmBack = Bitmap.createBitmap((int) w, (int) h, Bitmap.Config.ARGB_8888);
                bmFront = Bitmap.createBitmap((int) w, (int) h, Bitmap.Config.ARGB_8888);
                drawStatic(new Canvas(bmSky), 0, w, h, s);
                drawStatic(new Canvas(bmBack), 1, w, h, s);
                drawStatic(new Canvas(bmFront), 2, w, h, s);
                bmOk = true;
            } catch (Throwable t) {
                freeBm();
            }
        }

        void layer(Canvas c, int layer, float w, float h, float s) {
            if (bmOk) {
                Bitmap b = layer == 0 ? bmSky : (layer == 1 ? bmBack : bmFront);
                bp.setShader(null);
                bp.setStyle(Paint.Style.FILL);
                bp.setAlpha(255);
                c.drawBitmap(b, 0f, 0f, bp);
            } else {
                drawStatic(c, layer, w, h, s);
            }
        }

        void drawLeaves(Canvas c, float t, float s, float cx, float cy) {
            boolean dk = p.dark;
            pt.setShader(null);
            pt.setStyle(Paint.Style.FILL);
            for (int i = 0; i < lfx.length; i++) {
                float sw = sin(t * 1.6f + i) * 2.2f;
                float x = cx + (lfx[i] + sw) * s;
                float y = cy - lfy[i] * s;
                float r = lfr[i] * s;
                int col;
                if (dk) col = (i % 3 != 0) ? 0xE6D63034 : 0xE6FF7828;
                else col = (i % 3 != 0) ? 0xEBDE4646 : 0xEBFF9646;
                pt.setColor(col);
                rf.set(x - r, y - r * 0.7f, x + r, y + r * 0.7f);
                c.drawOval(rf, pt);
            }
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float s = Math.min(w / 300f, h / 190f);
            float cx = w / 2f;
            float cy = h / 2f;
            float t = ((SystemClock.uptimeMillis() - t0) / 1000f) % PERIOD;
            boolean dk = p.dark;
            ensureStatic(w, h, s, cx, cy);
            layer(c, 0, w, h, s);

            // সূর্য + ঘুরন্ত রশ্মি
            float sxn = cx + 32f * s;
            float syn = cy + 28f * s;
            float pulse = 1f + 0.03f * sin(t * 1.5f);
            pt.setShader(null);
            pt.setStyle(Paint.Style.STROKE);
            pt.setStrokeCap(Paint.Cap.BUTT);
            pt.setStrokeWidth(6f * s);
            pt.setColor(dk ? 0xFFFFB45A : 0xFFFFFFFF);
            pt.setAlpha(dk ? 30 : 70);
            for (int i = 0; i < 12; i++) {
                float a = t * 0.12f + i * 0.5236f;
                c.drawLine(sxn + cos(a) * 26f * s, syn + sin(a) * 26f * s,
                        sxn + cos(a) * (70f + 12f * sin(t * 1.2f + i)) * s, syn + sin(a) * (70f + 12f * sin(t * 1.2f + i)) * s, pt);
            }
            pt.setStyle(Paint.Style.FILL);
            pt.setColor(dk ? 0xFFFFAA3C : 0xFFFFE6BE);
            pt.setAlpha(30);
            c.drawCircle(sxn, syn, 60f * s * pulse, pt);
            pt.setAlpha(50);
            c.drawCircle(sxn, syn, 44f * s * pulse, pt);
            pt.setAlpha(90);
            c.drawCircle(sxn, syn, 30f * s * pulse, pt);
            pt.setColor(dk ? 0xFFFFECAA : 0xFFFFFAE6);
            c.drawCircle(sxn, syn, 20f * s, pt);

            // তারা + উল্কা (ডার্ক থিমে)
            if (dk) {
                for (int i = 0; i < stx.length; i++) {
                    float tw = 0.5f + 0.5f * sin(t * (1f + (i % 5) * 0.4f) + i);
                    pt.setColor(0xFFFFFFFF);
                    pt.setAlpha(al(70f + 150f * tw));
                    c.drawCircle(stx[i] * w, sty[i] * h, 1.3f * s * (0.7f + 0.5f * tw), pt);
                }
                float ph = (t % 7f) / 7f;
                if (ph < 0.1f) {
                    float u = ph / 0.1f;
                    float x = lerp(w * 0.18f, w * 0.55f, u);
                    float y = lerp(h * 0.05f, h * 0.22f, u);
                    pt.setStyle(Paint.Style.STROKE);
                    pt.setStrokeCap(Paint.Cap.ROUND);
                    pt.setStrokeWidth(1.6f * s);
                    pt.setColor(0xFFFFFFFF);
                    pt.setAlpha(al(255f * sin(u * 3.14159f)));
                    c.drawLine(x - 30f * s * 0.88f, y - 30f * s * 0.47f, x, y, pt);
                    pt.setStrokeCap(Paint.Cap.BUTT);
                    pt.setStyle(Paint.Style.FILL);
                }
            }
            // মেঘ
            pt.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 3; i++) {
                float cxm = ((i * 130f + t * (6f + i * 3f)) % (w / s + 120f)) - 60f;
                float cym = 40f + i * 22f + 6f * sin(t * 0.4f + i);
                pt.setColor(dk ? 0xFFFFA896 : 0xFFFFFFFF);
                pt.setAlpha(dk ? 34 : 120);
                for (int k = 0; k < 3; k++) {
                    float rr = (12f - k * 2f) * s;
                    rf.set((cxm + k * 14f) * s - rr * 1.8f, cym * s - rr, (cxm + k * 14f) * s + rr * 1.8f, cym * s + rr);
                    c.drawOval(rf, pt);
                }
            }

            layer(c, 1, w, h, s);
            if (t < 2.6f) drawEagle(c, t, s, cx, cy);
            layer(c, 2, w, h, s);
            drawLeaves(c, t, s, cx, cy);
            if (t >= 2.6f) drawEagle(c, t, s, cx, cy);

            // নিচে কার্ডের সাথে মিশে যাওয়া
            pt.setShader(fadeG);
            pt.setAlpha(255);
            pt.setStyle(Paint.Style.FILL);
            c.drawRect(0, h * 0.84f, w, h, pt);
            pt.setShader(null);
            postInvalidateOnAnimation();
        }
    }

    // ============================================================
    //  3D বাটন (প্রাইমারি লাল / সফট সেকেন্ডারি)
    // ============================================================
    static final class Btn extends View {
        final Pal p;
        final boolean primary;
        final String text;
        final long t0 = SystemClock.uptimeMillis();
        final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rf = new RectF();
        final RectF rs = new RectF();
        final Path clip = new Path();
        final Matrix m = new Matrix();
        LinearGradient bodyG;
        LinearGradient glossG;
        LinearGradient rimG;
        LinearGradient shineG;
        LinearGradient softG;
        int gk;
        float press;
        float target;

        Btn(Context c, Pal p, boolean primary, String text) {
            super(c);
            this.p = p;
            this.primary = primary;
            this.text = text;
            setClickable(true);
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            gk = 0;
        }

        void build() {
            float w = getWidth();
            float h = getHeight();
            float pad = dp(6);
            rf.set(pad, pad, w - pad, h - pad - dp(3));
            bodyG = new LinearGradient(0, rf.top, 0, rf.bottom, p.accentHi, p.accentLo, Shader.TileMode.CLAMP);
            glossG = new LinearGradient(0, rf.top, 0, rf.centerY(), 0x66FFFFFF, 0x06FFFFFF, Shader.TileMode.CLAMP);
            rimG = new LinearGradient(0, rf.top, 0, rf.bottom,
                    new int[]{0x88FFFFFF, 0x00FFFFFF, 0x00000000, 0x66000000},
                    new float[]{0f, 0.3f, 0.7f, 1f}, Shader.TileMode.CLAMP);
            shineG = new LinearGradient(0, 0, dp(70), 0,
                    new int[]{0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
            softG = new LinearGradient(0, rf.top, 0, rf.bottom, p.softTop, p.softBot, Shader.TileMode.CLAMP);
            gk = p.dark ? 1 : 2;
        }

        @Override
        protected void onDraw(Canvas c) {
            if (getWidth() <= 0) return;
            if (gk != (p.dark ? 1 : 2)) build();
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            press += (target - press) * 0.25f;
            float rr = dp(14);
            float br = 0.5f + 0.5f * sin(t * 2.6f + (primary ? 0f : 1.5f));
            float dy = press * dp(2.5f);
            c.save();
            float bs = primary ? 1f + 0.014f * sin(t * 2.2f) : 1f;
            c.scale(bs, bs, getWidth() / 2f, getHeight() / 2f);

            // নিচের নরম ছায়া (3D উঁচু ভাব)
            pt.setShader(null);
            pt.setStyle(Paint.Style.FILL);
            for (int i = 3; i >= 1; i--) {
                float grow = i * dp(1.8f) * (1f - press * 0.6f);
                rs.set(rf.left - grow + dp(1), rf.top + dp(4) - grow * 0.2f + dy, rf.right + grow - dp(1), rf.bottom + dp(4.5f) + grow * 0.6f);
                if (primary) pt.setColor(p.dark ? 0xFF000000 : 0xFF7A1010);
                else pt.setColor(p.edgeDark & 0x00FFFFFF);
                pt.setAlpha(primary ? 34 / i + 8 : 40 / i);
                c.drawRoundRect(rs, rr + grow, rr + grow, pt);
            }
            if (!primary) {
                // সফট: উপরে-বাঁয়ে আলো
                rs.set(rf.left - dp(1.6f), rf.top - dp(1.6f) + dy, rf.right - dp(1.6f), rf.bottom - dp(1.6f) + dy);
                pt.setColor(p.edgeLight & 0x00FFFFFF);
                pt.setAlpha(p.dark ? 40 : 200);
                c.drawRoundRect(rs, rr, rr, pt);
            }

            rs.set(rf.left, rf.top + dy, rf.right, rf.bottom + dy);
            // গ্লো
            pt.setStyle(Paint.Style.STROKE);
            pt.setColor(0xFFFF3D4F);
            for (int i = 3; i >= 1; i--) {
                pt.setStrokeWidth(i * dp(1.5f));
                pt.setAlpha(al((primary ? 92f : 50f) * (0.5f + 0.5f * br) / i));
                c.drawRoundRect(rs, rr, rr, pt);
            }
            pt.setStyle(Paint.Style.FILL);
            pt.setShader(primary ? bodyG : softG);
            pt.setAlpha(255);
            c.save();
            c.translate(0f, 0f);
            c.drawRoundRect(rs, rr, rr, pt);
            c.restore();

            if (primary) {
                // গ্লস (উপরের অর্ধেক)
                clip.reset();
                clip.addRoundRect(rs, rr, rr, Path.Direction.CW);
                c.save();
                c.clipPath(clip);
                pt.setShader(glossG);
                c.drawRect(rs.left, rs.top, rs.right, rs.centerY(), pt);
                // চকচকে ফিতা
                float cyc = (t % 2.8f) / 1.6f;
                if (cyc < 1f) {
                    float e = cyc * cyc * (3f - 2f * cyc);
                    float x = rs.left - dp(70) + (rs.width() + dp(140)) * e;
                    m.setSkew(-0.4f, 0f, 0f, rs.centerY());
                    m.postTranslate(x, 0f);
                    shineG.setLocalMatrix(m);
                    pt.setShader(shineG);
                    c.drawRect(rs, pt);
                }
                c.restore();
            }
            // কিনারার আলো-ছায়া
            pt.setShader(rimG);
            pt.setStyle(Paint.Style.STROKE);
            pt.setStrokeWidth(dp(1.3f));
            pt.setAlpha(primary ? 255 : 150);
            c.drawRoundRect(rs, rr, rr, pt);
            if (!primary) {
                pt.setShader(null);
                pt.setColor(p.accent);
                pt.setAlpha(120);
                pt.setStrokeWidth(dp(1.1f));
                c.drawRoundRect(rs, rr, rr, pt);
            }

            // লেখা (ছায়াসহ)
            pt.setShader(null);
            pt.setStyle(Paint.Style.FILL);
            pt.setTypeface(Typeface.DEFAULT_BOLD);
            pt.setTextAlign(Paint.Align.CENTER);
            float ts = sp(15);
            pt.setTextSize(ts);
            while (pt.measureText(text) > rs.width() - dp(20) && ts > sp(9)) {
                ts -= sp(0.5f);
                pt.setTextSize(ts);
            }
            float ty = rs.centerY() - (pt.descent() + pt.ascent()) / 2f;
            if (primary) {
                pt.setColor(0xFF7A0010);
                pt.setAlpha(150);
                c.drawText(text, rs.centerX(), ty + dp(1.4f), pt);
                pt.setColor(0xFFFFFFFF);
            } else {
                pt.setColor(p.dark ? 0xFF000000 : 0xFFFFFFFF);
                pt.setAlpha(p.dark ? 120 : 200);
                c.drawText(text, rs.centerX(), ty + dp(1f), pt);
                pt.setColor(p.accent);
            }
            pt.setAlpha(255);
            c.drawText(text, rs.centerX(), ty, pt);
            c.restore();
            postInvalidateOnAnimation();
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    target = 1f;
                    return true;
                case MotionEvent.ACTION_UP:
                    target = 0f;
                    if (e.getX() >= 0 && e.getX() <= getWidth() && e.getY() >= 0 && e.getY() <= getHeight()) {
                        performClick();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    target = 0f;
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
    //  বুলেট পয়েন্টের 3D রত্ন (জ্বলে-নেভে)
    // ============================================================
    static final class Gem extends View {
        final Pal p;
        final float ph;
        final long t0 = SystemClock.uptimeMillis();
        final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        RadialGradient g;

        Gem(Context c, Pal p, float ph) {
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
            float r = dp(4.6f);
            pt.setStyle(Paint.Style.FILL);
            pt.setShader(null);
            pt.setColor(0xFFFF3D4F);
            pt.setAlpha(al(80f * pulse));
            c.drawCircle(cx, cy, r + dp(2.6f) * (0.4f + 0.6f * pulse), pt);
            if (g == null) {
                g = new RadialGradient(-r * 0.35f, -r * 0.4f, r * 1.5f,
                        new int[]{0xFFFFD0D4, 0xFFFF4D5E, 0xFF9E0016},
                        new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
            }
            c.save();
            c.translate(cx, cy);
            pt.setShader(g);
            pt.setAlpha(255);
            c.drawCircle(0f, 0f, r, pt);
            c.restore();
            pt.setShader(null);
            pt.setColor(0xFFFFFFFF);
            pt.setAlpha(al(110f + 140f * pulse));
            c.drawCircle(cx - r * 0.35f, cy - r * 0.4f, r * 0.22f, pt);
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
            pt.setColor(0xFFFF3D4F);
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
            pt.setColor(0xFFFF5A68);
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
                g = new LinearGradient(0, 0, w, 0, 0xFFFF7A86, 0xFFC70F24, Shader.TileMode.CLAMP);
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
    //  গ্লাস টাইমার স্ক্রিন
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
            float rr = dp(20);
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
            pt.setColor(0xFFFF3D4F);
            pt.setAlpha(al(26f + 34f * br));
            c.drawRoundRect(rf, rr, rr, pt);
            pt.setStrokeWidth(dp(1.2f));
            pt.setColor(p.glassBorder);
            c.drawRoundRect(rf, rr, rr, pt);
            postInvalidateOnAnimation();
        }
    }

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
    //  শিরোনাম: ওপর দিয়ে আলো বয়ে যায়
    // ============================================================
    static final class ShineText extends TextView {
        final Pal p;
        final long t0 = SystemClock.uptimeMillis();
        final Matrix m = new Matrix();
        LinearGradient g;
        int gw;
        int gk;

        ShineText(Context c, Pal p) {
            super(c);
            this.p = p;
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth();
            if (w > 0) {
                int key = p.dark ? 1 : 2;
                if (g == null || gw != (int) w || gk != key) {
                    gw = (int) w;
                    gk = key;
                    int hi = p.dark ? 0xFFFF8A94 : 0xFFE53935;
                    g = new LinearGradient(0, 0, dp(110), 0, new int[]{p.title, hi, p.title},
                            new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
                }
                float prog = (((SystemClock.uptimeMillis() - t0) / 1000f) % 3.8f) / 3.8f;
                m.setTranslate(-dp(110) + (w + dp(220)) * prog, 0f);
                g.setLocalMatrix(m);
                getPaint().setShader(g);
            }
            super.onDraw(c);
            postInvalidateOnAnimation();
        }
    }

    // ============================================================
    //  ব্যাজ (3D লাল ট্যাগ, চকচকে)
    // ============================================================
    static final class BadgeView extends View {
        final Pal p;
        final String text;
        final long t0 = SystemClock.uptimeMillis();
        final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rf = new RectF();
        final RectF rs = new RectF();
        final Matrix m = new Matrix();
        final Path clip = new Path();
        LinearGradient body;
        LinearGradient gloss;
        LinearGradient shine;
        int gw;
        int gk;

        BadgeView(Context c, Pal p, String text) {
            super(c);
            this.p = p;
            this.text = text;
        }

        static float prefW(String text) {
            Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
            q.setTypeface(Typeface.DEFAULT_BOLD);
            q.setTextSize(sp(10.5f));
            q.setLetterSpacing(0.14f);
            return q.measureText(text) + dp(40);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0) return;
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            float br = 0.5f + 0.5f * sin(t * 2.4f);
            float pad = dp(5);
            rf.set(pad, pad, w - pad, h - pad);
            float rr = rf.height() / 2f;
            int key = p.dark ? 1 : 2;
            if (body == null || gw != (int) h || gk != key) {
                gw = (int) h;
                gk = key;
                body = new LinearGradient(0, rf.top, 0, rf.bottom, p.accentHi, p.accentLo, Shader.TileMode.CLAMP);
                gloss = new LinearGradient(0, rf.top, 0, rf.centerY(), 0x77FFFFFF, 0x08FFFFFF, Shader.TileMode.CLAMP);
                shine = new LinearGradient(0, 0, dp(40), 0,
                        new int[]{0x00FFFFFF, 0xAAFFFFFF, 0x00FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
            }
            pt.setShader(null);
            pt.setStyle(Paint.Style.STROKE);
            pt.setColor(0xFFFF3D4F);
            for (int i = 3; i >= 1; i--) {
                pt.setStrokeWidth(i * dp(1.6f));
                pt.setAlpha(al(100f * (0.5f + 0.5f * br) / i));
                c.drawRoundRect(rf, rr, rr, pt);
            }
            pt.setStyle(Paint.Style.FILL);
            pt.setShader(body);
            pt.setAlpha(255);
            c.drawRoundRect(rf, rr, rr, pt);
            clip.reset();
            clip.addRoundRect(rf, rr, rr, Path.Direction.CW);
            c.save();
            c.clipPath(clip);
            pt.setShader(gloss);
            c.drawRect(rf.left, rf.top, rf.right, rf.centerY(), pt);
            float prog = (t % 2.6f) / 1.5f;
            if (prog < 1f) {
                m.setSkew(-0.4f, 0f, 0f, rf.centerY());
                m.postTranslate(rf.left - dp(40) + (rf.width() + dp(80)) * prog, 0f);
                shine.setLocalMatrix(m);
                pt.setShader(shine);
                c.drawRect(rf, pt);
            }
            c.restore();
            pt.setShader(null);
            pt.setStyle(Paint.Style.STROKE);
            pt.setStrokeWidth(dp(1f));
            pt.setColor(0xFFFFFFFF);
            pt.setAlpha(120);
            c.drawRoundRect(rf, rr, rr, pt);
            pt.setStyle(Paint.Style.FILL);
            pt.setTypeface(Typeface.DEFAULT_BOLD);
            pt.setTextAlign(Paint.Align.CENTER);
            pt.setTextSize(sp(10.5f));
            pt.setLetterSpacing(0.14f);
            float ty = rf.centerY() - (pt.descent() + pt.ascent()) / 2f;
            pt.setColor(0xFF7A0010);
            pt.setAlpha(150);
            c.drawText(text, rf.centerX(), ty + dp(1f), pt);
            pt.setColor(0xFFFFFFFF);
            pt.setAlpha(255);
            c.drawText(text, rf.centerX(), ty, pt);
            pt.setLetterSpacing(0f);
            postInvalidateOnAnimation();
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
        final Scene scene;

        final List<View> intro = new ArrayList<View>();
        final List<View> gKids = new ArrayList<View>();
        final List<TextView> bulletTvs = new ArrayList<TextView>();
        final List<TextView> chips = new ArrayList<TextView>();
        BadgeView badgeV;
        TextView titleTv, msgTv, footTv, gLabel, gCount;
        Bar bar;
        ValueAnimator tilt;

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

        void styleChips() {
            for (int i = 0; i < chips.size(); i++) {
                TextView c = chips.get(i);
                GradientDrawable g = new GradientDrawable();
                g.setCornerRadius(dp(14));
                if (i == selIdx) {
                    g.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
                    g.setColors(new int[]{pal.accentHi, pal.accentLo});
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
            titleTv.setTextColor(pal.title);
            titleTv.setShadowLayer(dp(2f), 0f, dp(1.5f), pal.dark ? 0xCC000000 : 0x55FFFFFF);
            msgTv.setTextColor(pal.text);
            for (int i = 0; i < bulletTvs.size(); i++) bulletTvs.get(i).setTextColor(pal.text);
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

            root = new GlowFrame(ctx, dp(GLOW), dp(28));
            card = new Card(ctx, pal, dp(28));
            root.addView(card, new FrameLayout.LayoutParams(MATCH, WRAP));

            main = new LinearLayout(ctx);
            main.setOrientation(LinearLayout.VERTICAL);
            card.addView(main, new FrameLayout.LayoutParams(MATCH, WRAP));

            int sh = DM.heightPixels;
            float bh = Math.min(dp(190), Math.max(dp(110), sh * 0.3f));
            scene = new Scene(ctx, pal);
            main.addView(scene, new LinearLayout.LayoutParams(MATCH, (int) bh));

            LinearLayout body = new LinearLayout(ctx);
            body.setOrientation(LinearLayout.VERTICAL);
            body.setGravity(Gravity.CENTER_HORIZONTAL);
            body.setPadding((int) dp(22), (int) dp(2), (int) dp(22), (int) dp(14));
            main.addView(body, new LinearLayout.LayoutParams(MATCH, WRAP));

            badgeV = new BadgeView(ctx, pal, cfg.badge);
            LinearLayout.LayoutParams bl0 = new LinearLayout.LayoutParams((int) BadgeView.prefW(cfg.badge), (int) dp(32));
            bl0.bottomMargin = (int) dp(6);
            body.addView(badgeV, bl0);
            intro.add(badgeV);

            titleTv = new ShineText(ctx, pal);
            titleTv.setText(cfg.title);
            titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f);
            titleTv.setGravity(Gravity.CENTER);
            titleTv.setTypeface(Typeface.DEFAULT_BOLD);
            titleTv.setIncludeFontPadding(false);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(MATCH, WRAP);
            tl.bottomMargin = (int) dp(8);
            body.addView(titleTv, tl);
            intro.add(titleTv);

            int maxMsg = (int) Math.min(dp(150), Math.max(dp(60), sh - dp(400)));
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

            LinearLayout pts = new LinearLayout(ctx);
            pts.setOrientation(LinearLayout.VERTICAL);
            body.addView(pts, new LinearLayout.LayoutParams(MATCH, WRAP));
            for (int i = 0; i < cfg.points.size(); i++) {
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.addView(new Gem(ctx, pal, i * 0.9f), new LinearLayout.LayoutParams((int) dp(16), (int) dp(16)));
                TextView bt = tv(cfg.points.get(i), 12.5f, false, Gravity.LEFT | Gravity.CENTER_VERTICAL);
                bulletTvs.add(bt);
                LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, WRAP, 1f);
                bl.leftMargin = (int) dp(5);
                row.addView(bt, bl);
                LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(MATCH, WRAP);
                rl.topMargin = (int) dp(i == 0 ? 12 : 6);
                rl.leftMargin = (int) dp(6);
                pts.addView(row, rl);
                intro.add(row);
            }

            Btn claim = new Btn(ctx, pal, true, cfg.claimBtn);
            LinearLayout.LayoutParams ul = new LinearLayout.LayoutParams(MATCH, (int) dp(58));
            ul.topMargin = (int) dp(12);
            ul.leftMargin = -(int) dp(6);
            ul.rightMargin = -(int) dp(6);
            body.addView(claim, ul);
            intro.add(claim);
            claim.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openUrl();
                }
            });

            if (cfg.laterEnabled) {
                Btn later = new Btn(ctx, pal, false, cfg.laterBtn);
                LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(MATCH, (int) dp(58));
                ll.leftMargin = -(int) dp(6);
                ll.rightMargin = -(int) dp(6);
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
                fl.topMargin = (int) dp(6);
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
            gCount.setShadowLayer(dp(12), 0f, 0f, 0xCCFF3D4F);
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
            LinearLayout.LayoutParams g5 = new LinearLayout.LayoutParams(MATCH, (int) dp(58));
            g5.topMargin = (int) dp(12);
            gl.addView(cancel, g5);
            gKids.add(cancel);
            cancel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    closeAnimated();
                }
            });

            restyle();

            root.setAlpha(0f);
            root.setScaleX(0.6f);
            root.setScaleY(0.6f);
            for (int i = 0; i < intro.size(); i++) {
                View v = intro.get(i);
                v.setAlpha(0f);
                v.setTranslationY(dp(14));
            }
        }

        void start() {
            root.setCameraDistance(8000f * DM.density);
            root.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(420)
                    .setInterpolator(new OvershootInterpolator(1.1f)).start();
            for (int i = 0; i < intro.size(); i++) {
                intro.get(i).animate().alpha(1f).translationY(0f)
                        .setStartDelay(170 + i * 55).setDuration(380)
                        .setInterpolator(new DecelerateInterpolator()).start();
            }
            // হালকা 3D দোল
            tilt = ValueAnimator.ofFloat(0f, 6.2831853f);
            tilt.setDuration(9000L);
            tilt.setRepeatCount(ValueAnimator.INFINITE);
            tilt.setInterpolator(new LinearInterpolator());
            tilt.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator an) {
                    try {
                        float v = ((Float) an.getAnimatedValue()).floatValue();
                        root.setRotationY(3.2f * sin(v));
                        root.setRotationX(2.2f * cos(v * 1.3f));
                    } catch (Throwable t) {
                        // ignore
                    }
                }
            });
            tilt.start();
            H.postDelayed(themeTick, 700);
        }

        void stop() {
            try {
                if (tilt != null) tilt.cancel();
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
                if (cfg.claimUrl.length() == 0) return;
                Intent it = new Intent(Intent.ACTION_VIEW, Uri.parse(cfg.claimUrl));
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
