package com.tk.dialog;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.InputStream;

/**
 * TK Mod Dialog - কোনো XML/resource লাগে না, সব কোড দিয়ে আঁকা।
 * লোগো আসে APK এর assets/logo.png থেকে (ঐচ্ছিক: assets/banner.png)।
 *
 * ব্যবহার: ModDialog.show(activity);
 */
public class ModDialog {

    // =====================  এখানে শুধু নিজের তথ্য বদলান  =====================
    static final String TITLE        = "TK STORE";                 // উপরের বড় নাম
    static final String SUBTITLE     = "modded by TK";             // নামের নিচের সবুজ লেখা
    static final String CARD_TITLE   = "MODS";                     // কার্ডের বড় লেখা
    static final String CARD_SUB     = "PREMIUM FEATURES";         // কার্ডের নিচের লেখা
    static final String CANCEL_TEXT  = "CANCEL";
    static final String CONTACT_TEXT = "CONTACT ADMIN";
    static final String HIDE_TEXT    = "Don't show again";
    static final String CONTACT_URL  = "https://t.me/your_channel"; // আপনার চ্যানেল/অ্যাডমিন লিংক
    static final String LOGO_FILE    = "logo.png";                 // assets ফোল্ডারে
    static final String BANNER_FILE  = "banner.png";               // assets ফোল্ডারে (না থাকলে দেখাবে না)
    // কার্ডে চাপ দিলে যে লিস্ট খুলবে (খালি রাখলে লিস্ট খুলবে না)
    static final String[] FEATURES = {
            "Feature 1",
            "Feature 2",
            "Feature 3"
    };
    // ==========================================================================

    static final int GREEN = Color.parseColor("#39E639");
    static final int LIME  = Color.parseColor("#9BE31B");
    static final int CARD  = Color.parseColor("#1A1A1A");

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

