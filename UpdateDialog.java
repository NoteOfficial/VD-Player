package a.n.d.hid.tk;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.view.*;
import android.widget.Toast;
import org.json.*;

/** A.n.d.hid.tk : পুরো ডিজাইন Canvas দিয়ে আঁকা (ছবির মাপ অনুযায়ী) */
public class UpdateDialog extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Camera cam = new Camera();
    private final Matrix mx = new Matrix();
    private final RectF btn = new RectF();
    private final JSONObject j;
    private final JSONArray list;
    private final int rows;
    private final long born = System.currentTimeMillis();
    private float scale, ox, oy, t;
    private boolean pressed;

    private UpdateDialog(Context c, JSONObject json) {
        super(c);
        j = json;
        JSONArray a = j.optJSONArray("features");
        list = a != null ? a : new JSONArray();
        rows = Math.min(list.length(), 6);
    }

    static Dialog show(Activity a, JSONObject j) {
        Dialog d = new Dialog(a, android.R.style.Theme_Translucent_NoTitleBar);
        d.setContentView(new UpdateDialog(a, j));
        d.setCancelable(false);
        d.getWindow().setBackgroundDrawable(new ColorDrawable(0));
        d.getWindow().setLayout(-1, -1);
        d.show();
        return d;
    }

    @Override protected void onDraw(Canvas c) {
        t = (System.currentTimeMillis() - born) / 1000f;
        float extra = (rows - 4) * 62, h = 730 + extra;
        scale = Math.min(getWidth() / 660f, getHeight() / (h + 20));
        ox = getWidth() / 2f - 576 * scale;
        oy = getHeight() / 2f - (70 + h / 2) * scale;
        int dim = (int) (255 * Math.max(0, Math.min(0.9, j.optDouble("dim", 0.45))));
        c.drawColor(Color.argb(dim, 6, 14, 28));   // পেছনে অ্যাপের স্ক্রিন দেখা যাবে
        c.save();
        c.translate(ox, oy);
        c.scale(scale, scale);

        float in = ease(t / 0.7f);
        c.save();
        tilt(c, 576, 470, (1 - in) * 55 + wave(1.1f) * 1.2f, wave(0.8f) * 2, 0.7f + 0.3f * in);
        card(c, new RectF(264, 158, 888, 780 + extra));
        title(c);
        for (int i = 0; i < rows; i++) row(c, i);
        button(c, 662 + extra);
        header(c);
        c.restore();
        c.restore();
        postInvalidateOnAnimation();
    }

    private void card(Canvas c, RectF r) {
        for (int i = 8; i > 0; i--)   // নরম গ্লো
            stroke(c, r, 40, i * 5, new LinearGradient(264, 0, 888, 0, 0xFF4FD8F0, 0xFFB46CF0, Shader.TileMode.CLAMP), 9);
        fill(r, 0, 158, 0, r.bottom, 0xEE465064, 0xF2252E45);
        c.drawRoundRect(r, 40, 40, p);
        stroke(c, r, 40, 3, new LinearGradient(264, 158, 888, r.bottom, 0x66FFFFFF, 0x66B9A0FF, Shader.TileMode.CLAMP), 255);
        SweepGradient s = new SweepGradient(576, r.centerY(),
                new int[]{0, 0, 0xFF7DF3FF, 0xFFD68BFF, 0, 0}, new float[]{0, .3f, .45f, .55f, .7f, 1});
        Matrix m = new Matrix();
        m.setRotate(t * 70, 576, r.centerY());
        s.setLocalMatrix(m);
        stroke(c, r, 40, 4, s, 255);   // ঘুরন্ত বর্ডার লাইট
    }

    private void title(Canvas c) {
        String s = j.optString("title", "MOD MENU ACTIVATED");
        float y = 303 + wave(2) * 3;
        words(s, 54, true, 550);
        for (int i = 6; i > 0; i--) { p.setColor(0xFF3B3F8F); c.drawText(s, 576, y + i, p); }   // 3D গভীরতা
        float x = (t * 180) % 560;
        p.setShader(new LinearGradient(x, 0, x + 560, 0,
                new int[]{0xFF8FF3FF, 0xFFDDE8FF, 0xFFE7A6FF, 0xFF8FF3FF}, null, Shader.TileMode.REPEAT));
        p.setShadowLayer(14 + wave(3) * 7, 0, 0, 0xFF8AB6FF);
        c.drawText(s, 576, y, p);
        String sub = j.optString("subtitle", "Premium Mod APK v5.0 • Features Unlocked");
        words(sub, 25, false, 560);
        p.setColor(0xFFB9C6E0);
        p.setAlpha((int) (210 + wave(2.5f) * 45));
        c.drawText(sub, 576, 342, p);
    }

    private void row(Canvas c, int i) {
        float in = ease((t - 0.3f - i * 0.14f) / 0.5f), y = 410 + i * 62, w = wave(3, i);
        c.save();
        c.translate((1 - in) * 120, 0);
        solid(0xFFA9B8D8);
        c.drawCircle(326, y, 5 + w, p);
        String s = list.optString(i);
        words(s, 26, false, 450);
        p.setTextAlign(Paint.Align.LEFT);
        p.setColor(Color.WHITE);
        p.setAlpha((int) (255 * in));
        c.drawText(s, 399, y + 9, p);
        c.translate(364, y);
        int k = i % 4;
        if (k == 0) {          // চাবি
            c.rotate(-40 + w * 12);
            solid(0xFFFFC548); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(7); p.setStrokeCap(Paint.Cap.ROUND);
            c.drawCircle(-10, 0, 9, p);
            c.drawLine(0, 0, 22, 0, p);
            c.drawLine(13, 0, 13, 9, p);
            c.drawLine(21, 0, 21, 8, p);
        } else if (k == 1) {   // শিল্ড
            c.scale((float) Math.cos(w * 0.7), 1);
            fill(null, -18, -20, 18, 20, 0xFF9AD8FF, 0xFF3F6FE0);
            c.drawPath(shield(20), p);
            solid(Color.WHITE); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(5);
            c.drawLines(new float[]{-8, 0, -2, 7, -2, 7, 9, -7}, p);
        } else if (k == 2) {   // রকেট
            c.translate(w * 3, -w * 3);
            c.rotate(45);
            solid(0xFFFF9A3D); c.drawOval(new RectF(-6, 12, 6, 25 + wave(14) * 5), p);
            solid(0xFFE8506A); c.drawPath(poly(-17, 15, 0, -4, 17, 15), p);
            fill(null, -10, 0, 10, 0, 0xFFFFFFFF, 0xFFB9C4E4);
            c.drawOval(new RectF(-10, -24, 10, 17), p);
            solid(0xFF49B8FF); c.drawCircle(0, -7, 5, p);
        } else {               // গিফট
            c.rotate(w * 8);
            c.scale(1 + w * .06f, 1 - w * .06f);
            fill(null, -18, -8, 18, 20, 0xFFC79BFF, 0xFF6C5BD8);
            c.drawRoundRect(new RectF(-18, -8, 18, 20), 4, 4, p);
            c.drawRoundRect(new RectF(-21, -13, 21, -3), 3, 3, p);
            solid(0xFFFFCF4A); c.drawRect(-4, -13, 4, 20, p);
            c.drawCircle(-7, -17, 6, p); c.drawCircle(7, -17, 6, p);
        }
        c.restore();
    }

    private void button(Canvas c, float top) {
        float k = pressed ? .95f : 1 + wave(3.2f) * .018f;
        btn.set(314, top, 838, top + 76);
        c.save();
        c.scale(k, k, 576, top + 38);
        for (int i = 7; i > 0; i--)
            stroke(c, btn, 38, i * 5, new LinearGradient(314, 0, 838, 0, 0xFF45E0F0, 0xFFD45CF5, Shader.TileMode.CLAMP), 16);
        solid(0xFF39407A);
        c.drawRoundRect(new RectF(314, top + 6, 838, top + 83), 38, 38, p);   // 3D তলা
        fill(null, 314, 0, 838, 0, 0xFF38C9DE, 0xFFC54CEB);
        c.drawRoundRect(btn, 38, 38, p);
        fill(null, 0, top, 0, top + 40, 0x77FFFFFF, 0x00FFFFFF);
        c.drawRoundRect(new RectF(326, top + 5, 826, top + 38), 18, 18, p);
        c.save();
        Path clip = new Path();
        clip.addRoundRect(btn, 38, 38, Path.Direction.CW);
        c.clipPath(clip);
        float x = 200 + (t * 330) % 900;
        solid(0x55FFFFFF);
        c.drawPath(poly(x, top + 80, x + 45, top - 4, x + 85, top - 4, x + 40, top + 80), p);
        c.restore();
        stroke(c, btn, 38, 3, null, 190);
        String s = j.optString("button_text", "UPDATE NOW");
        words(s, 30, true, 470);
        p.setColor(Color.WHITE);
        p.setShadowLayer(6, 0, 3, 0x99202060);
        c.drawText(s, 576, top + 49, p);
        c.restore();
    }

    private void header(Canvas c) {
        float pop = ease((t - .35f) / .6f);
        // মুকুট: ভাসে আর দোলে
        c.save();
        c.translate(392, 160 + wave(2.2f) * 7);
        c.rotate(-14 + wave(1.7f) * 6);
        c.scale(pop, pop);
        solid(0xFF5B4FC4); c.drawPath(crown(6), p);
        fill(null, -45, -40, 45, 35, 0xFFD9C6FF, 0xFF7E73EE);
        c.drawPath(crown(0), p);
        solid(0xFFEFE6FF);
        for (int[] d : new int[][]{{-50, -26}, {0, -46}, {50, -26}}) c.drawCircle(d[0], d[1], 8, p);
        solid(0xFF7FE6FF); c.drawPath(poly(0, -5, 10, 9, 0, 23, -10, 9), p);
        c.restore();
        // ডানাওয়ালা শিল্ড: 3D ঘোরে, ডানা ঝাপটায়
        c.save();
        tilt(c, 576, 158, 0, wave(1.5f) * 28, pop);
        c.translate(576, 156 + wave(2) * 4);
        for (int side = -1; side <= 1; side += 2) {
            c.save();
            c.scale(side, 1);
            c.rotate(wave(3) * 6, 40, 0);
            fill(null, 40, -40, 90, 30, 0xFFDCEBFF, 0xFF9A86F0);
            for (int i = 0; i < 3; i++)
                c.drawPath(poly(38, -34 + i * 22, 88 - i * 10, -46 + i * 23, 74 - i * 10, -24 + i * 23, 38, -14 + i * 20), p);
            c.restore();
        }
        solid(0xFF4A55B8); c.translate(0, 6); c.drawPath(shield(70), p); c.translate(0, -6);
        fill(null, -55, -65, 55, 65, 0xFFEAF4FF, 0xFF8D7CF0); c.drawPath(shield(70), p);
        fill(null, -45, -50, 45, 50, 0xFF72C8FF, 0xFF7562DE); c.drawPath(shield(54), p);
        solid(0xFFF4F8FF); c.drawPath(star(32), p);
        c.restore();
        // কয়েন: প্রতিটা আলাদা গতিতে ঘোরে
        coin(c, 468, 102, 16, 0); coin(c, 481, 208, 24, 1); coin(c, 686, 98, 19, 2); coin(c, 665, 213, 20, 3);
        // MOD PRO ব্যাজ
        c.save();
        c.translate(758, 165 + wave(2.6f, 2) * 4);
        c.rotate(10 + wave(2, 1) * 5);
        c.scale(pop, pop);
        RectF b = new RectF(-70, -23, 70, 23);
        for (int i = 4; i > 0; i--) { solid(0x1550FF90); c.drawRoundRect(new RectF(-70 - i * 3, -23 - i * 3, 70 + i * 3, 23 + i * 3), 12, 12, p); }
        fill(null, 0, -23, 0, 23, 0xFF2E8F63, 0xFF155A42); c.drawRoundRect(b, 9, 9, p);
        solid(0xFF6CFFAA); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4); c.drawRoundRect(b, 9, 9, p);
        String s = j.optString("badge", "MOD PRO");
        words(s, 27, true, 120);
        p.setColor(0xFFCFFFE0);
        c.drawText(s, 0, 10, p);
        c.restore();
        // ঝিকমিক তারা
        float[][] sp = {{622, 92, 13}, {718, 211, 9}, {329, 198, 6}, {444, 75, 5}, {744, 117, 4}, {650, 180, 5}};
        for (int i = 0; i < sp.length; i++) {
            float r = sp[i][2] * (.75f + wave(4, i * 2) * .45f);
            solid(i % 2 == 0 ? 0xFFD3A8FF : 0xFF8EEBFF);
            c.save();
            c.translate(sp[i][0], sp[i][1]);
            c.drawPath(poly(0, -r, r * .25f, -r * .25f, r, 0, r * .25f, r * .25f, 0, r, -r * .25f, r * .25f, -r, 0, -r * .25f, -r * .25f), p);
            c.restore();
        }
    }

    private void coin(Canvas c, float x, float y, float r, int i) {
        float spin = (float) Math.cos(t * (1.8f + i * .35f) + i);
        c.save();
        c.translate(x, y + wave(2, i * 1.7f) * 6);
        c.rotate(-18 + i * 12);
        c.scale(Math.max(.15f, Math.abs(spin)), 1);
        solid(0xFFB9721F); c.drawCircle(4, 3, r, p);
        fill(null, -r, -r, r, r, 0xFFFFEF8A, 0xFFF0A024); c.drawCircle(0, 0, r, p);
        solid(0xFFD98F1E); c.drawCircle(0, 0, r * .6f, p);
        solid(0xFFFFD452); c.drawCircle(-1, -1, r * .48f, p);
        c.restore();
    }

    // ---------- সাহায্যকারী ----------
    private float wave(float speed) { return (float) Math.sin(t * speed); }
    private float wave(float speed, float shift) { return (float) Math.sin(t * speed + shift); }
    private static float ease(float x) {   // overshoot
        x = Math.max(0, Math.min(1, x)) - 1;
        return x * x * (2.6f * x + 1.6f) + 1;
    }
    private void tilt(Canvas c, float x, float y, float rx, float ry, float s) {
        cam.save();
        cam.rotateX(rx);
        cam.rotateY(ry);
        cam.getMatrix(mx);
        cam.restore();
        mx.preTranslate(-x, -y);
        mx.postScale(s, s);
        mx.postTranslate(x, y);
        c.concat(mx);
    }
    private void solid(int color) {
        p.reset();
        p.setAntiAlias(true);
        p.setColor(color);
    }
    private void fill(RectF unused, float x1, float y1, float x2, float y2, int a, int b) {
        solid(Color.WHITE);
        p.setShader(new LinearGradient(x1, y1, x2, y2, a, b, Shader.TileMode.CLAMP));
    }
    private void stroke(Canvas c, RectF r, float rad, float width, Shader s, int alpha) {
        solid(Color.WHITE);
        p.setShader(s);
        p.setAlpha(alpha);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        c.drawRoundRect(r, rad, rad, p);
    }
    private void words(String s, float size, boolean bold, float max) {
        solid(Color.WHITE);
        p.setTextSize(size);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-medium", bold ? Typeface.BOLD : Typeface.NORMAL));
        float w = p.measureText(s);
        if (w > max) p.setTextSize(size * max / w);
    }
    private static Path poly(float... v) {
        Path q = new Path();
        q.moveTo(v[0], v[1]);
        for (int i = 2; i < v.length; i += 2) q.lineTo(v[i], v[i + 1]);
        q.close();
        return q;
    }
    private static Path crown(float d) {
        return poly(-38, 32 + d, -50, -22 + d, -20, -2 + d, 0, -42 + d, 20, -2 + d, 50, -22 + d, 38, 32 + d);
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

    @Override public boolean onTouchEvent(MotionEvent e) {
        boolean hit = btn.contains((e.getX() - ox) / scale, (e.getY() - oy) / scale);
        if (e.getAction() == MotionEvent.ACTION_DOWN) pressed = hit;
        else if (e.getAction() == MotionEvent.ACTION_UP) {
            if (pressed && hit) {
                try {
                    getContext().startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(j.optString("update_url"))));
                } catch (Exception x) {
                    Toast.makeText(getContext(), "Link open failed", Toast.LENGTH_SHORT).show();
                }
            }
            pressed = false;
        } else if (e.getAction() == MotionEvent.ACTION_CANCEL) pressed = false;
        return true;
    }
}
