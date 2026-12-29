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
 * পুরো প্যানেলের UI Canvas দিয়ে আঁকা — ব্যাজ (মুকুট+শিল্ড+সার্কিট), মেটাল 3D কর্নার,
 * দুইটা লোগো পালাক্রমে ভেসে ওঠে, থিম অনুযায়ী রং বদলায়, টাচ করলেই সেখানে রিপল ইফেক্ট।
 */
public class TKPanel extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Camera cam = new Camera();
    private final Matrix mx = new Matrix();
    private final RectF btn = new RectF();
    private final JSONObject cfg;
    private final JSONArray list;
    private final int rows;
    private final long born = System.currentTimeMillis();
    private final java.util.List<float[]> taps = new java.util.ArrayList<float[]>();   // x,y,startTime,seed
    private Bitmap appIcon, ownerIcon;
    private float scale, ox, oy, t;
    private boolean pressed;

    // থিম প্যালেট: 0 = ছবির মতো নিয়ন, 1 = সাদা, 2 = কালো
    private int cardA, cardB, ink, sub, chip, glowA, glowB, pageBg;

    private TKPanel(Context c, JSONObject json) {
        super(c);
        cfg = json;
        JSONArray a = cfg.optJSONArray("items");
        list = a != null ? a : new JSONArray();
        rows = Math.min(list.length(), 6);
        theme(cfg.optInt("skin", 0));
        try {
            appIcon = draw(c.getPackageManager().getApplicationIcon(c.getPackageName()));
        } catch (Throwable ignored) {}
        try {
            InputStream in = c.getAssets().open("mrtklogo.png");
            ownerIcon = BitmapFactory.decodeStream(in);
            in.close();
        } catch (Throwable ignored) {}
    }

    private void theme(int k) {
        if (k == 1) {        // সাদা
            cardA = 0xFFFFFFFF; cardB = 0xFFEDEFF5; ink = 0xFF1A2036; sub = 0xFF5B6475;
            chip = 0xFFF0F2F8; glowA = 0xFF5AC8FA; glowB = 0xFFB46CF0; pageBg = 0xFF1C2230;
        } else if (k == 2) { // কালো
            cardA = 0xFF17181C; cardB = 0xFF0C0D10; ink = 0xFFF2F2F5; sub = 0xFF9A9AA4;
            chip = 0xFF232428; glowA = 0xFF3DDC97; glowB = 0xFF8A4FFF; pageBg = 0xFF000000;
        } else {              // নিয়ন (ছবির মতো)
            cardA = 0xEE465064; cardB = 0xF2252E45; ink = 0xFFFFFFFF; sub = 0xFFB9C6E0;
            chip = 0xFFF5F5F5; glowA = 0xFF4FD8F0; glowB = 0xFFB46CF0; pageBg = 0xFF060E1C;
        }
    }

    private Bitmap draw(Drawable d) {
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
        float extra = Math.max(0, rows - 4) * 64;
        float cardTop = 300, cardHeight = 560 + extra, cardBottom = cardTop + cardHeight;
        float contentTop = 20, contentBottom = cardBottom + 30;
        float contentH = contentBottom - contentTop, centerY = (contentTop + contentBottom) / 2f;
        scale = Math.min(getWidth() / 700f, getHeight() / (contentH + 40));
        ox = getWidth() / 2f - 576 * scale;
        oy = getHeight() / 2f - centerY * scale;
        int dim = (int) (255 * Math.max(0, Math.min(0.92, cfg.optDouble("dim", 0.5))));
        c.drawColor(blend(pageBg, dim));
        c.save();
        c.translate(ox, oy);
        c.scale(scale, scale);

        for (int i = 0; i < 18; i++) {
            float y = 900 - (t * (16 + i % 5 * 8) + i * 91) % 860;
            solid(i % 2 == 0 ? glowA : glowB);
            p.setAlpha((int) (70 + wave(3, i) * 55));
            c.drawCircle(220 + i * 151 % 700 + wave(1.4f, i) * 12, y, 2 + i % 3, p);
        }

        float in = ease(t / 0.7f);
        RectF card = new RectF(264, cardTop, 888, cardBottom);
        frame(c, card);     // মেটাল 3D কর্নার ফ্রেম
        glass(c, card);     // ভেতরের কাচের কার্ড
        badge(c, card.top); // শিল্ড + মুকুট + সার্কিট + দুই লোগো
        titleBlock(c, card.top);
        for (int i = 0; i < rows; i++) itemRow(c, card.top, i);
        actionBtn(c, card.bottom - 92);

        ripples(c);
        c.restore();
        postInvalidateOnAnimation();
    }

    // ---------- ফ্রেম ও কার্ড ----------
    private void frame(Canvas c, RectF r) {
        float cw = 54, ch = 54;
        int[][] cs = {{0, 0, 1, 1}, {1, 0, -1, 1}, {0, 1, 1, -1}, {1, 1, -1, -1}};
        for (int[] k : cs) {
            float cx = k[0] == 0 ? r.left : r.right, cy = k[1] == 0 ? r.top : r.bottom;
            c.save();
            c.translate(cx, cy);
            c.scale(k[2], k[3]);
            fill(0, 0, cw, ch, 0xFFE9EEF7, 0xFF8893AC);
            Path corner = poly(0, 18, 18, 0, cw, 0, cw, 14, 22, 14, 14, 22, 14, ch, 0, ch);
            c.drawPath(corner, p);
            solid(0xFFF7D77B);
            c.drawRect(0, ch - 30, 8, ch, p);
            c.drawRect(cw - 30, 0, cw, 8, p);
            solid(0x55000000); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2);
            c.drawPath(corner, p);
            solid(0xFFBFC8DC);
            c.drawCircle(10, 10, 3.3f, p);
            c.restore();
        }
    }

    private void glass(Canvas c, RectF r) {
        for (int i = 7; i > 0; i--)
            stroke(c, r, 36, i * 5, new LinearGradient(r.left, 0, r.right, 0, glowA, glowB, Shader.TileMode.CLAMP), 8 * i);
        fill(0, r.top, 0, r.bottom, cardA, cardB);
        c.drawRoundRect(r, 36, 36, p);
        SweepGradient s = new SweepGradient(r.centerX(), r.centerY(),
                new int[]{0, 0, glowA, glowB, 0, 0}, new float[]{0, .3f, .45f, .55f, .7f, 1});
        Matrix m = new Matrix();
        m.setRotate(t * 60, r.centerX(), r.centerY());
        s.setLocalMatrix(m);
        stroke(c, r, 36, 3, s, 230);
    }

    // ---------- ব্যাজ: মুকুট + সার্কিট-শিল্ড + পালাবদল করা দুই লোগো ----------
    private void badge(Canvas c, float cardTop) {
        float cx = 576, cy = cardTop;
        float pop = ease((t - .25f) / .6f);
        c.save();
        c.translate(cx, cy - 145 + wave(2.1f) * 6);
        c.scale(pop, pop);

        // ডানা
        for (int side = -1; side <= 1; side += 2) {
            c.save();
            c.scale(side, 1);
            c.rotate(wave(3) * 5, 56, 10);
            fill(40, -40, 170, 24, blend(glowA, 215), blend(glowB, 175));
            Path wing = poly(36, -20, 170, -52, 150, -20, 168, -2, 126, -2, 136, 20, 98, 10, 104, 28, 64, 20);
            c.drawPath(wing, p);
            solid(blend(Color.WHITE, 90)); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f);
            c.drawPath(wing, p); p.setStyle(Paint.Style.FILL);
            c.restore();
        }

        // শিল্ড বডি
        solid(0xFF39407A); c.save(); c.translate(0, 8); c.drawPath(shield(96), p); c.restore();
        fill(-70, -90, 70, 90, blend(glowA, 235), blend(glowB, 235));
        c.drawPath(shield(96), p);
        fill(-55, -70, 55, 70, chip, 0xFF2E3550);
        c.drawPath(shield(74), p);

        // সার্কিট লাইন (পাল্স করে)
        c.save();
        Path clip = new Path();
        clip.addPath(shield(74));
        c.clipPath(clip);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3.2f);
        solid(blend(Color.WHITE, 190 + (int) (wave(4) * 55)));
        for (int i = -3; i <= 3; i++) {
            float yy = i * 20;
            c.drawPath(poly(-66, yy, -36, yy, -24, yy - 10, 24, yy - 10, 36, yy), p);
            c.drawCircle(-66, yy, 3.6f + (i % 2) * 1.4f, p);
            c.drawCircle(36, yy, 3.6f + (i % 2) * 1.4f, p);
        }
        c.restore();
        p.setStyle(Paint.Style.FILL);
        // শিল্ডের বাইরে ছড়ানো তার, দুই পাশে, শেষে ছোট বৃত্ত (নোড)
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 4; i++) {
                float yy = -54 + i * 36, len = 56 + (i % 2) * 26, bend = 14 + (i % 3) * 8;
                solid(blend(i % 2 == 0 ? glowA : glowB, 200 + (int) (wave(3, i) * 45)));
                Path wire = poly(side * 70, yy, side * (70 + bend), yy - (i % 2 == 0 ? 10 : -10),
                        side * (70 + len), yy - (i % 2 == 0 ? 10 : -10));
                c.drawPath(wire, p);
                c.drawCircle(side * (70 + len), yy - (i % 2 == 0 ? 10 : -10), i == 1 ? 6f : 3.8f, p);
            }
        }
        p.setStyle(Paint.Style.FILL);

        // কেন্দ্রে বৃত্ত — এখানেই দুই লোগো পালাক্রমে
        float cyc = t % 5f;
        boolean showOwner = cyc > 2.5f;
        float f = showOwner ? ease((cyc - 2.5f) / .5f) : ease((2.5f - cyc) / .5f);
        if (cyc > 4.6f) f = ease((5f - cyc) / .4f);
        c.save();
        c.translate(0, -4);
        solid(0xFFB9821F); c.drawPath(medal(50, 12, .09f), p);
        fill(-48, -48, 48, 48, 0xFFFFE9A8, 0xFFC9962B);
        c.drawPath(medal(47, 12, .09f), p);
        solid(0xFFEFD48A); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2);
        c.drawCircle(0, 0, 41, p); p.setStyle(Paint.Style.FILL);
        solid(0xFFF4DE9B); c.drawCircle(0, 0, 39, p);
        c.restore();
        c.save();
        c.clipPath(circlePath(0, -4, 36));
        Bitmap bmp = showOwner ? ownerIcon : appIcon;
        if (bmp != null) {
            c.save();
            c.scale(f, f, 0, -4);
            RectF dst = new RectF(-36, -40, 36, 32);
            c.drawBitmap(bmp, null, dst, p);
            c.restore();
        } else {
            solid(0xFF2E3550);
            c.drawCircle(0, -4, 36, p);
        }
        c.restore();

        // মুকুট
        c.save();
        c.translate(0, -118 + wave(2.4f) * 5);
        c.rotate(wave(1.8f) * 5);
        fill(-52, -40, 52, 32, 0xFFFFE9A8, 0xFFC9962B);
        c.drawPath(crown(0), p);
        solid(0xFFD9A635); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2);
        c.drawPath(crown(0), p); p.setStyle(Paint.Style.FILL);
        solid(0xFFFFF3CF);
        for (int[] d : new int[][]{{-52, -4}, {-34, -24}, {0, -40}, {34, -24}, {52, -4}})
            c.drawCircle(d[0], d[1], d[1] == -40 ? 7.5f : 6f, p);
        fill(0, 24, 0, 40, 0xFFE8B23A, 0xFFB9821F);
        c.drawRoundRect(new RectF(-52, 24, 52, 40), 4, 4, p);
        solid(blend(glowB, 235)); c.drawPath(poly(0, -2, 7, 8, 0, 22, -7, 8), p);
        solid(blend(Color.WHITE, 200)); c.drawCircle(-2, 2, 2, p);
        c.restore();

        // ব্যানার রিবন
        c.save();
        c.translate(0, 100);
        for (int side = -1; side <= 1; side += 2) {   // ঝুলন্ত ফ্ল্যাগ-টেইল
            solid(blend(side < 0 ? glowA : glowB, 230));
            c.drawPath(poly(side * 96, -14, side * 122, -4, side * 100, 4, side * 112, 14, side * 90, 10), p);
        }
        Path rib = poly(-96, -16, 96, -16, 96, 16, 60, 10, 0, 16, -60, 10);
        fill(-96, -16, 96, 16, blend(glowA, 255), blend(glowB, 255));
        c.drawPath(rib, p);
        solid(0xFFFFE9A8); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2);
        c.drawPath(rib, p);
        p.setStyle(Paint.Style.FILL);
        words(cfg.optString("ribbon", "TRUSTED BUILD"), 17, true, 170);
        solid(ink);
        c.drawText(cfg.optString("ribbon", "TRUSTED BUILD"), 0, 6, p);
        c.restore();
        c.restore();
    }

    private Path circlePath(float cx, float cy, float r) {
        Path q = new Path();
        q.addCircle(cx, cy, r, Path.Direction.CW);
        return q;
    }

    private void titleBlock(Canvas c, float cardTop) {
        String s = cfg.optString("headline", "NEW VERSION READY");
        float y = cardTop + 128 + wave(2) * 3;
        words(s, 62, true, 600);
        for (int i = 5; i > 0; i--) { solid(blend(0xFF000000, 60)); c.drawText(s, 576, y + i, p); }
        float x = (t * 170) % 560;
        p.setShader(new LinearGradient(x, 0, x + 560, 0,
                new int[]{glowA, ink, glowB, glowA}, null, Shader.TileMode.REPEAT));
        p.setAlpha(255);
        p.setShadowLayer(12 + wave(3) * 6, 0, 0, glowA);
        c.drawText(s, 576, y, p);
        String sub2 = cfg.optString("subline", "");
        if (sub2.length() > 0) {
            words(sub2, 27, false, 560);
            solid(sub);
            p.setAlpha((int) (220 + wave(2.3f) * 30));
            c.drawText(sub2, 576 + wave(1.5f) * 6, y + 40 + wave(2.2f, 1) * 3, p);
        }
    }

    private void itemRow(Canvas c, float cardTop, int i) {
        float y = cardTop + 210 + i * 64, in = ease((t - 0.35f - i * 0.12f) / 0.45f), w = wave(3, i);
        c.save();
        c.translate((1 - in) * 110 + wave(2.2f, i * 1.3f) * 5, wave(3, i * 1.1f) * 3);
        solid(glowA); p.setAlpha((int) (40 + wave(3, i) * 28));
        c.drawCircle(364, y, 26 + w * 4, p);
        p.setAlpha(255);
        c.translate(364, y);
        float beat = 1.06f + wave(4, i * 1.5f) * .09f;
        c.scale(beat, beat);
        iconGlyph(c, i % 4);
        c.restore();
        String s = list.optString(i);
        words(s, 28, false, 460);
        solid(ink);
        p.setAlpha((int) (255 * in));
        p.setTextAlign(Paint.Align.LEFT);
        c.drawText(s, 399, y + 9, p);
    }

    private void iconGlyph(Canvas c, int k) {
        if (k == 0) {
            c.rotate(-40 + wave(3) * 10); solid(0xFFFFC548); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(7); p.setStrokeCap(Paint.Cap.ROUND);
            c.drawCircle(-10, 0, 9, p); c.drawLine(0, 0, 22, 0, p); c.drawLine(13, 0, 13, 9, p); c.drawLine(21, 0, 21, 8, p);
            p.setStyle(Paint.Style.FILL);
        } else if (k == 1) {
            fill(-18, -20, 18, 20, blend(glowA, 255), blend(glowB, 255)); c.drawPath(shield(20), p);
            solid(Color.WHITE); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(5);
            c.drawLines(new float[]{-8, 0, -2, 7, -2, 7, 9, -7}, p); p.setStyle(Paint.Style.FILL);
        } else if (k == 2) {
            c.rotate(45); solid(0xFFFF9A3D); c.drawOval(new RectF(-6, 12, 6, 25 + wave(14) * 5), p);
            solid(0xFFE8506A); c.drawPath(poly(-17, 15, 0, -4, 17, 15), p);
            fill(-10, 0, 10, 0, 0xFFFFFFFF, 0xFFB9C4E4); c.drawOval(new RectF(-10, -24, 10, 17), p);
            solid(0xFF49B8FF); c.drawCircle(0, -7, 5, p);
        } else {
            c.rotate(wave(8)); fill(-18, -8, 18, 20, 0xFFC79BFF, 0xFF6C5BD8);
            c.drawRoundRect(new RectF(-18, -8, 18, 20), 4, 4, p);
            c.drawRoundRect(new RectF(-21, -13, 21, -3), 3, 3, p);
            solid(0xFFFFCF4A); c.drawRect(-4, -13, 4, 20, p);
            c.drawCircle(-7, -17, 6, p); c.drawCircle(7, -17, 6, p);
        }
    }

    private void actionBtn(Canvas c, float top) {
        float k = pressed ? .95f : 1 + wave(3.2f) * .018f;
        btn.set(300, top, 852, top + 84);
        c.save();
        c.scale(k, k, 576, top + 38);
        for (int i = 6; i > 0; i--)
            stroke(c, btn, 38, i * 5, new LinearGradient(314, 0, 838, 0, glowA, glowB, Shader.TileMode.CLAMP), 16);
        solid(blend(0xFF000000, 120));
        c.drawRoundRect(new RectF(300, top + 7, 852, top + 92), 40, 40, p);
        fill(314, 0, 838, 0, glowA, glowB);
        c.drawRoundRect(btn, 38, 38, p);
        fill(0, top, 0, top + 40, blend(Color.WHITE, 120), blend(Color.WHITE, 0));
        c.drawRoundRect(new RectF(314, top + 6, 838, top + 42), 20, 20, p);
        c.save();
        Path clip = new Path(); clip.addRoundRect(btn, 38, 38, Path.Direction.CW); c.clipPath(clip);
        float x = 200 + (t * 320) % 900;
        solid(blend(Color.WHITE, 80));
        c.drawPath(poly(x, top + 80, x + 45, top - 4, x + 85, top - 4, x + 40, top + 80), p);
        c.restore();
        String s = cfg.optString("action", "GET IT NOW");
        words(s, 31, true, 420);
        float half = p.measureText(s) / 2;
        solid(Color.WHITE); p.setShadowLayer(6, 0, 3, 0x99202060);
        c.drawText(s, 556, top + 49 + wave(5) * 2, p);
        float ax = 556 + half + 34, ay = top + 38 + wave(7) * 6;
        c.drawRect(ax - 4, ay - 15, ax + 4, ay + 2, p);
        c.drawPath(poly(ax - 12, ay, ax + 12, ay, ax, ay + 14), p);
        c.restore();
    }

    // ---------- টাস করলেই কাচ ভাঙার মতো ইফেক্ট: ঝিলিক + ফাটল + ছোট কাচের কণা ----------
    private void ripples(Canvas c) {
        for (int i = taps.size() - 1; i >= 0; i--) {
            float[] r = taps.get(i);
            float age = t - r[2];
            if (age > 0.55f) { taps.remove(i); continue; }
            float f = age / 0.55f, ease = 1 - (1 - f) * (1 - f);
            float x = r[0], y = r[1], seed = r[3];

            solid(Color.WHITE);                                   // প্রথম ঝিলিক
            p.setAlpha((int) (210 * (1 - f) * (1 - f)));
            c.drawCircle(x, y, 16 * (1 - f * .5f) + 3, p);

            p.setStyle(Paint.Style.STROKE);
            for (int k = 0; k < 9; k++) {                          // ফাটলের রেখা (crack lines)
                double ang = Math.toRadians(seed + k * 40 + (k % 2) * 14);
                float len = 14 + ease * (78 + (k % 3) * 14);
                float mx = x + (float) Math.cos(ang) * len * .55f + (float) Math.sin(ang * 3) * 6;
                float my = y + (float) Math.sin(ang) * len * .55f + (float) Math.cos(ang * 3) * 6;
                float ex = x + (float) Math.cos(ang) * len;
                float ey = y + (float) Math.sin(ang) * len;
                solid(k % 2 == 0 ? glowA : glowB);
                p.setAlpha((int) (175 * (1 - f)));
                p.setStrokeWidth(2.6f * (1 - f) + .6f);
                Path crack = poly(x, y, mx, my);
                crack.lineTo(ex, ey);
                c.drawPath(crack, p);
            }
            p.setStyle(Paint.Style.FILL);
            for (int k = 0; k < 7; k++) {                          // উড়ে যাওয়া কাচের কণা
                double ang = Math.toRadians(seed * 1.7 + k * 51);
                float dist = ease * (26 + (k % 4) * 11);
                float px = x + (float) Math.cos(ang) * dist, py = y + (float) Math.sin(ang) * dist - ease * 14;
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
    private int blend(int color, int alpha) { return (alpha << 24) | (color & 0x00FFFFFF); }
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
    private static Path poly(float... v) {
        Path q = new Path(); q.moveTo(v[0], v[1]);
        for (int i = 2; i < v.length; i += 2) q.lineTo(v[i], v[i + 1]);
        q.close(); return q;
    }
    private static Path crown(float d) {
        return poly(-44, 30 + d, -52, -4 + d, -34, 8 + d, -22, -24 + d, -9, 2 + d, 0, -40 + d,
                9, 2 + d, 22, -24 + d, 34, 8 + d, 52, -4 + d, 44, 30 + d);
    }
    private static Path medal(float r, int bumps, float wobble) {
        Path q = new Path();
        int n = bumps * 6;
        for (int i = 0; i <= n; i++) {
            double a = i * 2 * Math.PI / n;
            float rad = (float) (r * (1 + wobble * Math.cos(bumps * a)));
            float x = (float) (Math.cos(a) * rad), y = (float) (Math.sin(a) * rad);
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
