package com.tk.dialog;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.InputStream;

/**
 * TK Mod Dialog V2 (Cyber Glow)
 * - কোনো XML/resource লাগে না, সব কোড দিয়ে আঁকা
 * - লোগো আসে APK এর assets/logo.png থেকে
 * - ব্যবহার: ModDialog.show(activity);   (hook আগের মতোই)
 */
public class ModDialog {

    // =====================  এখানে শুধু নিজের তথ্য বদলান  =====================
    static final String TITLE        = "TK OFFICIAL";
    static final String SUBTITLE     = "OFFICIAL MOD CHANNEL";
    static final String CARD_TITLE   = "MODS";
    static final String CARD_SUB     = "PREMIUM FEATURES";
    static final String LIVE_TEXT    = "LIVE";
    static final String CANCEL_TEXT  = "CANCEL";
    static final String CONTACT_TEXT = "CONTACT ADMIN";
    static final String HIDE_TEXT    = "Don't show again";
    static final String CONTACT_URL  = "https://t.me/your_channel";   // আপনার চ্যানেল/অ্যাডমিন লিংক
    static final String LOGO_FILE    = "logo.png";                    // assets ফোল্ডারে

    // কার্ডে যা যা দেখাবে (৪টার বেশি দিলে নিজে স্ক্রল হবে)
    static final String[] FEATURES = {
            "Feature 1",
            "Feature 2",
            "Feature 3"
    };

    // ---------- রঙ ----------
    // সবুজ থিম চাইলে নিচের তিনটা বদলে দিন:
    // PRIMARY = 0xFF39E639, PRIMARY_LIGHT = 0xFFB6FF9E, PRIMARY_DARK = 0xFF1FA81F
    static final int PRIMARY       = 0xFFFF1744;  // মূল নিয়ন রঙ
    static final int PRIMARY_LIGHT = 0xFFFF8A9B;  // ঘুরতে থাকা আলোর রঙ
    static final int PRIMARY_DARK  = 0xFFC4002B;  // বাটনের গাঢ় প্রান্ত
    static final int ACCENT        = 0xFF00E5FF;  // শুধু LIVE আর টিক চিহ্নে
    static final int BG_TOP        = 0xFF0D0F17;
    static final int BG_BOTTOM     = 0xFF08090D;
    static final int TEXT_MAIN     = 0xFFF2F3F7;
    static final int TEXT_DIM      = 0xFF9AA0AE;
    // ==========================================================================

    /** MainActivity থেকে এই মেথডটাই কল হবে */
    public static void show(final Activity act) {
        try {
            SharedPreferences sp = act.getSharedPreferences("tk_dialog", 0);
            if (sp.getBoolean("hide", false)) return;
            act.runOnUiThread(new Runnable() {
                public void run() {
                    try {
                        build(act);
                    } catch (Throwable t) {
                        // ডায়ালগে সমস্যা হলে মূল অ্যাপ যেন ক্র্যাশ না করে
                    }
                }
            });
        } catch (Throwable t) {
        }
    }

    // ------------------------------------------------------------------------
    private static void build(final Activity act) {
        final Dialog d = new Dialog(act);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);

        // ---------- মূল বক্স: ঘুরতে থাকা নিয়ন বর্ডার + গ্লো ----------
        final GlowBox root = new GlowBox(act,
                new int[]{PRIMARY, withAlpha(PRIMARY, 64), withAlpha(PRIMARY, 64), PRIMARY_LIGHT, PRIMARY},
                BG_TOP, BG_BOTTOM,
                dpf(act, 24), dpf(act, 1.6f), dpf(act, 11), false,
                1f, dpf(act, 3), 6000);
        int pad = dp(act, 11 + 15);
        root.setPadding(pad, pad, pad, pad);

        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---------- হেডার ----------
        LinearLayout header = new LinearLayout(act);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        Bitmap lb = loadAsset(act, LOGO_FILE);

        GlowBox logoRing = new GlowBox(act,
                new int[]{PRIMARY, PRIMARY_LIGHT, withAlpha(PRIMARY, 70), PRIMARY},
                0xFF0A0B10, 0xFF0A0B10,
                0, dpf(act, 2.2f), dpf(act, 7), true,
                1f, dpf(act, 1.6f), 3500);
        ImageView logo = new ImageView(act);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (lb != null) logo.setImageBitmap(lb);
        logo.setOutlineProvider(new ViewOutlineProvider() {
            public void getOutline(View v, Outline o) {
                o.setOval(0, 0, v.getWidth(), v.getHeight());
            }
        });
        logo.setClipToOutline(true);
        FrameLayout.LayoutParams llp = new FrameLayout.LayoutParams(dp(act, 42), dp(act, 42));
        llp.gravity = Gravity.CENTER;
        logoRing.addView(logo, llp);
        header.addView(logoRing, new LinearLayout.LayoutParams(dp(act, 66), dp(act, 66)));

