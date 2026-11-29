package com.tkofficial.cyberdialog;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Showcase implementation of the TK OFFICIAL themed dialog UI. */
public class MainActivity extends Activity {
    private static final int RED = Color.rgb(255, 23, 68);
    private static final int BG = Color.rgb(8, 9, 13);
    private static final int SURFACE = Color.rgb(21, 24, 33);
    private static final int TEXT = Color.rgb(245, 247, 250);
    private static final int MUTED = Color.rgb(146, 153, 168);
    private static final int CYAN = Color.rgb(0, 229, 255);
    private Dialog dialog;
    private String contactUrl = ""; // Set your contact URL here before publishing.


    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        TextView launch = text("TK OFFICIAL\nTap to open dialog", 18, TEXT, true);
        launch.setGravity(Gravity.CENTER);
        launch.setBackgroundColor(BG);
        setContentView(launch);
        launch.setOnClickListener(v -> showDialog());
        launch.post(this::showDialog);
    }

    private void showDialog() {
        if (isFinishing()) return;
        Dialog d = new Dialog(this);
        dialog = d;
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = vertical();
        root.setPadding(dp(18), dp(18), dp(18), dp(16));
        root.setBackground(shape(BG, 0xFF3B3F4B, 1, 22));

        LinearLayout header = vertical();
        header.setGravity(Gravity.CENTER);
        TextView logo = text("TK", 30, RED, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(shape(0xFF211018, RED, 1, 50));
        LinearLayout.LayoutParams logoP = new LinearLayout.LayoutParams(dp(68), dp(68));
        logoP.gravity = Gravity.CENTER;
        header.addView(logo, logoP);
        TextView brand = text("TK OFFICIAL", 20, TEXT, true);
        brand.setGravity(Gravity.CENTER);
        brand.setPadding(0, dp(8), 0, 0);
        header.addView(brand);
        TextView sub = text("ANDROID MODDING LAB", 10, MUTED, true);
        sub.setGravity(Gravity.CENTER);
        sub.setLetterSpacing(0.15f);
        header.addView(sub);
        TextView status = text("●  SYSTEM READY", 11, 0xFF00FF9C, true);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(10), 0, dp(14));
        header.addView(status);
        root.addView(header);

        root.addView(fileCard("ACCESS", "Select access file", "Choose", RED));
        root.addView(fileCard("CLASSES.DEX", "Select DEX file", "Choose", RED));
        root.addView(fileCard("HOOK", "Configuration section", "Details", CYAN));

        TextView cancel = button("✕   CANCEL", RED);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(48));
        bp.topMargin = dp(10);
        root.addView(cancel, bp);
        cancel.setOnClickListener(v -> dismissAnimated(d));

        TextView contact = button("↗   CONTACT ADMIN", RED);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, dp(48));
        cp.topMargin = dp(9);
        root.addView(contact, cp);
        contact.setOnClickListener(v -> {
            if (contactUrl == null || contactUrl.trim().isEmpty()) {
                Toast.makeText(this, "Set contactUrl in MainActivity.java", Toast.LENGTH_SHORT).show();
                return;
            }
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(contactUrl))); }
            catch (Exception e) { Toast.makeText(this, "Unable to open contact link", Toast.LENGTH_SHORT).show(); }
        });

        TextView footer = text("CUSTOM UI  •  TK OFFICIAL", 9, MUTED, false);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(14), 0, 0);
        root.addView(footer);

        d.setContentView(root);
        d.setCancelable(true);
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            d.getWindow().setDimAmount(0.78f);
            d.getWindow().setLayout((int)(getResources().getDisplayMetrics().widthPixels * .91f), -2);
        }
        d.setOnShowListener(x -> {
            root.setAlpha(0f); root.setScaleX(.92f); root.setScaleY(.92f); root.setTranslationY(dp(20));
            root.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0).setDuration(430)
                    .setInterpolator(new DecelerateInterpolator(1.6f)).start();
            pulse(status);
        });
        d.show();
        if (d.getWindow() != null) d.getWindow().setLayout((int)(getResources().getDisplayMetrics().widthPixels * .91f), -2);
    }

    private View fileCard(String title, String desc, String action, int accent) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(13), dp(12), dp(13), dp(12));
        card.setBackground(shape(SURFACE, 0xFF363B47, 1, 14));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView icon = text(title.equals("HOOK") ? "⌘" : "▣", 22, accent, true);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(shape(0xFF27131B, accent, 1, 11));
        row.addView(icon, new LinearLayout.LayoutParams(dp(42), dp(42)));
        LinearLayout labels = vertical();
        labels.setPadding(dp(11), 0, 0, 0);
        TextView name = text(title, 14, TEXT, true);
        TextView detail = text(desc, 11, MUTED, false);
        labels.addView(name); labels.addView(detail);
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        TextView choose = text(action + "  ›", 12, accent, true);
        choose.setPadding(dp(8), dp(6), dp(4), dp(6));
        row.addView(choose);
        card.addView(row);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(8);
        card.setLayoutParams(p);
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> {
            card.animate().scaleX(.975f).scaleY(.975f).setDuration(90).withEndAction(() ->
                    card.animate().scaleX(1f).scaleY(1f).setDuration(150).start()).start();
            if (title.equals("HOOK")) {
                Toast.makeText(this, "Hook area is UI/configuration only", Toast.LENGTH_SHORT).show();
            } else {
                Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                pick.setType("*/*");
                pick.addCategory(Intent.CATEGORY_OPENABLE);
                try { startActivityForResult(pick, title.equals("ACCESS") ? 10 : 11); }
                catch (Exception ex) { Toast.makeText(this, "File picker unavailable", Toast.LENGTH_SHORT).show(); }
            }
        });
        card.setOnLongClickListener(v -> {
            Toast.makeText(this, title + " • " + desc, Toast.LENGTH_SHORT).show(); return true;
        });
        return card;
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null && data.getData() != null) {
            String section = requestCode == 10 ? "ACCESS" : "CLASSES.DEX";
            Toast.makeText(this, section + " file selected", Toast.LENGTH_SHORT).show();
        }
    }

    private void dismissAnimated(Dialog d) {
        View v = d.findViewById(android.R.id.content);
        if (v != null) v.animate().alpha(0f).scaleX(.95f).scaleY(.95f).setDuration(180).withEndAction(d::dismiss).start();
        else d.dismiss();
    }
    private void pulse(View v) {
        v.animate().alpha(.55f).setDuration(700).withEndAction(() -> {
            if (dialog != null && dialog.isShowing()) v.animate().alpha(1f).setDuration(700).withEndAction(() -> {
                if (dialog != null && dialog.isShowing()) pulse(v);
            }).start();
        }).start();
    }
    private LinearLayout vertical() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private TextView button(String label, int accent) {
        TextView t = text(label, 13, accent, true); t.setGravity(Gravity.CENTER);
        t.setBackground(shape(0xFF151821, accent, 1, 13)); t.setClickable(true); t.setFocusable(true);
        t.setOnTouchListener((v,e) -> { if(e.getAction()==0) v.animate().scaleX(.97f).scaleY(.97f).setDuration(90).start(); if(e.getAction()==1 || e.getAction()==3) v.animate().scaleX(1f).scaleY(1f).setDuration(150).start(); return false; });
        return t;
    }
    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    private GradientDrawable shape(int fill, int stroke, int strokeDp, int radiusDp) {
        GradientDrawable g = new GradientDrawable(); g.setColor(fill); g.setCornerRadius(dp(radiusDp));
        g.setStroke(dp(strokeDp), stroke); return g;
    }
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
}
