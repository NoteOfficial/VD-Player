package com.mrtk.core;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.view.*;
import android.widget.Toast;
import java.io.InputStream;
import org.json.*;

/**
 * হালকা গ্র্যাডিয়েন্ট কার্ড (টিল→বেগুনি→সাদা), গোল লোগো-ব্যাজ, মুকুট, সোনালি ট্যাগ,
 * চারকোণে ছোট আইকন-চিপ আর হার্টবিট লাইন, নিচে গ্র্যাডিয়েন্ট বাটন — রেফারেন্স ছবি অনুযায়ী।
 */
public class TKPanel extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF btn = new RectF();
    private final JSONObject cfg;
    private final JSONArray list;
    private final int rows;
    private final long born = System.currentTimeMillis();
    private final java.util.List<float[]> taps = new java.util.ArrayList<float[]>();
    private Bitmap appIcon, ownerIcon;
    private float scale, ox, oy, t;
    private boolean pressed;

    private int cardTopC, cardMidC, cardBotC, ink, sub, glowA, glowB, pageBg, pillA, pillB;

    private TKPanel(Context c, JSONObject json) {
        super(c);
        cfg = json;
        JSONArray a = cfg.optJSONArray("items");
        list = a != null ? a : new JSONArray();
        rows = Math.max(1, Math.min(list.length(), 6));
        theme(cfg.optInt("skin", 0));
        try { appIcon = iconToBitmap(c.getPackageManager().getApplicationIcon(c.getPackageName())); } catch (Throwable ignored) {}
        try {
            InputStream in = c.getAssets().open("mrtklogo.png");
            ownerIcon = BitmapFactory.decodeStream(in);
            in.close();
        } catch (Throwable ignored) {}
    }

    private void theme(int k) {
        if (k == 1) {            // সাদা
            cardTopC = 0xFFFFFFFF; cardMidC = 0xFFF3F5FA; cardBotC = 0xFFFFFFFF;
            ink = 0xFF1C2230; sub = 0xFF6B7280; glowA = 0xFF2BC8C0; glowB = 0xFF6C63E8;
            pageBg = 0xFF11151F; pillA = 0xFFFFE2A8; pillB = 0xFFE8A93C;
        } else if (k == 2) {      // কালো
            cardTopC = 0xFF1B2030; cardMidC = 0xFF14182A; cardBotC = 0xFF0C0E18;
            ink = 0xFFF1F3FA; sub = 0xFF9BA3BE; glowA = 0xFF36E6D6; glowB = 0xFF8C7BFF;
            pageBg = 0xFF000000; pillA = 0xFFFFE2A8; pillB = 0xFFCB8B2A;
        } else {                  // রেফারেন্স (টিল-বেগুনি হালকা)
            cardTopC = 0xFFBDEFE7; cardMidC = 0xFFD9CEF7; cardBotC = 0xFFFAFAFD;
            ink = 0xFF202436; sub = 0xFF70768C; glowA = 0xFF31D6C4; glowB = 0xFF7A6AEE;
            pageBg = 0xFF0B1320; pillA = 0xFFFFE3A8; pillB = 0xFFE2A53B;
        }
    }

    private Bitmap iconToBitmap(Drawable d) {
        int s = 160;
        Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        d.setBounds(0, 0, s, s);
        d.draw(new Canvas(b));
        return b;
    }

    static Dialog open(Activity a, JSONObject j) {
        Dialog d = new Dialog(a, android.R.style.Theme_Translucent_NoTitleBar);
        d.setContentView(new TKPanel(a, j));
        d.setCancelable(false);
        d.getWindow().setBackgroundDrawable(new ColorDrawable(0));
        d.getWindow().setLayout(-1, -1);
        d.show();
        return d;
    }

    @Override protected void onDraw(Canvas c) {
        t = (System.currentTimeMillis() - born) / 1000f;

        float cardTop = 132, badgeCy = cardTop + 92, badgeR = 72, ringR = 94;
        float crownCy = badgeCy - badgeR - 40;
        float pillY = badgeCy + badgeR + 46;
        float titleY = pillY + 62;
        float subY = titleY + 36;
        float itemsY = subY + 58;
        float itemSpacing = 56;
        float itemsEnd = itemsY + (rows - 1) * itemSpacing;
        float btnTop = itemsEnd + 66, btnH = 78;
        float cardBottom = btnTop + btnH + 40;

        float contentTop = crownCy - 44, contentBottom = cardBottom + 26;
        float contentH = contentBottom - contentTop, centerY = (contentTop + contentBottom) / 2f;
        scale = Math.min(getWidth() / 680f, getHeight() / (contentH + 36));
        ox = getWidth() / 2f - 576 * scale;
        oy = getHeight() / 2f - centerY * scale;

        int dim = (int) (255 * Math.max(0, Math.min(0.92, cfg.optDouble("dim", 0.55))));
        c.drawColor(blend(pageBg, dim));
        c.save();
        c.translate(ox, oy);
        c.scale(scale, scale);

        RectF card = new RectF(276, cardTop, 876, cardBottom);
        cardShadow(c, card);
        cardFill(c, card);
        corners(c, card, badgeCy);
        ring(c, badgeCy, ringR);
        sparkles(c, badgeCy, ringR);
        pedestal(c, badgeCy, badgeR);
        logoCircle(c, badgeCy, badgeR);
        crown(c, crownCy);
        pill(c, pillY);
        title(c, titleY);
        subtitle(c, subY);
        for (int i = 0; i < rows; i++) itemRow(c, itemsY + i * itemSpacing, i);
        actionBtn(c, btnTop, btnH);
        ripples(c);
        c.restore();
        postInvalidateOnAnimation();
    }

    // ---------- কার্ড ----------
    private void cardShadow(Canvas c, RectF r) {
        for (int i = 10; i > 0; i--) {
            solid(blend(Color.BLACK, (int) (3.2f * i)));
            RectF s = new RectF(r.left - i, r.top - i * .4f, r.right + i, r.bottom + i * 1.6f);
            c.drawRoundRect(s, 46, 46, p);
        }
        for (int i = 8; i > 0; i--) {
            solid(blend(glowA, (int) (2.6f * i)));
            c.drawRoundRect(new RectF(r.left - i * 1.4f, r.bottom - 40, r.left + 60, r.bottom + i * 1.4f), 30, 30, p);
            solid(blend(glowB, (int) (2.6f * i)));
            c.drawRoundRect(new RectF(r.right - 60, r.bottom - 40, r.right + i * 1.4f, r.bottom + i * 1.4f), 30, 30, p);
        }
    }

    private void cardFill(Canvas c, RectF r) {
        fill(r.left, r.top, r.right, r.bottom * .55f + r.top * .45f, cardTopC, cardMidC);
        c.drawRoundRect(r, 46, 46, p);
        solid(Color.WHITE); p.setShader(new LinearGradient(r.left, r.top + (r.bottom - r.top) * .4f,
                r.left, r.bottom, 0x00FFFFFF, cardBotC, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, 46, 46, p);
        stroke(c, r, 46, 2, new LinearGradient(r.left, r.top, r.right, r.bottom, blend(Color.WHITE, 235), blend(glowB, 70), Shader.TileMode.CLAMP), 255);
    }

    // চার কোণে ছোট আইকন-চিপ ও হার্টবিট লাইন
    private void corners(Canvas c, RectF r, float midY) {
        iconChip(c, r.left + 86, midY - 66, 0, wave(2.4f));
        iconChip(c, r.right - 86, midY - 66, 1, wave(2.2f, 1));
        iconChip(c, r.left + 62, midY + 58, 2, wave(2.6f, 2));
        iconChip(c, r.right - 62, midY + 58, 3, wave(2.1f, 3));
        heartbeat(c, r.left + 40, midY + 2, 170, true);
        heartbeat(c, r.right - 40, midY + 2, 170, false);
    }

    private void iconChip(Canvas c, float x, float y, int glyph, float bob) {
        c.save();
        c.translate(x, y + bob * 3);
        solid(blend(Color.WHITE, 235));
        c.drawRoundRect(new RectF(-24, -24, 24, 24), 14, 14, p);
        solid(blend(glowA, 40)); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2);
        c.drawRoundRect(new RectF(-24, -24, 24, 24), 14, 14, p); p.setStyle(Paint.Style.FILL);
        solid(blend(glowB, 230));
        if (glyph == 0) c.drawPath(poly(-7, -11, -7, 11, 11, 0), p);                          // প্লে
        else if (glyph == 1) {                                                               // ছবি
            c.drawRoundRect(new RectF(-11, -9, 11, 9), 2, 2, p);
            solid(blend(Color.WHITE, 235)); c.drawCircle(-4, -3, 2.6f, p);
            solid(blend(glowB, 230)); c.drawPath(poly(-9, 7, -1, -1, 4, 4, 9, -2, 9, 7), p);
        } else if (glyph == 2) {                                                              // গিয়ার
            c.drawCircle(0, 0, 6, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3.4f);
            for (int i = 0; i < 6; i++) {
                double ang = i * Math.PI / 3;
                c.drawLine((float) Math.cos(ang) * 7, (float) Math.sin(ang) * 7,
                        (float) Math.cos(ang) * 12, (float) Math.sin(ang) * 12, p);
            }
            p.setStyle(Paint.Style.FILL);
        } else {                                                                              // চ্যাট
            c.drawRoundRect(new RectF(-11, -8, 11, 6), 7, 7, p);
            c.drawPath(poly(-5, 6, -5, 12, 1, 6), p);
            solid(blend(Color.WHITE, 235));
            c.drawCircle(-5, -1, 1.6f, p); c.drawCircle(0, -1, 1.6f, p); c.drawCircle(5, -1, 1.6f, p);
        }
        c.restore();
    }

    private void heartbeat(Canvas c, float x, float y, float len, boolean toRight) {
        int dir = toRight ? 1 : -1;
        Path hb = new Path();
        hb.moveTo(x, y);
        float seg = len / 7f;
        float[] amp = {0, 0, -10, 22, -16, 0, 0};
        for (int i = 1; i < amp.length; i++) hb.lineTo(x + dir * seg * i, y + amp[i]);
        solid(blend(glowA, 110 + (int) (wave(2.6f) * 60)));
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f);
        c.drawPath(hb, p);
        p.setStyle(Paint.Style.FILL);
        solid(blend(glowB, 160)); c.drawCircle(x + dir * len, y, 3.4f, p);
    }

    // ব্যাজের চারপাশে ঘোরা রংধনু আভা
    private void ring(Canvas c, float cy, float r) {
        SweepGradient s = new SweepGradient(576, cy, new int[]{glowA, glowB, pillB, glowA}, null);
        Matrix m = new Matrix();
        m.setRotate(t * 46, 576, cy);
        s.setLocalMatrix(m);
        solid(Color.WHITE); p.setShader(s); p.setAlpha(150);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(5 + wave(3) * 1.4f);
        c.drawCircle(576, cy, r, p);
        p.setStyle(Paint.Style.FILL);
        for (int i = 6; i > 0; i--) {
            solid(blend(glowB, 5 * i));
            c.drawCircle(576, cy, r + i * 2.4f, p);
        }
    }

    private void sparkles(Canvas c, float cy, float r) {
        float s1 = 15 + wave(3) * 3, s2 = 9 + wave(3.4f, 1) * 2.4f;
        solid(blend(Color.WHITE, 235));
        c.save(); c.translate(576 + r + 6, cy + r * .5f); c.rotate(wave(1.6f) * 18); c.drawPath(star(s1), p); c.restore();
        solid(blend(pillA, 235));
        c.save(); c.translate(576 - r - 2, cy - r * .55f); c.rotate(wave(1.9f, 1) * 20); c.drawPath(star(s2), p); c.restore();
    }

    private void pedestal(Canvas c, float cy, float r) {
        float by = cy + r - 6;
        for (int i = 0; i < 3; i++) {
            float w = r * 1.5f - i * 16, h = 14 - i * 2, yy = by + 10 + i * 11;
            fill(576 - w, yy, 576 + w, yy, blend(Color.WHITE, 235 - i * 40), blend(glowB, 40 + i * 20));
            c.drawOval(new RectF(576 - w, yy - h / 2, 576 + w, yy + h / 2), p);
        }
    }

    private void logoCircle(Canvas c, float cy, float r) {
        float bob = wave(1.6f) * 4;
        c.save();
        c.translate(576, cy + bob);
        fill(-r, -r, r, r, pillA, pillB);
        c.drawCircle(0, 0, r + 6, p);
        solid(0xFF11141F); c.drawCircle(0, 0, r, p);

        float cyc = t % 5f;
        boolean showOwner = cyc > 2.5f;
        float f = showOwner ? ease((cyc - 2.5f) / .5f) : ease((2.5f - cyc) / .5f);
        if (cyc > 4.6f) f = ease((5f - cyc) / .4f);
        c.save();
        c.clipPath(circlePath(0, 0, r - 5));
        Bitmap bmp = showOwner ? ownerIcon : appIcon;
        if (bmp != null) {
            c.save();
            c.scale(f, f);
            c.drawBitmap(bmp, null, new RectF(-r + 4, -r + 4, r - 4, r - 4), p);
            c.restore();
        } else {
            fill(-r, -r, r, r, glowA, glowB);
            c.drawCircle(0, 0, r - 5, p);
        }
        c.restore();
        solid(blend(Color.WHITE, 90)); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2);
        c.drawCircle(0, 0, r, p); p.setStyle(Paint.Style.FILL);
        c.restore();
    }

    private void crown(Canvas c, float cy) {
        float pop = ease((t - .2f) / .5f);
        c.save();
        c.translate(576, cy + wave(2f) * 4);
        c.rotate(wave(1.7f) * 4);
        c.scale(.62f * pop, .62f * pop);
        fill(-52, -40, 52, 32, 0xFFFFE9A8, 0xFFC9962B);
        c.drawPath(crownPath(0), p);
        solid(0xFFD9A635); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3);
        c.drawPath(crownPath(0), p); p.setStyle(Paint.Style.FILL);
        solid(0xFFFFF3CF);
        for (int[] d : new int[][]{{-52, -4}, {-34, -24}, {0, -40}, {34, -24}, {52, -4}})
            c.drawCircle(d[0], d[1], d[1] == -40 ? 8f : 6.2f, p);
        solid(blend(glowB, 235)); c.drawPath(poly(0, -2, 7, 8, 0, 22, -7, 8), p);
        c.restore();
    }

    private void pill(Canvas c, float y) {
        float w = 118, h = 32;
        RectF r = new RectF(576 - w, y - h, 576 + w, y + h);
        for (int i = 5; i > 0; i--) stroke(c, r, h, i * 3, null, 10 * i);
        fill(r.left, 0, r.right, 0, pillA, pillB);
        c.drawRoundRect(r, h, h, p);
        solid(blend(Color.WHITE, 110)); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2);
        c.drawRoundRect(r, h, h, p); p.setStyle(Paint.Style.FILL);
        String s = cfg.optString("ribbon", "MOD APK");
        words(s, 20, true, w * 1.7f);
        solid(0xFF5B3C12);
        c.drawText(s, 576, y + 7, p);
    }

    private void title(Canvas c, float y) {
        String s = cfg.optString("headline", "New Update Available");
        words(s, 44, true, 560);
        solid(blend(Color.BLACK, 35));
        c.drawText(s, 576, y + 3, p);
        solid(ink);
        c.drawText(s, 576, y, p);
    }

    private void subtitle(Canvas c, float y) {
        String s = cfg.optString("subline", "");
        if (s.length() == 0) return;
        words(s, 24, false, 500);
        solid(sub);
        c.drawText(s, 576, y, p);
    }

    private void itemRow(Canvas c, float y, int i) {
        float in = ease((t - 0.3f - i * 0.1f) / 0.4f);
        c.save();
        c.translate((1 - in) * 70, 0);
        solid(blend(sub, 180));
        c.drawCircle(338, y - 7, 3.4f, p);
        c.translate(380, y);
        float beat = 1 + wave(3.3f, i * 1.4f) * .08f;
        c.scale(beat, beat);
        itemGlyph(c, i % 4);
        c.restore();
        String s = list.optString(i);
        words(s, 27, false, 420);
        solid(ink);
        p.setAlpha((int) (255 * in));
        p.setTextAlign(Paint.Align.LEFT);
        c.drawText(s, 414, y + 8, p);
    }

    private void itemGlyph(Canvas c, int k) {
        solid(blend(glowA, 36)); c.drawCircle(0, 0, 20, p);
        if (k == 0) { solid(0xFFF5B301); c.drawPath(star(13), p); }
        else if (k == 1) {
            fill(-13, -13, 13, 13, 0xFF6FB7FF, 0xFF3C6FE8);
            c.drawPath(shield(16), p);
            solid(Color.WHITE); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.6f);
            c.drawLines(new float[]{-6, 0, -1.5f, 5, -1.5f, 5, 7, -6}, p); p.setStyle(Paint.Style.FILL);
        } else if (k == 2) {
            solid(0xFFF5C33B);
            c.drawPath(poly(2, -14, -8, 2, -1, 2, -4, 14, 9, -3, 1, -3), p);
        } else {
            fill(-12, -12, 12, 12, 0xFF49D6C6, 0xFF2E9E92);
            c.drawCircle(0, 0, 11, p);
            solid(Color.WHITE); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.4f);
            c.drawLines(new float[]{-4.5f, 0.5f, -1, 4, -1, 4, 6, -5}, p); p.setStyle(Paint.Style.FILL);
        }
    }

    private void actionBtn(Canvas c, float top, float h) {
        float k = pressed ? .96f : 1 + wave(3.2f) * .012f;
        btn.set(306, top, 846, top + h);
        c.save();
        c.scale(k, k, 576, top + h / 2);
        for (int i = 8; i > 0; i--) {
            solid(blend(glowA, 3 * i));
            c.drawRoundRect(new RectF(btn.left - i, btn.top - i * .3f, 576, btn.bottom + i), h / 2 + i, h / 2 + i, p);
            solid(blend(glowB, 3 * i));
            c.drawRoundRect(new RectF(576, btn.top - i * .3f, btn.right + i, btn.bottom + i), h / 2 + i, h / 2 + i, p);
        }
        fill(btn.left, 0, btn.right, 0, glowA, glowB);
        c.drawRoundRect(btn, h / 2, h / 2, p);
        fill(0, btn.top, 0, btn.top + h * .5f, blend(Color.WHITE, 90), blend(Color.WHITE, 0));
        c.drawRoundRect(new RectF(btn.left + 6, btn.top + 5, btn.right - 6, btn.top + h * .5f), h / 2 - 6, h / 2 - 6, p);
        String s = cfg.optString("action", "UPDATE NOW");
        words(s, 28, true, 360);
        float half = p.measureText(s) / 2;
        solid(Color.WHITE); p.setShadowLayer(5, 0, 2, 0x552B3A6B);
        c.drawText(s, 562, top + h / 2 + 9, p);
        float ax = 562 + half + 28, ay = top + h / 2;
        solid(Color.WHITE);
        c.drawRect(ax - 3, ay - 10, ax + 3, ay + 5, p);
        c.drawPath(poly(ax - 9, ay + 3, ax + 9, ay + 3, ax, ay + 14), p);
        c.restore();
    }

    // ---------- টাস করলেই কাচ ভাঙার ইফেক্ট ----------
    private void ripples(Canvas c) {
        for (int i = taps.size() - 1; i >= 0; i--) {
            float[] r = taps.get(i);
            float age = t - r[2];
            if (age > 0.55f) { taps.remove(i); continue; }
            float f = age / 0.55f, e = 1 - (1 - f) * (1 - f);
            float x = r[0], y = r[1], seed = r[3];
            solid(Color.WHITE); p.setAlpha((int) (210 * (1 - f) * (1 - f)));
            c.drawCircle(x, y, 16 * (1 - f * .5f) + 3, p);
            p.setStyle(Paint.Style.STROKE);
            for (int k = 0; k < 9; k++) {
                double ang = Math.toRadians(seed + k * 40 + (k % 2) * 14);
                float len = 14 + e * (78 + (k % 3) * 14);
                float mx = x + (float) Math.cos(ang) * len * .55f + (float) Math.sin(ang * 3) * 6;
                float my = y + (float) Math.sin(ang) * len * .55f + (float) Math.cos(ang * 3) * 6;
                float ex = x + (float) Math.cos(ang) * len, ey = y + (float) Math.sin(ang) * len;
                solid(k % 2 == 0 ? glowA : glowB);
                p.setAlpha((int) (175 * (1 - f)));
                p.setStrokeWidth(2.6f * (1 - f) + .6f);
                Path crack = poly(x, y, mx, my);
                crack.lineTo(ex, ey);
                c.drawPath(crack, p);
            }
            p.setStyle(Paint.Style.FILL);
            for (int k = 0; k < 7; k++) {
                double ang = Math.toRadians(seed * 1.7 + k * 51);
                float dist = e * (26 + (k % 4) * 11);
                float px = x + (float) Math.cos(ang) * dist, py = y + (float) Math.sin(ang) * dist - e * 14;
                solid(k % 2 == 0 ? glowA : Color.WHITE);
                p.setAlpha((int) (200 * (1 - f)));
                float sz = (1 - f) * (3.2f + k % 3);
                c.save();
                c.translate(px, py);
                c.rotate((float) ang * 60 + f * 180);
                c.drawRect(-sz, -sz * .5f, sz, sz * .5f, p);
                c.restore();
            }
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float lx = (e.getX() - ox) / scale, ly = (e.getY() - oy) / scale;
        boolean hit = btn.contains(lx, ly);
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            pressed = hit;
            taps.add(new float[]{lx, ly, t, (lx * 7 + ly * 13) % 360});
        } else if (e.getAction() == MotionEvent.ACTION_UP) {
            if (pressed && hit) {
                try {
                    getContext().startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(cfg.optString("link"))));
                } catch (Exception x) {
                    Toast.makeText(getContext(), "লিংক খোলা যায়নি", Toast.LENGTH_SHORT).show();
                }
            }
            pressed = false;
        } else if (e.getAction() == MotionEvent.ACTION_CANCEL) pressed = false;
        return true;
    }

    // ---------- সাহায্যকারী ----------
    private float wave(float speed) { return (float) Math.sin(t * speed); }
    private float wave(float speed, float shift) { return (float) Math.sin(t * speed + shift); }
    private static float ease(float x) { x = Math.max(0, Math.min(1, x)) - 1; return x * x * (2.6f * x + 1.6f) + 1; }
    private int blend(int color, int alpha) { return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0x00FFFFFF); }
    private void solid(int color) { p.reset(); p.setAntiAlias(true); p.setColor(color); }
    private void fill(float x1, float y1, float x2, float y2, int a, int b) {
        solid(Color.WHITE); p.setShader(new LinearGradient(x1, y1, x2, y2, a, b, Shader.TileMode.CLAMP));
    }
    private void stroke(Canvas c, RectF r, float rad, float width, Shader s, int alpha) {
        solid(Color.WHITE); p.setShader(s); p.setAlpha(alpha);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(width);
        c.drawRoundRect(r, rad, rad, p); p.setStyle(Paint.Style.FILL);
    }
    private void words(String s, float size, boolean bold, float max) {
        solid(Color.WHITE); p.setTextSize(size); p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-medium", bold ? Typeface.BOLD : Typeface.NORMAL));
        float w = p.measureText(s);
        if (w > max) p.setTextSize(size * max / w);
    }
    private Path circlePath(float cx, float cy, float r) {
        Path q = new Path(); q.addCircle(cx, cy, r, Path.Direction.CW); return q;
    }
    private static Path poly(float... v) {
        Path q = new Path(); q.moveTo(v[0], v[1]);
        for (int i = 2; i < v.length; i += 2) q.lineTo(v[i], v[i + 1]);
        q.close(); return q;
    }
    private static Path crownPath(float d) {
        return poly(-44, 30 + d, -52, -4 + d, -34, 8 + d, -22, -24 + d, -9, 2 + d, 0, -40 + d,
                9, 2 + d, 22, -24 + d, 34, 8 + d, 52, -4 + d, 44, 30 + d);
    }
    private static Path star(float r) {
        Path q = new Path();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float k = i % 2 == 0 ? r : r * .45f;
            float x = (float) Math.cos(a) * k, y = (float) Math.sin(a) * k;
            if (i == 0) q.moveTo(x, y); else q.lineTo(x, y);
        }
        q.close();
        return q;
    }
    private static Path shield(float h) {
        float w = h * .8f;
        Path q = new Path();
        q.moveTo(0, -h);
        q.quadTo(w * .5f, -h * .75f, w, -h * .7f);
        q.cubicTo(w, h * .2f, w * .6f, h * .7f, 0, h);
        q.cubicTo(-w * .6f, h * .7f, -w, h * .2f, -w, -h * .7f);
        q.quadTo(-w * .5f, -h * .75f, 0, -h);
        q.close();
        return q;
    }
}