        LinearLayout names = new LinearLayout(act);
        names.setOrientation(LinearLayout.VERTICAL);
        names.setPadding(dp(act, 6), 0, dp(act, 6), 0);
        TextView title = text(act, TITLE, 18, TEXT_MAIN);
        title.setLetterSpacing(0.1f);
        title.setMaxLines(1);
        TextView sub = text(act, SUBTITLE, 10, PRIMARY);
        sub.setLetterSpacing(0.14f);
        sub.setMaxLines(1);
        names.addView(title);
        names.addView(sub);
        header.addView(names, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // LIVE চিপ (ডট ঝিকমিক করে)
        LinearLayout chip = new LinearLayout(act);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setPadding(dp(act, 9), dp(act, 4), dp(act, 10), dp(act, 4));
        chip.setBackground(shape(withAlpha(ACCENT, 28), dp(act, 14), dp(act, 1), withAlpha(ACCENT, 90)));
        View dot = new View(act);
        GradientDrawable dd = new GradientDrawable();
        dd.setShape(GradientDrawable.OVAL);
        dd.setColor(ACCENT);
        dot.setBackground(dd);
        chip.addView(dot, new LinearLayout.LayoutParams(dp(act, 7), dp(act, 7)));
        TextView liveTv = text(act, LIVE_TEXT, 10, ACCENT);
        liveTv.setLetterSpacing(0.15f);
        liveTv.setPadding(dp(act, 6), 0, 0, 0);
        chip.addView(liveTv);
        header.addView(chip);

        final ObjectAnimator dotPulse = ObjectAnimator.ofFloat(dot, "alpha", 1f, 0.2f);
        dotPulse.setDuration(900);
        dotPulse.setRepeatCount(ValueAnimator.INFINITE);
        dotPulse.setRepeatMode(ValueAnimator.REVERSE);
        dotPulse.start();

        col.addView(header);

        // ---------- গ্রেডিয়েন্ট ডিভাইডার ----------
        View divider = new View(act);
        divider.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{PRIMARY, withAlpha(PRIMARY, 0)}));
        LinearLayout.LayoutParams dvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 1));
        dvLp.topMargin = dp(act, 6);
        dvLp.bottomMargin = dp(act, 12);
        col.addView(divider, dvLp);

        // ---------- MODS কার্ড ----------
        LinearLayout card = new LinearLayout(act);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(act, 14), dp(act, 14), dp(act, 14), dp(act, 12));
        GradientDrawable cardBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF15171F, 0xFF0C0E14});
        cardBg.setCornerRadius(dpf(act, 18));
        cardBg.setStroke(dp(act, 1), 0x1FFFFFFF);
        card.setBackground(cardBg);

        LinearLayout cardTop = new LinearLayout(act);
        cardTop.setOrientation(LinearLayout.HORIZONTAL);
        cardTop.setGravity(Gravity.CENTER_VERTICAL);

        ImageView cardLogo = new ImageView(act);
        cardLogo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (lb != null) cardLogo.setImageBitmap(lb);
        cardLogo.setOutlineProvider(new ViewOutlineProvider() {
            public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dpf(v.getContext(), 12));
            }
        });
        cardLogo.setClipToOutline(true);
        cardTop.addView(cardLogo, new LinearLayout.LayoutParams(dp(act, 46), dp(act, 46)));

        LinearLayout cardTexts = new LinearLayout(act);
        cardTexts.setOrientation(LinearLayout.VERTICAL);
        cardTexts.setPadding(dp(act, 12), 0, 0, 0);
        TextView ct = text(act, CARD_TITLE, 18, TEXT_MAIN);
        ct.setLetterSpacing(0.12f);
        TextView cs = text(act, CARD_SUB, 11, PRIMARY);
        cs.setLetterSpacing(0.16f);
        cardTexts.addView(ct);
        cardTexts.addView(cs);
        cardTop.addView(cardTexts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(cardTop);

        if (FEATURES.length > 0) {
            View line = new View(act);
            line.setBackgroundColor(0x1FFFFFFF);
            LinearLayout.LayoutParams lnLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 1));
            lnLp.topMargin = dp(act, 12);
            lnLp.bottomMargin = dp(act, 6);
            card.addView(line, lnLp);

            LinearLayout rows = new LinearLayout(act);
            rows.setOrientation(LinearLayout.VERTICAL);
            for (int i = 0; i < FEATURES.length; i++) {
                LinearLayout r = new LinearLayout(act);
                r.setOrientation(LinearLayout.HORIZONTAL);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(0, dp(act, 6), 0, dp(act, 6));
                r.addView(new IconView(act, IconView.CHECK, ACCENT),
                        new LinearLayout.LayoutParams(dp(act, 16), dp(act, 16)));
                TextView ft = text(act, FEATURES[i], 14, TEXT_MAIN);
                ft.setPadding(dp(act, 10), 0, 0, 0);
                r.addView(ft);
                rows.addView(r);
            }
            if (FEATURES.length > 4) {
                ScrollView sv = new ScrollView(act);
                sv.setVerticalScrollBarEnabled(false);
                sv.addView(rows);
                card.addView(sv, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 150)));
            } else {
                card.addView(rows);
            }
        }
        col.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---------- ছোট টগল (আর দেখাবেন না) ----------
        LinearLayout toggleRow = new LinearLayout(act);
        toggleRow.setOrientation(LinearLayout.HORIZONTAL);
        toggleRow.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        TextView hideTv = text(act, HIDE_TEXT, 11, TEXT_DIM);
        hideTv.setPadding(0, 0, dp(act, 8), 0);
        toggleRow.addView(hideTv);
        toggleRow.addView(makeToggle(act));
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        trLp.topMargin = dp(act, 12);
        col.addView(toggleRow, trLp);

        // ---------- নিচের দুই বাটন ----------
        LinearLayout btns = new LinearLayout(act);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setGravity(Gravity.CENTER_VERTICAL);

        // CANCEL
        FrameLayout cancelWrap = new FrameLayout(act);
        LinearLayout cancel = btnRow(act, IconView.CLOSE, CANCEL_TEXT, TEXT_DIM);
        cancel.setBackground(shape(0x14FFFFFF, dp(act, 16), dp(act, 1), 0x33FFFFFF));
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 44));
        cp.gravity = Gravity.CENTER;
        cp.leftMargin = dp(act, 7);
        cp.rightMargin = dp(act, 3);
        cancelWrap.addView(cancel, cp);
        cancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
            }
        });
        press(cancel);

        // CONTACT ADMIN (লাল গ্লো করে)
        GlowBox contact = new GlowBox(act,
                new int[]{PRIMARY_LIGHT, PRIMARY, PRIMARY, PRIMARY_LIGHT},
                PRIMARY, PRIMARY_DARK,
                dpf(act, 16), dpf(act, 1.4f), dpf(act, 7), false,
                1f, dpf(act, 2), 2600);
        contact.addView(btnRow(act, IconView.SEND, CONTACT_TEXT, Color.WHITE),
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
        contact.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(CONTACT_URL));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    act.startActivity(i);
                } catch (Throwable t) {
                }
            }
        });
        press(contact);

        btns.addView(cancelWrap, new LinearLayout.LayoutParams(0, dp(act, 58), 1f));
        btns.addView(contact, new LinearLayout.LayoutParams(0, dp(act, 58), 1.35f));

        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bLp.topMargin = dp(act, 6);
        col.addView(btns, bLp);

        // ---------- দেখানো + ওপেনিং অ্যানিমেশন ----------
        d.setContentView(root);
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface di) {
                dotPulse.cancel();
            }
        });
        Window w = d.getWindow();
        if (w != null) w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        root.setAlpha(0f);
        root.setScaleX(0.86f);
        root.setScaleY(0.86f);
        d.show();
        if (w != null) {
            int width = (int) (act.getResources().getDisplayMetrics().widthPixels * 0.95f);
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        root.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(380)
                .setInterpolator(new OvershootInterpolator(1.1f)).start();
    }

    // ------------------------------ ছোট সাহায্যকারী ------------------------------

    private static View makeToggle(final Activity act) {
        final boolean[] on = new boolean[]{false};
        final FrameLayout pill = new FrameLayout(act);
        pill.setBackground(shape(0xFF14161F, dp(act, 12), dp(act, 1), 0x55FFFFFF));
        final View knob = new View(act);
        GradientDrawable kd = new GradientDrawable();
        kd.setShape(GradientDrawable.OVAL);
        kd.setColor(0xFFB8BBC6);
        knob.setBackground(kd);
        final FrameLayout.LayoutParams kp = new FrameLayout.LayoutParams(dp(act, 16), dp(act, 16));
        kp.gravity = Gravity.CENTER_VERTICAL | Gravity.LEFT;
        kp.leftMargin = dp(act, 4);
        pill.addView(knob, kp);
        pill.setLayoutParams(new LinearLayout.LayoutParams(dp(act, 44), dp(act, 24)));
        pill.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                on[0] = !on[0];
                kp.gravity = Gravity.CENTER_VERTICAL | (on[0] ? Gravity.RIGHT : Gravity.LEFT);
                kp.leftMargin = on[0] ? 0 : dp(act, 4);
                kp.rightMargin = on[0] ? dp(act, 4) : 0;
                knob.setLayoutParams(kp);
                pill.setBackground(shape(0xFF14161F, dp(act, 12), dp(act, 1),
                        on[0] ? PRIMARY : 0x55FFFFFF));
                act.getSharedPreferences("tk_dialog", 0).edit().putBoolean("hide", on[0]).apply();
            }
        });
        return pill;
    }

    private static LinearLayout btnRow(Context c, int icon, String label, int color) {
        LinearLayout b = new LinearLayout(c);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER);
        b.addView(new IconView(c, icon, color), new LinearLayout.LayoutParams(dp(c, 18), dp(c, 18)));
        TextView t = text(c, label, 13, color);
        t.setLetterSpacing(0.08f);
        t.setPadding(dp(c, 8), 0, 0, 0);
        b.addView(t);
        return b;
    }

    /** চাপ দিলে বাটন একটু ছোট হয়ে আবার ফিরে আসে */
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

    private static GradientDrawable shape(int fill, int radius, int strokeW, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radius);
        if (strokeW > 0) g.setStroke(strokeW, strokeColor);
        return g;
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    private static Bitmap loadAsset(Context c, String name) {
        try {
            InputStream is = c.getAssets().open(name);
            Bitmap b = BitmapFactory.decodeStream(is);
            is.close();
            return b;
        } catch (Throwable t) {
            return null;
        }
    }

    static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    static float dpf(Context c, float v) {
        return v * c.getResources().getDisplayMetrics().density;
    }

    // ------------------------------ ঘুরতে থাকা নিয়ন বর্ডার + গ্লো ------------------------------
    static class GlowBox extends FrameLayout {
        private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokeP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Matrix mx = new Matrix();
        private SweepGradient sweep;
        private ValueAnimator anim;
        private float phase = 0f;

        private final int[] colors;
        private final int fillTop, fillBottom, duration;
        private final float radius, strokeW, inset, glow, spread;
        private final boolean oval;

        GlowBox(Context c, int[] colors, int fillTop, int fillBottom, float radius,
                float strokeW, float inset, boolean oval, float glow, float spread, int duration) {
            super(c);
            this.colors = colors;
            this.fillTop = fillTop;
            this.fillBottom = fillBottom;
            this.radius = radius;
            this.strokeW = strokeW;
            this.inset = inset;
            this.oval = oval;
            this.glow = glow;
            this.spread = spread;
            this.duration = duration;
            setWillNotDraw(false);
            fillP.setStyle(Paint.Style.FILL);
            strokeP.setStyle(Paint.Style.STROKE);
            strokeP.setStrokeWidth(strokeW);
            glowP.setStyle(Paint.Style.STROKE);
        }

        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            rect.set(inset, inset, w - inset, h - inset);
            sweep = new SweepGradient(w / 2f, h / 2f, colors, null);
            strokeP.setShader(sweep);
            glowP.setShader(sweep);
            fillP.setShader(new LinearGradient(0, rect.top, 0, rect.bottom,
                    fillTop, fillBottom, Shader.TileMode.CLAMP));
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

            drawShape(c, fillP);

            // শ্বাস নেওয়ার মতো গ্লো (৩ বার জ্বলে-নেভে প্রতি ঘূর্ণনে)
            float pulse = 0.6f + 0.4f * (float) Math.sin(phase * 2 * Math.PI * 3);
            for (int i = 6; i >= 1; i--) {
                glowP.setStrokeWidth(strokeW + i * spread);
                glowP.setAlpha((int) (255 * glow * pulse * 0.08f));
                drawShape(c, glowP);
            }
            drawShape(c, strokeP);
        }

        private void drawShape(Canvas c, Paint p) {
            if (oval) c.drawOval(rect, p);
            else c.drawRoundRect(rect, radius, radius, p);
        }
    }

    // ------------------------------ আইকন (X, প্লেন, টিক) ------------------------------
    static class IconView extends View {
        static final int CLOSE = 0, SEND = 2, CHECK = 3;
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
            if (type == CLOSE) {
                c.drawLine(w * .2f, h * .2f, w * .8f, h * .8f, p);
                c.drawLine(w * .8f, h * .2f, w * .2f, h * .8f, p);
            } else if (type == CHECK) {
                Path pa = new Path();
                pa.moveTo(w * .15f, h * .55f);
                pa.lineTo(w * .40f, h * .78f);
                pa.lineTo(w * .85f, h * .25f);
                c.drawPath(pa, p);
            } else {
                Path pa = new Path();
                pa.moveTo(w * .1f, h * .45f);
                pa.lineTo(w * .9f, h * .1f);
                pa.lineTo(w * .55f, h * .9f);
                pa.lineTo(w * .45f, h * .58f);
                pa.close();
                c.drawPath(pa, p);
            }
        }
    }
}