        // ---------- মূল বক্স ----------
        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(act, 16), dp(act, 16), dp(act, 16), dp(act, 16));
        root.setBackground(shape(Color.BLACK, dp(act, 26), dp(act, 2), Color.WHITE));

        // ---------- হেডার: লোগো + নাম + ব্যানার ----------
        LinearLayout header = new LinearLayout(act);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout logoWrap = new LinearLayout(act);
        logoWrap.setPadding(dp(act, 3), dp(act, 3), dp(act, 3), dp(act, 3));
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(Color.BLACK);
        ring.setStroke(dp(act, 3), LIME);
        logoWrap.setBackground(ring);
        ImageView logo = new ImageView(act);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Bitmap lb = loadAsset(act, LOGO_FILE);
        if (lb != null) logo.setImageBitmap(lb);
        logo.setOutlineProvider(new ViewOutlineProvider() {
            public void getOutline(View v, Outline o) {
                o.setOval(0, 0, v.getWidth(), v.getHeight());
            }
        });
        logo.setClipToOutline(true);
        logoWrap.addView(logo, new LinearLayout.LayoutParams(dp(act, 48), dp(act, 48)));
        header.addView(logoWrap);

        LinearLayout names = new LinearLayout(act);
        names.setOrientation(LinearLayout.VERTICAL);
        names.setPadding(dp(act, 12), 0, 0, 0);
        names.addView(text(act, TITLE, 17, Color.WHITE));
        names.addView(text(act, SUBTITLE, 12, GREEN));
        header.addView(names, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Bitmap bb = loadAsset(act, BANNER_FILE);
        if (bb != null) {
            FrameLayout bw = new FrameLayout(act);
            bw.setPadding(dp(act, 2), dp(act, 2), dp(act, 2), dp(act, 2));
            bw.setBackground(shape(Color.BLACK, dp(act, 22), dp(act, 2), GREEN));
            ImageView banner = new ImageView(act);
            banner.setScaleType(ImageView.ScaleType.CENTER_CROP);
            banner.setImageBitmap(bb);
            banner.setOutlineProvider(new ViewOutlineProvider() {
                public void getOutline(View v, Outline o) {
                    o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(v.getContext(), 20));
                }
            });
            banner.setClipToOutline(true);
            bw.addView(banner, new FrameLayout.LayoutParams(dp(act, 130), dp(act, 46)));
            header.addView(bw);
        }
        root.addView(header);

        // ---------- ছোট টগল (আর দেখাবেন না) ----------
        LinearLayout toggleRow = new LinearLayout(act);
        toggleRow.setOrientation(LinearLayout.HORIZONTAL);
        toggleRow.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        TextView hideTv = text(act, HIDE_TEXT, 11, Color.GRAY);
        hideTv.setPadding(0, 0, dp(act, 8), 0);
        toggleRow.addView(hideTv);
        toggleRow.addView(makeToggle(act));
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        trLp.topMargin = dp(act, 8);
        root.addView(toggleRow, trLp);

        // ---------- MODS কার্ড ----------
        final LinearLayout card = new LinearLayout(act);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(act, 14), dp(act, 14), dp(act, 14), dp(act, 14));
        card.setBackground(shape(CARD, dp(act, 22), 0, 0));

        LinearLayout cardTop = new LinearLayout(act);
        cardTop.setOrientation(LinearLayout.HORIZONTAL);
        cardTop.setGravity(Gravity.CENTER_VERTICAL);

        ImageView cardLogo = new ImageView(act);
        cardLogo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (lb != null) cardLogo.setImageBitmap(lb);
        cardTop.addView(cardLogo, new LinearLayout.LayoutParams(dp(act, 60), dp(act, 60)));

        LinearLayout cardTexts = new LinearLayout(act);
        cardTexts.setOrientation(LinearLayout.VERTICAL);
        cardTexts.setGravity(Gravity.CENTER);
        TextView ct = text(act, CARD_TITLE, 22, Color.WHITE);
        ct.setGravity(Gravity.CENTER);
        TextView cs = text(act, CARD_SUB, 13, LIME);
        cs.setGravity(Gravity.CENTER);
        cardTexts.addView(ct);
        cardTexts.addView(cs);
        cardTop.addView(cardTexts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final IconView chevron = new IconView(act, IconView.CHEVRON, GREEN);
        cardTop.addView(chevron, new LinearLayout.LayoutParams(dp(act, 24), dp(act, 24)));
        card.addView(cardTop);

        final LinearLayout list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setVisibility(View.GONE);
        list.setPadding(dp(act, 8), dp(act, 10), dp(act, 8), 0);
        for (int i = 0; i < FEATURES.length; i++) {
            TextView f = text(act, "\u2022  " + FEATURES[i], 14, Color.WHITE);
            f.setPadding(0, dp(act, 4), 0, dp(act, 4));
            list.addView(f);
        }
        card.addView(list);

        if (FEATURES.length > 0) {
            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    boolean open = list.getVisibility() == View.VISIBLE;
                    list.setVisibility(open ? View.GONE : View.VISIBLE);
                    chevron.setRotation(open ? 0f : 180f);
                }
            });
        } else {
            chevron.setVisibility(View.INVISIBLE);
        }

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = dp(act, 8);
        root.addView(card, cardLp);

        // ---------- নিচের দুই বাটন ----------
        LinearLayout btns = new LinearLayout(act);
        btns.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout cancel = makeButton(act, IconView.CLOSE, CANCEL_TEXT);
        cancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
            }
        });
        LinearLayout contact = makeButton(act, IconView.SEND, CONTACT_TEXT);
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

        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, dp(act, 50), 1f);
        l1.rightMargin = dp(act, 6);
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0, dp(act, 50), 1.3f);
        l2.leftMargin = dp(act, 6);
        btns.addView(cancel, l1);
        btns.addView(contact, l2);

        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bLp.topMargin = dp(act, 14);
        root.addView(btns, bLp);

        // ---------- দেখানো ----------
        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        d.show();
        if (w != null) {
            int width = (int) (act.getResources().getDisplayMetrics().widthPixels * 0.92f);
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    // ------------------------------ ছোট সাহায্যকারী ------------------------------

    private static View makeToggle(final Activity act) {
        final boolean[] on = new boolean[]{false};
        final FrameLayout pill = new FrameLayout(act);
        pill.setBackground(shape(Color.parseColor("#222222"), dp(act, 12), dp(act, 2), Color.GRAY));
        final View knob = new View(act);
        GradientDrawable kd = new GradientDrawable();
        kd.setShape(GradientDrawable.OVAL);
        kd.setColor(Color.LTGRAY);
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
                pill.setBackground(shape(Color.parseColor("#222222"), dp(act, 12), dp(act, 2),
                        on[0] ? GREEN : Color.GRAY));
                act.getSharedPreferences("tk_dialog", 0).edit().putBoolean("hide", on[0]).apply();
            }
        });
        return pill;
    }

    private static LinearLayout makeButton(Context c, int icon, String label) {
        LinearLayout b = new LinearLayout(c);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER);
        b.setBackground(shape(Color.parseColor("#0B0B0B"), dp(c, 18), dp(c, 2), GREEN));
        b.addView(new IconView(c, icon, GREEN), new LinearLayout.LayoutParams(dp(c, 20), dp(c, 20)));
        TextView t = text(c, label, 13, GREEN);
        t.setPadding(dp(c, 8), 0, 0, 0);
        b.addView(t);
        return b;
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

    // ------------------------------ আইকন (X, তীর, প্লেন) ------------------------------
    static class IconView extends View {
        static final int CLOSE = 0, CHEVRON = 1, SEND = 2;
        private final int type;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        IconView(Context c, int type, int color) {
            super(c);
            this.type = type;
            p.setColor(color);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(c, 2.2f));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
        }

        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            if (type == CLOSE) {
                c.drawLine(w * .2f, h * .2f, w * .8f, h * .8f, p);
                c.drawLine(w * .8f, h * .2f, w * .2f, h * .8f, p);
            } else if (type == CHEVRON) {
                Path pa = new Path();
                pa.moveTo(w * .2f, h * .35f);
                pa.lineTo(w * .5f, h * .65f);
                pa.lineTo(w * .8f, h * .35f);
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
