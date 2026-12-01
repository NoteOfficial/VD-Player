package com.tk.updatedialog;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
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

/**
 * TK Update Dialog (Remote Control)
 *
 * - অ্যাপ চালু হলে ইন্টারনেট থেকে JSON নামায় (Pastebin raw / GitHub raw / Firebase)
 * - JSON এ "enabled": true হলে ডায়ালগ দেখায়, false হলে কিছুই দেখায় না
 * - ডায়ালগের সব লেখা, বাটনের লেখা আর আপডেট লিংক JSON থেকে আসে
 * - অ্যাপের লোগো, নাম আর ভার্সন অ্যাপ থেকেই নিজে নিজে নেয়
 * - CANCEL নেই, ব্যাক চাপলেও বন্ধ হয় না
 *
 * hook:  invoke-static {p0}, Lcom/tk/updatedialog/UpdateDialog;->show(Landroid/app/Activity;)V
 */
public class UpdateDialog {

    // =====================  শুধু এই একটা লিংক বদলান  =====================
    static final String CONTROL_URL = "https://pastebin.com/raw/UPaDqPP8";
    // =====================================================================

    // JSON এ কিছু না থাকলে এই ডিফল্ট লেখা দেখাবে
    static final String DEF_TITLE   = "UPDATE AVAILABLE";
    static final String DEF_MESSAGE = "A new version is available. Please update to continue.";
    static final String DEF_BUTTON  = "UPDATE NOW";
    static final String DEF_CUR     = "CURRENT";
    static final String DEF_NEW     = "NEW";

    // ---------- তিন রঙ: সাদা, সবুজ, আর দুটোর মাঝের স্মুথ ট্রান্সপারেন্ট ----------
    static final int WHITE   = 0xFFFFFFFF;
    static final int GREEN   = 0xFF00E676;
    static final int T_WHITE = 0x00FFFFFF;
    static final int T_GREEN = 0x0000E676;
    static final int BG_TOP    = 0xFF0A100E;
    static final int BG_BOTTOM = 0xFF050807;
    static final int TEXT_DIM  = 0xFFB4C0BA;

    private static Dialog current;

    private static class Config {
        boolean enabled;
        String title, message, button, url, latest, footer, curLabel, newLabel;
    }

    // ============================ এন্ট্রি পয়েন্ট ============================
    public static void show(final Activity act) {
        try {
            new Thread(new Runnable() {
                public void run() {
                    try {
                        final Config cfg = fetch();
                        if (cfg == null || !cfg.enabled) return;
                        act.runOnUiThread(new Runnable() {
                            public void run() {
                                try {
                                    if (act.isFinishing()) return;
                                    if (Build.VERSION.SDK_INT >= 17 && act.isDestroyed()) return;
                                    build(act, cfg);
                                } catch (Throwable t) {
                                    // ডায়ালগে সমস্যা হলে মূল অ্যাপ যেন ক্র্যাশ না করে
                                }
                            }
                        });
                    } catch (Throwable t) {
                    }
                }
            }).start();
        } catch (Throwable t) {
        }
    }

