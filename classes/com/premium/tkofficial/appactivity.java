package com.premium.tkofficial;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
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
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.animation.BounceInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Random;

/**
 * Premium Official TK - অনলাইন কন্ট্রোল আপডেট ডায়ালগ
 *
 * কীভাবে কাজ করে:
 *  1) অনলাইনে JSON এ "enabled": true থাকলে ডায়ালগ দেখায় এবং ফোনে সেভ করে রাখে।
 *  2) পরে অ্যাপ অফলাইনে খুললেও সেভ করা ডায়ালগ সাথে সাথে দেখায়।
 *  3) আপনি JSON এ "enabled": false করলে, অ্যাপ অনলাইনে আসার সাথে সাথে ডায়ালগ সরে যায়
 *     এবং সেভ করা তথ্য মুছে যায়। এরপর অফলাইনেও আর আসে না।
 *  4) অ্যাপ খোলা থাকা অবস্থাতেও নির্দিষ্ট সময় পরপর JSON চেক করে (POLL_SECONDS)।
 *
 * hook:
 *   invoke-static {p0}, Lcom/premium/tkofficial/appactivity;->init(Landroid/app/Activity;)V
 */
public class appactivity {

    // =====================  শুধু এই দুটো বদলাতে পারেন  =====================
    static final String CONTROL_URL = "https://pastebin.com/raw/UPaDqPP8";
    static final int POLL_SECONDS = 60;   // অ্যাপ খোলা থাকলে কত সেকেন্ড পরপর চেক করবে (0 = বন্ধ)
    // ======================================================================

    // JSON এ কিছু না থাকলে এই ডিফল্ট লেখা দেখাবে
    static final String DEF_TITLE   = "UPDATE AVAILABLE";
    static final String DEF_MESSAGE = "A new version is available. Please update to continue.";
    static final String DEF_BUTTON  = "UPDATE NOW";
    static final String DEF_CUR     = "CURRENT";
    static final String DEF_NEW     = "NEW";

    // ---------- রঙ: সাদা, হালকা সবুজ, আর দুটোর মাঝের স্মুথ ট্রান্সপারেন্ট ----------
    static final int WHITE   = 0xFFFFFFFF;
    static final int GREEN   = 0xFF6BFFB0;
    static final int T_WHITE = 0x00FFFFFF;
    static final int T_GREEN = 0x006BFFB0;
    static final int BG_TOP    = 0xFF0C1713;
    static final int BG_BOTTOM = 0xFF060B09;
    static final int TEXT_DIM  = 0xFFB9C9C0;
    static final int BTN_TEXT  = 0xFF04170D;

    static final String PREFS = "tk_premium_official";
    static final String KEY_CACHE = "cache_json";

    private static final Handler H = new Handler(Looper.getMainLooper());
    private static volatile int loopId = 0;
    private static Dialog current;
    private static Activity currentAct;
    private static Ui ui;

    private static class Config {
        boolean enabled;
        String raw, title, message, button, url, latest, footer, curLabel, newLabel;
    }

    // ============================ hook এর এন্ট্রি পয়েন্ট ============================
    public static void init(final Activity act) {
        try {
            final int id = ++loopId;
            // ১) আগে সেভ করা তথ্য থাকলে সাথে সাথে দেখাও (অফলাইনেও কাজ করবে)
            Config cached = loadCache(act);
            if (cached != null && cached.enabled) present(act, cached);
            // ২) তারপর অনলাইনে নতুন অবস্থা জেনে নাও
            checkNow(act, id);
            // ৩) অ্যাপ খোলা থাকলে নির্দিষ্ট সময় পরপর আবার চেক
            scheduleLoop(act, id);
        } catch (Throwable t) {
            // কোনো সমস্যা হলে মূল অ্যাপ যেন ক্র্যাশ না করে
        }
    }

    // ============================ চেক করা ও সিদ্ধান্ত ============================
    private static void checkNow(final Activity act, final int id) {
        try {
            new Thread(new Runnable() {
                public void run() {
                    try {
                        String raw = fetchRaw();
                        final Config c = raw == null ? null : parse(raw);
                        H.post(new Runnable() {
                            public void run() {
                                onResult(act, id, c);
                            }
                        });
                    } catch (Throwable t) {
                    }
                }
            }).start();
        } catch (Throwable t) {
        }
    }

