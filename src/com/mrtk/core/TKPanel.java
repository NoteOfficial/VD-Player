package com.mrtk.core;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import org.json.JSONArray;
import org.json.JSONObject;

/* coordinates = reference image pixels (card x 313-839, y 110-754) */
final class TKPanel extends Dialog {
    final String id;

    TKPanel(Activity a, JSONObject cfg, String id, Runnable action, final Runnable onBack) {
        super(a, android.R.style.Theme_Translucent_NoTitleBar);
        this.id = id;
        setContentView(new Card(a, cfg, action));
        setCancelable(!cfg.optBoolean("force"));
        setCanceledOnTouchOutside(false);
        setOnCancelListener(new DialogInterface.OnCancelListener() {
            public void onCancel(DialogInterface d) { onBack.run(); }
        });
        Window w = getWindow();
        int alpha = (int) (255 * Math.max(0, Math.min(1, cfg.optDouble("dim", 0.92)))) << 24;
        w.setBackgroundDrawable(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{alpha | 0x2E3D4D, alpha | 0x192130}));
        w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
    }

    private static final class Card extends View {
        private final JSONObject cfg;
        private final Runnable action;
        private final Paint p = new Paint();
        private final RectF card = new RectF(313, 110, 839, 754);
        private final RectF btn = new RectF(355, 644, 796, 712);
        private final Path clip = new Path();
        private Bitmap still;
        private float s = 1, ox, oy;
        private boolean down;
        private final long born = SystemClock.uptimeMillis();

        Card(Context c, JSONObject cfg, Runnable action) {
            super(c);
            this.cfg = cfg;
            this.action = action;
        }

        protected void onSizeChanged(int w, int h, int ow, int oh) {
            if (w == 0 || h == 0) return;
            DisplayMetrics m = getResources().getDisplayMetrics();
            s = Math.min(Math.min(w * .9f / 526, h * .9f / 644), 420 * m.density / 526);
            ox = w / 2f - 576 * s;
            oy = h / 2f - 432 * s;
            still = Bitmap.createBitmap((int) (586 * s) + 1, (int) (704 * s) + 1, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(still);
            c.scale(s, s);
            c.translate(-283, -80);
            paintStill(c);
        }

        private void fill(int color) {
            p.reset();
            p.setFlags(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            p.setColor(color);
        }

        private void stroke(int color, float width) {
            fill(color);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(width);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
        }

        private void grad(Canvas c, RectF r, float rad, float x0, float y0, float x1, float y1, int... colors) {
            fill(-1);
            p.setShader(new LinearGradient(x0, y0, x1, y1, colors, null, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, rad, rad, p);
        }

        private void glow(Canvas c, RectF r, float rad, int color, float blur) {
            fill(color);
            p.setMaskFilter(new BlurMaskFilter(Math.max(1, blur * s), BlurMaskFilter.Blur.NORMAL));
            c.drawRoundRect(r, rad, rad, p);
        }

        private void text(Canvas c, String t, float x, float y, float size, int color,
                          boolean bold, Paint.Align align, float max) {
            fill(color);
            p.setTextSize(size);
            p.setTextAlign(align);
            p.setTypeface(Typeface.create(Typeface.SANS_SERIF, bold ? Typeface.BOLD : Typeface.NORMAL));
            float tw = p.measureText(t);
            if (tw > max) p.setTextSize(size * max / tw);
            c.drawText(t, x, y, p);
        }

        private void line(Canvas c, int color, float w, float... v) {
            Path q = new Path();
            q.moveTo(v[0], v[1]);
            for (int i = 2; i < v.length; i += 2) q.lineTo(v[i], v[i + 1]);
            stroke(color, w);
            c.drawPath(q, p);
        }

        private void star(Canvas c, float x, float y, float r, int color, int points, float inner) {
            Path q = new Path();
            for (int i = 0; i < points * 2; i++) {
                double a = -Math.PI / 2 + i * Math.PI / points;
                float k = i % 2 == 0 ? r : r * inner;
                float px = x + (float) Math.cos(a) * k, py = y + (float) Math.sin(a) * k;
                if (i == 0) q.moveTo(px, py); else q.lineTo(px, py);
            }
            q.close();
            fill(color);
            c.drawPath(q, p);
        }

        private void chip(Canvas c, float x, float y, int kind) {
            RectF r = new RectF(x - 17, y - 17, x + 17, y + 17);
            fill(0x45FFFFFF);
            c.drawRoundRect(r, 7, 7, p);
            stroke(0x99FFFFFF, 1.5f);
            c.drawRoundRect(r, 7, 7, p);
            if (kind == 0) {
                c.drawCircle(x, y, 10, p);
                line(c, -1, 3, x - 3, y - 5, x + 5, y, x - 3, y + 5, x - 3, y - 5);
            } else if (kind == 1) {
                stroke(0xDDFFFFFF, 3);
                c.drawCircle(x, y, 7, p);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    c.drawLine(x + (float) Math.cos(a) * 8, y + (float) Math.sin(a) * 8,
                            x + (float) Math.cos(a) * 11, y + (float) Math.sin(a) * 11, p);
                }
            } else if (kind == 2) {
                stroke(0xDDFFFFFF, 2.5f);
                c.drawRoundRect(new RectF(x - 10, y - 7, x + 10, y + 9), 3, 3, p);
                line(c, -1, 2.5f, x - 3, y + 4, x + 8, y - 9);
            } else {
                stroke(0xDDFFFFFF, 2.5f);
                c.drawOval(new RectF(x - 11, y - 9, x + 11, y + 6), p);
                line(c, -1, 2.5f, x - 5, y + 5, x - 7, y + 11, x + 1, y + 6);
            }
        }

        private void paintStill(Canvas c) {
            glow(c, card, 34, 0x8872E6F0, 18);
            c.save();
            clip.reset();
            clip.addRoundRect(card, 34, 34, Path.Direction.CW);
            c.clipPath(clip);
            grad(c, card, 0, 313, 110, 839, 250, 0xFF55C3C1, 0xFF78AECB, 0xFF8669B8);
            grad(c, card, 0, 0, 260, 0, 440, 0x00EBEEF3, 0x99EBEEF3, 0xFFEBEEF3);

            line(c, 0x77BFFFFF, 1.5f, 440, 182, 462, 182, 486, 206, 515, 206);
            line(c, 0x77BFFFFF, 1.5f, 437, 291, 460, 291, 482, 270, 505, 270);
            line(c, 0x77FFD5FF, 1.5f, 712, 168, 690, 168, 668, 195, 636, 195);
            line(c, 0x77FFD5FF, 1.5f, 715, 276, 692, 276, 670, 256, 650, 256);
            line(c, 0xFFA9FBF5, 2.5f, 322, 243, 348, 243, 357, 232, 367, 262, 378, 214, 388, 250, 397, 243, 450, 243);
            line(c, 0xFFF7B7EE, 2.5f, 702, 238, 745, 238, 754, 226, 764, 250, 774, 216, 785, 248, 793, 238, 832, 238);
            line(c, 0x99FFFFFF, 2, 359, 175, 375, 175);
            line(c, 0x99FFFFFF, 2, 367, 167, 367, 183);
            fill(0x66FFFFFF);
            for (int i = 0; i < 6; i++)
                for (int j = 0; j < 3; j++) {
                    c.drawCircle(346 + i * 6, 260 + j * 6, 1.3f, p);
                    c.drawCircle(790 + i * 6, 196 + j * 6, 1.3f, p);
                    c.drawCircle(454 + j * 7, 140 + i * 6, 1.1f, p);
                }
            chip(c, 423, 182, 0);
            chip(c, 420, 291, 1);
            chip(c, 729, 168, 2);
            chip(c, 732, 276, 3);

            glow(c, new RectF(480, 250, 672, 302), 90, 0x99FFE7A8, 16);
            float[][] base = {{94, 288}, {80, 276}, {62, 265}};
            int[] tone = {0xCCC9C2E6, 0xDDE9E6F5, 0xEEFFE9B8};
            for (int i = 0; i < 3; i++) {
                RectF r = new RectF(576 - base[i][0], base[i][1] - 18, 576 + base[i][0], base[i][1] + 18);
                fill(tone[i]);
                c.drawOval(r, p);
                stroke(0xCCFFFFFF, 1.5f);
                c.drawOval(r, p);
            }
            c.save();
            c.rotate(-9, 576, 232);
            stroke(0xDDFFE29A, 3);
            c.drawOval(new RectF(468, 204, 684, 262), p);
            stroke(0x88FFF3CF, 1.5f);
            c.drawOval(new RectF(480, 192, 672, 252), p);
            c.restore();

            glow(c, new RectF(514, 145, 638, 269), 62, 0xCCFFD873, 14);
            fill(0xFF1F3244);
            c.drawCircle(576, 207, 60, p);
            stroke(0xFFD9A94E, 5);
            c.drawCircle(576, 207, 60, p);
            Path crown = new Path();
            crown.moveTo(563, 177);
            float[] k = {561, 160, 570, 168, 576, 156, 582, 168, 591, 160, 589, 177};
            for (int i = 0; i < k.length; i += 2) crown.lineTo(k[i], k[i + 1]);
            fill(0xFFF5CD6B);
            c.drawPath(crown, p);
            fill(-1);
            p.setShader(new LinearGradient(550, 180, 602, 260, 0xFF5BE05A, 0xFF1596C8, Shader.TileMode.CLAMP));
            c.drawArc(new RectF(553, 183, 599, 227), 180, 180, true, p);
            c.drawRoundRect(new RectF(553, 208, 599, 245), 7, 7, p);
            c.drawRoundRect(new RectF(541, 208, 550, 236), 5, 5, p);
            c.drawRoundRect(new RectF(602, 208, 611, 236), 5, 5, p);
            c.drawRoundRect(new RectF(561, 240, 571, 259), 5, 5, p);
            c.drawRoundRect(new RectF(581, 240, 591, 259), 5, 5, p);
            stroke(0xFF4FD46A, 3);
            c.drawLine(564, 187, 558, 177, p);
            c.drawLine(588, 187, 594, 177, p);
            fill(-1);
            c.drawCircle(566, 196, 3, p);
            c.drawCircle(586, 196, 3, p);
            text(c, "APK", 576, 228, 21, -1, true, Paint.Align.CENTER, 48);
            star(c, 491, 188, 13, 0xFFFFDC79, 5, .46f);
            star(c, 663, 236, 20, 0xFFFFD45C, 5, .46f);

            RectF badge = new RectF(518, 285, 634, 317);
            glow(c, badge, 8, 0x99FFD470, 7);
            grad(c, badge, 8, 0, 285, 0, 317, 0xFFFFE3A0, 0xFFE9B75A);
            text(c, cfg.optString("badge", "MOD APK"), 576, 308, 19, 0xFF6B4A1C, true, Paint.Align.CENTER, 104);
            text(c, cfg.optString("headline", "New Update Available"), 576, 370, 40, -1, true, Paint.Align.CENTER, 416);
            text(c, cfg.optString("subline", "v6.2.0"), 576, 405, 22, 0xFF46546A, false, Paint.Align.CENTER, 440);

            JSONArray it = cfg.optJSONArray("items");
            for (int i = 0; it != null && i < Math.min(4, it.length()); i++) {
                JSONObject o = it.optJSONObject(i);
                if (o == null) continue;
                float y = 451 + i * 45.7f;
                fill(0xFF71839D);
                c.drawCircle(365, y, 3.5f, p);
                text(c, o.optString("icon"), 394, y + 9, 25, 0xFF1C2433, false, Paint.Align.CENTER, 34);
                text(c, o.optString("text"), 420, y + 8, 23, 0xFF1C2433, false, Paint.Align.LEFT, 395);
            }
            c.restore();
            stroke(0xDDD8FBFF, 3);
            c.drawRoundRect(card, 34, 34, p);
        }

        protected void onDraw(Canvas c) {
            if (still == null) return;
            long t = SystemClock.uptimeMillis() - born;
            float in = Math.min(1, t / 320f);
            float ease = 1 - (1 - in) * (1 - in) * (1 - in);
            c.save();
            c.translate(ox, oy);
            c.scale(s, s);
            float zoom = .88f + .12f * ease;
            c.scale(zoom, zoom, 576, 432);
            fill(-1);
            p.setAlpha((int) (255 * ease));
            c.drawBitmap(still, null, new RectF(283, 80, 283 + still.getWidth() / s, 80 + still.getHeight() / s), p);

            float[][] tw = {{505, 152, 7}, {641, 151, 10}, {655, 196, 5}, {500, 236, 5}};
            for (int i = 0; i < tw.length; i++)
                star(c, tw[i][0], tw[i][1], tw[i][2] * (.75f + .25f * (float) Math.sin(t / 300.0 + i * 1.7)),
                        0xFFFFF0B8, 4, .25f);
            double a = t / 900.0;
            fill(0xEEFFFFFF);
            c.drawCircle(576 + (float) Math.cos(a) * 108, 233 + (float) Math.sin(a) * 29 - (float) Math.cos(a) * 17, 3, p);

            c.save();
            if (down) c.scale(.96f, .96f, btn.centerX(), btn.centerY());
            stroke(0x668FF3FF, 7 + 2 * (float) Math.sin(t / 450.0));
            c.drawRoundRect(new RectF(351, 640, 800, 716), 38, 38, p);
            grad(c, btn, 34, 355, 0, 796, 0, 0xFF1FD0D6, 0xFF2D9BE6, 0xFF3F5BE8);
            clip.reset();
            clip.addRoundRect(btn, 34, 34, Path.Direction.CW);
            c.save();
            c.clipPath(clip);
            float x = 200 + (t % 2600) / 2600f * 800;
            grad(c, new RectF(x, 644, x + 90, 712), 0, x, 0, x + 90, 0, 0x00FFFFFF, 0x55FFFFFF, 0x00FFFFFF);
            c.restore();
            stroke(0xCCB8F4FF, 2);
            c.drawRoundRect(btn, 34, 34, p);
            text(c, cfg.optString("action", "UPDATE NOW"), 557, 686, 26, -1, true, Paint.Align.CENTER, 250);
            line(c, -1, 3, 668, 665, 668, 680);
            line(c, -1, 3, 662, 675, 668, 681, 674, 675);
            line(c, -1, 3, 657, 681, 657, 688, 679, 688, 679, 681);
            c.restore();
            c.restore();
            postInvalidateOnAnimation();
        }

        public boolean onTouchEvent(MotionEvent e) {
            boolean hit = btn.contains((e.getX() - ox) / s, (e.getY() - oy) / s);
            if (e.getAction() == MotionEvent.ACTION_DOWN) down = hit;
            else if (e.getAction() == MotionEvent.ACTION_MOVE) down = down && hit;
            else {
                boolean click = down && hit && e.getAction() == MotionEvent.ACTION_UP;
                down = false;
                if (click) action.run();
            }
            return true;
        }
    }
}