    // ============================ JSON নামানো ============================
    private static Config fetch() {
        HttpURLConnection con = null;
        try {
            con = (HttpURLConnection) new URL(CONTROL_URL).openConnection();
            con.setConnectTimeout(8000);
            con.setReadTimeout(8000);
            con.setUseCaches(false);
            con.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) TKUpdateDialog");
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
            JSONObject j = new JSONObject(s);

            Config c = new Config();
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
        } finally {
            if (con != null) {
                try {
                    con.disconnect();
                } catch (Throwable t) {
                }
            }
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

    // ============================ ডায়ালগ বানানো ============================
    private static void build(final Activity act, final Config cfg) {
        try {
            if (current != null && current.isShowing()) current.dismiss();
        } catch (Throwable t) {
        }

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
        d.setCancelable(false);
        d.setCanceledOnTouchOutside(false);

        // ---------- মূল বক্স ----------
        final GlowFrame root = new GlowFrame(act,
                new int[]{WHITE, T_WHITE, T_GREEN, GREEN, T_GREEN, T_WHITE, WHITE},
                BG_TOP, BG_BOTTOM,
                dpf(act, 26), dpf(act, 1.6f), dpf(act, 11), dpf(act, 3), 7000, true, false);
        int pad = dp(act, 11 + 16);
        root.setPadding(pad, pad, pad, pad);

        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---------- অ্যাপের লোগো (আসে, বাউন্স করে, চলে যায়, আবার আসে) ----------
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
        pills.addView(pill(act, cfg.curLabel, "v" + stripV(curVer), WHITE));
        if (cfg.latest.length() > 0) {
            View gap = new View(act);
            pills.addView(gap, new LinearLayout.LayoutParams(dp(act, 8), 1));
            pills.addView(pill(act, cfg.newLabel, "v" + stripV(cfg.latest), GREEN));
        }
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pLp.topMargin = dp(act, 10);
        col.addView(pills, pLp);

        // ---------- ডিভাইডার (ট্রান্সপারেন্ট - সবুজ - ট্রান্সপারেন্ট) ----------
        View divider = new View(act);
        divider.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{T_GREEN, GREEN, T_GREEN}));
        LinearLayout.LayoutParams dvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 1));
        dvLp.topMargin = dp(act, 14);
        dvLp.bottomMargin = dp(act, 14);
        col.addView(divider, dvLp);

        // ---------- টাইটেল ----------
        TextView title = text(act, cfg.title, 20, WHITE);
        title.setLetterSpacing(0.06f);
        title.setGravity(Gravity.CENTER);
        col.addView(title);

        // ---------- মেসেজ (বড় হলে স্ক্রল করে) ----------
        MaxScroll sv = new MaxScroll(act, dp(act, 150));
        sv.setVerticalScrollBarEnabled(false);
        TextView msg = new TextView(act);
        msg.setText(cfg.message);
        msg.setTextSize(14);
        msg.setTextColor(TEXT_DIM);
        msg.setGravity(Gravity.CENTER);
        msg.setLineSpacing(0f, 1.2f);
        sv.addView(msg, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mLp.topMargin = dp(act, 10);
        col.addView(sv, mLp);

        // ---------- UPDATE বাটন ----------
        final String url = cfg.url;
        GlowFrame btn = new GlowFrame(act,
                new int[]{WHITE, T_WHITE, WHITE},
                0xFF00E676, 0xFF00B85C,
                dpf(act, 16), dpf(act, 1.4f), dpf(act, 7), dpf(act, 1.6f), 2800, false, true);
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.addView(new IconView(act, IconView.DOWNLOAD, 0xFF03140B),
                new LinearLayout.LayoutParams(dp(act, 20), dp(act, 20)));
        TextView bt = text(act, cfg.button, 14, 0xFF03140B);
        bt.setLetterSpacing(0.1f);
        bt.setPadding(dp(act, 8), 0, 0, 0);
        row.addView(bt);
        btn.addView(row, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        btn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    if (url.length() == 0) return;
                    Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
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
        if (cfg.footer.length() > 0) {
            TextView ft = text(act, cfg.footer, 11, 0xFF7C8A83);
            ft.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams fLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            fLp.topMargin = dp(act, 4);
            col.addView(ft, fLp);
        }

        // ---------- দেখানো ----------
        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        root.setAlpha(0f);
        root.setScaleX(0.86f);
        root.setScaleY(0.86f);
        d.show();
        current = d;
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

    private static LinearLayout pill(Context c, String label, String value, int valueColor) {
        LinearLayout p = new LinearLayout(c);
        p.setOrientation(LinearLayout.HORIZONTAL);
        p.setGravity(Gravity.CENTER_VERTICAL);
        p.setPadding(dp(c, 10), dp(c, 5), dp(c, 10), dp(c, 5));
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x14FFFFFF);
        g.setCornerRadius(dpf(c, 14));
        g.setStroke(dp(c, 1), 0x33FFFFFF);
        p.setBackground(g);
        TextView l = text(c, label, 10, 0xFF8FA098);
        l.setLetterSpacing(0.12f);
        TextView v = text(c, value, 12, valueColor);
        v.setPadding(dp(c, 6), 0, 0, 0);
        p.addView(l);
        p.addView(v);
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
            if (f < 0.22f) {                                   // নিচে নেমে এসে বাউন্স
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
        private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokeP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint blobP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shineP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Path clip = new Path();
        private final Matrix mx = new Matrix();
        private SweepGradient sweep;
        private RadialGradient[] blobs;
        private float[] blobR;
        private LinearGradient shine;
        private float shineW;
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

    // ============================ আইকন (ডাউনলোড) ============================
    static class IconView extends View {
        static final int DOWNLOAD = 1;
        private final int type;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        IconView(Context c, int type, int color) {
            super(c);
            this.type = type;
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