    private static void onResult(Activity act, int id, Config c) {
        try {
            if (id != loopId || dead(act)) return;
            if (c == null) return;          // ইন্টারনেট নেই বা লিংক নষ্ট: আগের অবস্থা যেমন ছিল তেমনই থাকবে
            if (c.enabled) {
                saveCache(act, c.raw);      // অফলাইনের জন্য সেভ
                present(act, c);            // দেখাও অথবা লেখা আপডেট করো
            } else {
                clearCache(act);            // সেভ করা তথ্য মুছে ফেলো
                remove();                   // ডায়ালগ সরাও
            }
        } catch (Throwable t) {
        }
    }

    private static void scheduleLoop(final Activity act, final int id) {
        if (POLL_SECONDS <= 0) return;
        H.postDelayed(new Runnable() {
            public void run() {
                if (id != loopId || dead(act)) return;
                checkNow(act, id);
                H.postDelayed(this, POLL_SECONDS * 1000L);
            }
        }, POLL_SECONDS * 1000L);
    }

    private static boolean dead(Activity act) {
        if (act.isFinishing()) return true;
        return Build.VERSION.SDK_INT >= 17 && act.isDestroyed();
    }

    // ============================ সেভ করা তথ্য (অফলাইন সিস্টেম) ============================
    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, 0);
    }

    private static void saveCache(Context c, String raw) {
        try {
            prefs(c).edit().putString(KEY_CACHE, raw).apply();
        } catch (Throwable t) {
        }
    }

    private static void clearCache(Context c) {
        try {
            prefs(c).edit().remove(KEY_CACHE).apply();
        } catch (Throwable t) {
        }
    }

    private static Config loadCache(Context c) {
        try {
            String raw = prefs(c).getString(KEY_CACHE, null);
            return raw == null ? null : parse(raw);
        } catch (Throwable t) {
            return null;
        }
    }

    // ============================ JSON নামানো ও পড়া ============================
    private static String fetchRaw() {
        HttpURLConnection con = null;
        try {
            con = (HttpURLConnection) new URL(CONTROL_URL).openConnection();
            con.setConnectTimeout(8000);
            con.setReadTimeout(8000);
            con.setUseCaches(false);
            con.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) PremiumOfficialTK");
            con.setRequestProperty("Cache-Control", "no-cache");
            con.setRequestProperty("Pragma", "no-cache");
            if (con.getResponseCode() != 200) return null;

            InputStream is = con.getInputStream();
            BufferedReader r = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            char[] buf = new char[1024];
            int n;
            while ((n = r.read(buf)) > 0 && sb.length() < 65536) sb.append(buf, 0, n);
            r.close();

            String s = sb.toString().trim();
            if (s.length() > 0 && s.charAt(0) == '\uFEFF') s = s.substring(1).trim();
            return s.length() == 0 ? null : s;
        } catch (Throwable t) {
            return null;
        } finally {
            if (con != null) {
                try {
                    con.disconnect();
                } catch (Throwable t) {
                }
            }
        }
    }

    private static Config parse(String s) {
        try {
            JSONObject j = new JSONObject(s);
            Config c = new Config();
            c.raw = s;
            Object en = j.opt("enabled");
            c.enabled = (en instanceof Boolean) ? ((Boolean) en).booleanValue()
                    : "true".equalsIgnoreCase(String.valueOf(en));
            c.title    = str(j, "title", DEF_TITLE);
            c.message  = str(j, "message", DEF_MESSAGE);
            c.button   = str(j, "button_text", DEF_BUTTON);
            c.url      = str(j, "update_url", "");
            c.latest   = str(j, "latest_version", "");
            c.footer   = str(j, "footer", "");
            c.curLabel = str(j, "current_label", DEF_CUR);
            c.newLabel = str(j, "latest_label", DEF_NEW);
            return c;
        } catch (Throwable t) {
            return null;
        }
    }

    private static String str(JSONObject j, String key, String def) {
        try {
            if (!j.has(key) || j.isNull(key)) return def;
            String v = j.optString(key, def);
            return v == null ? def : v;
        } catch (Throwable t) {
            return def;
        }
    }

    // ============================ ডায়ালগ দেখানো / সরানো ============================
    private static void present(final Activity act, final Config cfg) {
        act.runOnUiThread(new Runnable() {
            public void run() {
                try {
                    if (dead(act)) return;
                    if (current != null && current.isShowing() && currentAct == act && ui != null) {
                        ui.apply(cfg);          // আগে থেকেই দেখাচ্ছে: শুধু লেখা বদলাও
                        return;
                    }
                    try {
                        if (current != null && current.isShowing()) current.dismiss();
                    } catch (Throwable t) {
                    }
                    build(act, cfg);
                } catch (Throwable t) {
                }
            }
        });
    }

    private static void remove() {
        final Dialog d = current;
        Ui u = ui;
        current = null;
        currentAct = null;
        ui = null;
        if (d == null) return;
        try {
            if (!d.isShowing()) return;
            if (u != null) {
                u.root.animate().alpha(0f).scaleX(0.9f).scaleY(0.9f).setDuration(260)
                        .withEndAction(new Runnable() {
                            public void run() {
                                try {
                                    d.dismiss();
                                } catch (Throwable t) {
                                }
                            }
                        }).start();
            } else {
                d.dismiss();
            }
        } catch (Throwable t) {
        }
    }

    // ============================ ডায়ালগের ভেতরের অংশগুলো ============================
    private static class Pill {
        LinearLayout box;
        TextView label, value;
    }

    private static class Ui {
        GlowFrame root;
        TextView title, msg, btnText, footer;
        Pill cur, nw;
        volatile String url = "";
        String curVer = "1.0";

        void apply(Config c) {
            title.setText(c.title);
            msg.setText(c.message);
            btnText.setText(c.button);
            url = c.url;
            cur.label.setText(c.curLabel);
            cur.value.setText("v" + stripV(curVer));
            if (c.latest.length() > 0) {
                nw.box.setVisibility(View.VISIBLE);
                nw.label.setText(c.newLabel);
                nw.value.setText("v" + stripV(c.latest));
            } else {
                nw.box.setVisibility(View.GONE);
            }
            if (c.footer.length() > 0) {
                footer.setText(c.footer);
                footer.setVisibility(View.VISIBLE);
            } else {
                footer.setVisibility(View.GONE);
            }
        }
    }

    private static void build(final Activity act, final Config cfg) {
        PackageManager pm = act.getPackageManager();
        String appName = "";
        String curVer = "1.0";
        Drawable appIcon = null;
        try {
            appName = pm.getApplicationLabel(act.getApplicationInfo()).toString();
        } catch (Throwable t) {
        }
        try {
            PackageInfo pi = pm.getPackageInfo(act.getPackageName(), 0);
            if (pi.versionName != null && pi.versionName.length() > 0) curVer = pi.versionName;
        } catch (Throwable t) {
        }
        try {
            appIcon = act.getApplicationInfo().loadIcon(pm);
        } catch (Throwable t) {
        }

        final Dialog d = new Dialog(act);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setCancelable(false);                 // ব্যাক চাপলে বন্ধ হবে না
        d.setCanceledOnTouchOutside(false);     // বাইরে চাপলে বন্ধ হবে না

        final Ui u = new Ui();
        u.curVer = curVer;

        // ---------- মূল বক্স ----------
        final GlowFrame root = new GlowFrame(act,
                new int[]{WHITE, T_WHITE, T_GREEN, GREEN, T_GREEN, T_WHITE, WHITE},
                BG_TOP, BG_BOTTOM,
                dpf(act, 26), dpf(act, 1.6f), dpf(act, 11), dpf(act, 3), 7000, true, false);
        u.root = root;
        int pad = dp(act, 11 + 16);
        root.setPadding(pad, pad, pad, pad);

        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---------- অ্যাপের লোগো ----------
        IconStage stage = new IconStage(act, appIcon);
        col.addView(stage, new LinearLayout.LayoutParams(dp(act, 120), dp(act, 100)));

        // ---------- অ্যাপের নাম ----------
        if (appName.length() > 0) {
            TextView an = text(act, appName, 17, WHITE);
            an.setLetterSpacing(0.08f);
            an.setGravity(Gravity.CENTER);
            an.setMaxLines(1);
            col.addView(an);
        }

        // ---------- ভার্সন পিল ----------
        LinearLayout pills = new LinearLayout(act);
        pills.setOrientation(LinearLayout.HORIZONTAL);
        pills.setGravity(Gravity.CENTER);
        u.cur = makePill(act, WHITE);
        u.nw = makePill(act, GREEN);
        pills.addView(u.cur.box);
        LinearLayout.LayoutParams nwLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nwLp.leftMargin = dp(act, 8);
        pills.addView(u.nw.box, nwLp);
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pLp.topMargin = dp(act, 10);
        col.addView(pills, pLp);

        // ---------- ডিভাইডার ----------
        View divider = new View(act);
        divider.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{T_GREEN, GREEN, T_GREEN}));
        LinearLayout.LayoutParams dvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 1));
        dvLp.topMargin = dp(act, 14);
        dvLp.bottomMargin = dp(act, 14);
        col.addView(divider, dvLp);

        // ---------- টাইটেল ----------
        TextView title = text(act, "", 20, WHITE);
        title.setLetterSpacing(0.06f);
        title.setGravity(Gravity.CENTER);
        u.title = title;
        col.addView(title);

        // ---------- মেসেজ (বড় হলে স্ক্রল করে) ----------
        MaxScroll sv = new MaxScroll(act, dp(act, 150));
        sv.setVerticalScrollBarEnabled(false);
        TextView msg = new TextView(act);
        msg.setTextSize(14);
        msg.setTextColor(TEXT_DIM);
        msg.setGravity(Gravity.CENTER);
        msg.setLineSpacing(0f, 1.2f);
        u.msg = msg;
        sv.addView(msg, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mLp.topMargin = dp(act, 10);
        col.addView(sv, mLp);

        // ---------- UPDATE বাটন ----------
        GlowFrame btn = new GlowFrame(act,
                new int[]{WHITE, T_WHITE, WHITE},
                0xFF9CFFC8, 0xFF52E69E,
                dpf(act, 16), dpf(act, 1.4f), dpf(act, 7), dpf(act, 1.6f), 2800, false, true);
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.addView(new IconView(act, BTN_TEXT),
                new LinearLayout.LayoutParams(dp(act, 20), dp(act, 20)));
        TextView bt = text(act, "", 14, BTN_TEXT);
        bt.setLetterSpacing(0.1f);
        bt.setPadding(dp(act, 8), 0, 0, 0);
        u.btnText = bt;
        row.addView(bt);
        btn.addView(row, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        btn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    String link = u.url;
                    if (link == null || link.length() == 0) return;
                    Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(link));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    act.startActivity(i);
                } catch (Throwable t) {
                }
            }
        });
        press(btn);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 58));
        bLp.topMargin = dp(act, 14);
        col.addView(btn, bLp);

        // ---------- ফুটার ----------
        TextView ft = text(act, "", 11, 0xFF7F9188);
        ft.setGravity(Gravity.CENTER);
        u.footer = ft;
        LinearLayout.LayoutParams fLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fLp.topMargin = dp(act, 4);
        col.addView(ft, fLp);

        u.apply(cfg);

        // ---------- দেখানো ----------
        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        root.setAlpha(0f);
        root.setScaleX(0.86f);
        root.setScaleY(0.86f);
        d.show();
        current = d;
        currentAct = act;
        ui = u;
        if (w != null) {
            int sw = act.getResources().getDisplayMetrics().widthPixels;
            int width = Math.min((int) (sw * 0.95f), dp(act, 440));
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        root.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(420)
                .setInterpolator(new OvershootInterpolator(1.1f)).start();
    }

    // ============================ ছোট সাহায্যকারী ============================
    private static String stripV(String v) {
        if (v.startsWith("v") || v.startsWith("V")) return v.substring(1);
        return v;
    }

    private static Pill makePill(Context c, int valueColor) {
        Pill p = new Pill();
        LinearLayout b = new LinearLayout(c);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(dp(c, 10), dp(c, 5), dp(c, 10), dp(c, 5));
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x14FFFFFF);
        g.setCornerRadius(dpf(c, 14));
        g.setStroke(dp(c, 1), 0x33FFFFFF);
        b.setBackground(g);
        TextView l = text(c, "", 10, 0xFF93A89C);
        l.setLetterSpacing(0.12f);
        TextView v = text(c, "", 12, valueColor);
        v.setPadding(dp(c, 6), 0, 0, 0);
        b.addView(l);
        b.addView(v);
        p.box = b;
        p.label = l;
        p.value = v;
        return p;
    }

    private static void press(View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View x, MotionEvent e) {
                int a = e.getAction();
                if (a == MotionEvent.ACTION_DOWN) {
                    x.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start();
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    x.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                }
                return false;
            }
        });
    }

    private static TextView text(Context c, String s, int sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    static float dpf(Context c, float v) {
        return v * c.getResources().getDisplayMetrics().density;
    }

    // ============================ সর্বোচ্চ উচ্চতার স্ক্রল ============================
    static class MaxScroll extends ScrollView {
        private final int maxH;

        MaxScroll(Context c, int maxH) {
            super(c);
            this.maxH = maxH;
        }

        protected void onMeasure(int wSpec, int hSpec) {
            super.onMeasure(wSpec, MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST));
        }
    }

    // ============================ অ্যাপের লোগো: আসে, বাউন্স, যায়, আবার আসে ============================
    static class IconStage extends FrameLayout {
        private final ImageView icon;
        private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final BounceInterpolator bounce = new BounceInterpolator();
        private final float travel;
        private ValueAnimator anim;
        private float vis = 0f;
        private float pulse = 0f;

        IconStage(Context c, Drawable d) {
            super(c);
            setWillNotDraw(false);
            setClipChildren(false);
            travel = dpf(c, 70);
            icon = new ImageView(c);
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            if (d != null) icon.setImageDrawable(d);
            icon.setOutlineProvider(new ViewOutlineProvider() {
                public void getOutline(View v, Outline o) {
                    o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dpf(v.getContext(), 16));
                }
            });
            icon.setClipToOutline(true);
            icon.setAlpha(0f);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(c, 64), dp(c, 64));
            lp.gravity = Gravity.CENTER;
            addView(icon, lp);
        }

        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            float r = Math.min(w, h) / 2f;
            glow.setShader(new RadialGradient(w / 2f, h / 2f, r,
                    new int[]{withAlpha(GREEN, 120), withAlpha(GREEN, 0)}, null, Shader.TileMode.CLAMP));
        }

        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (anim != null) anim.cancel();
            anim = ValueAnimator.ofFloat(0f, 1f);
            anim.setDuration(5200);
            anim.setRepeatCount(ValueAnimator.INFINITE);
            anim.setInterpolator(new LinearInterpolator());
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                public void onAnimationUpdate(ValueAnimator a) {
                    apply((Float) a.getAnimatedValue());
                }
            });
            anim.start();
        }

        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            if (anim != null) {
                anim.cancel();
                anim = null;
            }
        }

        private void apply(float f) {
            float ty, a, s;
            if (f < 0.22f) {                                   // উপর থেকে নেমে এসে বাউন্স
                float p = f / 0.22f;
                float b = bounce.getInterpolation(p);
                ty = -(1f - b) * travel;
                a = Math.min(1f, p * 3f);
                s = 0.7f + 0.3f * b;
            } else if (f < 0.78f) {                            // থেমে থেমে হালকা দুলতে থাকে
                float t = (f - 0.22f) / 0.56f;
                double ang = t * 2 * Math.PI * 2;
                ty = (float) (-dpf(getContext(), 4) * Math.sin(ang));
                a = 1f;
                s = 1f + 0.04f * (float) Math.sin(ang);
            } else if (f < 0.92f) {                            // উপরে উঠে মিলিয়ে যায়
                float p = (f - 0.78f) / 0.14f;
                float e = p * p;
                ty = -travel * e;
                a = 1f - p;
                s = 1f - 0.35f * e;
            } else {                                           // একটু বিরতি
                ty = -travel;
                a = 0f;
                s = 0.65f;
            }
            icon.setTranslationY(ty);
            icon.setAlpha(a);
            icon.setScaleX(s);
            icon.setScaleY(s);
            vis = a;
            pulse = 0.6f + 0.4f * (float) Math.sin(f * 2 * Math.PI * 4);
            invalidate();
        }

        protected void onDraw(Canvas c) {
            if (vis > 0f) {
                glow.setAlpha((int) (255 * vis * pulse));
                c.drawCircle(getWidth() / 2f, getHeight() / 2f, Math.min(getWidth(), getHeight()) / 2f, glow);
            }
        }
    }

    // ============================ ঘুরতে থাকা সাদা-সবুজ বর্ডার + গ্লো + ভেতরের অ্যানিমেশন ============================
    static class GlowFrame extends FrameLayout {
        private static final int SPARKS = 14;
        private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokeP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint blobP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shineP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sparkP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Path clip = new Path();
        private final Matrix mx = new Matrix();
        private SweepGradient sweep;
        private RadialGradient[] blobs;
        private float[] blobR;
        private LinearGradient shine;
        private float shineW;
        private float[] sx = new float[SPARKS];
        private float[] sr = new float[SPARKS];
        private float[] so = new float[SPARKS];
        private int[] sk = new int[SPARKS];
        private ValueAnimator anim;
        private float phase = 0f;

        private final int[] colors;
        private final int fillTop, fillBottom, duration;
        private final float radius, strokeW, inset, spread;
        private final boolean blobsOn, shimmerOn;

        GlowFrame(Context c, int[] colors, int fillTop, int fillBottom, float radius,
                  float strokeW, float inset, float spread, int duration,
                  boolean blobsOn, boolean shimmerOn) {
            super(c);
            this.colors = colors;
            this.fillTop = fillTop;
            this.fillBottom = fillBottom;
            this.radius = radius;
            this.strokeW = strokeW;
            this.inset = inset;
            this.spread = spread;
            this.duration = duration;
            this.blobsOn = blobsOn;
            this.shimmerOn = shimmerOn;
            setWillNotDraw(false);
            fillP.setStyle(Paint.Style.FILL);
            blobP.setStyle(Paint.Style.FILL);
            shineP.setStyle(Paint.Style.FILL);
            sparkP.setStyle(Paint.Style.FILL);
            strokeP.setStyle(Paint.Style.STROKE);
            strokeP.setStrokeWidth(strokeW);
            glowP.setStyle(Paint.Style.STROKE);
        }

        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            rect.set(inset, inset, w - inset, h - inset);
            clip.reset();
            clip.addRoundRect(rect, radius, radius, Path.Direction.CW);
            sweep = new SweepGradient(w / 2f, h / 2f, colors, null);
            strokeP.setShader(sweep);
            glowP.setShader(sweep);
            fillP.setShader(new LinearGradient(0, rect.top, 0, rect.bottom,
                    fillTop, fillBottom, Shader.TileMode.CLAMP));

            float base = Math.max(w, h) * 0.55f;
            blobR = new float[]{base, base * 0.8f, base * 0.7f};
            blobs = new RadialGradient[]{
                    new RadialGradient(0, 0, blobR[0], withAlpha(GREEN, 62), withAlpha(GREEN, 0), Shader.TileMode.CLAMP),
                    new RadialGradient(0, 0, blobR[1], withAlpha(WHITE, 34), withAlpha(WHITE, 0), Shader.TileMode.CLAMP),
                    new RadialGradient(0, 0, blobR[2], withAlpha(GREEN, 44), withAlpha(GREEN, 0), Shader.TileMode.CLAMP)
            };

            Random rnd = new Random(7);
            for (int i = 0; i < SPARKS; i++) {
                sx[i] = rect.left + rnd.nextFloat() * rect.width();
                sr[i] = dpf(getContext(), 1f + rnd.nextFloat() * 1.4f);
                sk[i] = 1 + rnd.nextInt(3);
                so[i] = rnd.nextFloat();
            }

            shineW = rect.width() * 0.35f;
            shine = new LinearGradient(0, 0, shineW, 0,
                    new int[]{0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP);
            shineP.setShader(shine);
        }

        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (anim != null) anim.cancel();
            anim = ValueAnimator.ofFloat(0f, 1f);
            anim.setDuration(duration);
            anim.setRepeatCount(ValueAnimator.INFINITE);
            anim.setInterpolator(new LinearInterpolator());
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                public void onAnimationUpdate(ValueAnimator a) {
                    phase = (Float) a.getAnimatedValue();
                    invalidate();
                }
            });
            anim.start();
        }

        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            if (anim != null) {
                anim.cancel();
                anim = null;
            }
        }

        protected void onDraw(Canvas c) {
            if (sweep == null) return;
            mx.setRotate(phase * 360f, getWidth() / 2f, getHeight() / 2f);
            sweep.setLocalMatrix(mx);

            c.drawRoundRect(rect, radius, radius, fillP);

            if (blobsOn) {
                c.save();
                c.clipPath(clip);
                // ভাসমান ঝাপসা আলো
                double a = phase * 2 * Math.PI;
                int[] mult = {1, -1, 2};
                for (int i = 0; i < 3; i++) {
                    double ang = a * mult[i] + i * 2.1;
                    float cx = (float) (rect.centerX() + rect.width() * 0.32 * Math.cos(ang));
                    float cy = (float) (rect.centerY() + rect.height() * 0.32 * Math.sin(ang));
                    c.save();
                    c.translate(cx, cy);
                    blobP.setShader(blobs[i]);
                    c.drawCircle(0, 0, blobR[i], blobP);
                    c.restore();
                }
                // উপরে উঠতে থাকা ছোট ঝিকমিক কণা
                for (int i = 0; i < SPARKS; i++) {
                    float t = (phase * sk[i] + so[i]) % 1f;
                    float y = rect.bottom - t * rect.height();
                    float x = sx[i] + (float) Math.sin(t * 2 * Math.PI * 2 + i) * dpf(getContext(), 6);
                    sparkP.setColor(i % 2 == 0 ? WHITE : GREEN);
                    sparkP.setAlpha((int) (255 * 0.6f * Math.sin(Math.PI * t)));
                    c.drawCircle(x, y, sr[i], sparkP);
                }
                c.restore();
            }

            if (shimmerOn) {
                float pos = Math.min(1f, phase * 1.6f);
                float x = rect.left - shineW + (rect.width() + shineW * 2f) * pos;
                c.save();
                c.clipPath(clip);
                c.translate(x, 0);
                c.drawRect(0, rect.top, shineW, rect.bottom, shineP);
                c.restore();
            }

            // হালকা স্মুথ গ্লো (প্রতি ঘূর্ণনে ২ বার জ্বলে-নেভে)
            float pulse = 0.65f + 0.35f * (float) Math.sin(phase * 2 * Math.PI * 2);
            for (int i = 5; i >= 1; i--) {
                glowP.setStrokeWidth(strokeW + i * spread);
                glowP.setAlpha((int) (255 * pulse * 0.07f));
                c.drawRoundRect(rect, radius, radius, glowP);
            }
            c.drawRoundRect(rect, radius, radius, strokeP);
        }
    }

    // ============================ ডাউনলোড আইকন ============================
    static class IconView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        IconView(Context c, int color) {
            super(c);
            p.setColor(color);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dpf(c, 2.2f));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
        }

        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            c.drawLine(w * .5f, h * .12f, w * .5f, h * .62f, p);
            Path head = new Path();
            head.moveTo(w * .28f, h * .42f);
            head.lineTo(w * .5f, h * .64f);
            head.lineTo(w * .72f, h * .42f);
            c.drawPath(head, p);
            Path tray = new Path();
            tray.moveTo(w * .18f, h * .64f);
            tray.lineTo(w * .18f, h * .86f);
            tray.lineTo(w * .82f, h * .86f);
            tray.lineTo(w * .82f, h * .64f);
            c.drawPath(tray, p);
        }
    }
}
