package com.example.neonkb;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(14, 16, 23);
    private static final int CARD = Color.rgb(25, 28, 39);
    private static final int ACCENT = Color.rgb(157, 125, 255);
    private static final int TEXT = Color.rgb(246, 245, 250);
    private static final int MUTED = Color.rgb(160, 163, 180);
    private TextView status;

    private int dp(float v) {
        return (int)(v * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(22), dp(22), dp(28));
        scroll.addView(page);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView mark = text("N", 20, TEXT, true);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(roundRect(ACCENT, dp(13), ACCENT));
        header.addView(mark, new LinearLayout.LayoutParams(dp(42), dp(42)));

        LinearLayout brandBlock = new LinearLayout(this);
        brandBlock.setOrientation(LinearLayout.VERTICAL);
        brandBlock.setPadding(dp(12), 0, 0, 0);
        brandBlock.addView(text("NEON", 14, TEXT, true));
        brandBlock.addView(text("KEYBOARD STUDIO", 9, MUTED, true));
        header.addView(brandBlock, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView version = text("V3.1", 10, ACCENT, true);
        version.setPadding(dp(11), dp(7), dp(11), dp(7));
        version.setBackground(roundRect(Color.rgb(43, 36, 67), dp(10), Color.TRANSPARENT));
        header.addView(version);
        page.addView(header);

        TextView eyebrow = text("YOUR PHONE. YOUR FLOW.", 10, ACCENT, true);
        eyebrow.setLetterSpacing(0.16f);
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1, -2);
        ep.topMargin = dp(34);
        page.addView(eyebrow, ep);

        TextView title = text("Type in\nyour own style.", 34, TEXT, true);
        title.setLineSpacing(dp(1), 1f);
        LinearLayout.LayoutParams titleP = new LinearLayout.LayoutParams(-1, -2);
        titleP.topMargin = dp(9);
        page.addView(title, titleP);

        TextView subtitle = text("A clean, expressive keyboard with a little neon attitude.", 14, MUTED, false);
        subtitle.setLineSpacing(dp(4), 1f);
        LinearLayout.LayoutParams subP = new LinearLayout.LayoutParams(-1, -2);
        subP.topMargin = dp(10);
        subP.bottomMargin = dp(22);
        page.addView(subtitle, subP);

        page.addView(buildPreview(), new LinearLayout.LayoutParams(-1, -2));

        TextView setupTitle = text("GETTING STARTED", 10, MUTED, true);
        setupTitle.setLetterSpacing(0.15f);
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(-1, -2);
        stp.topMargin = dp(25);
        stp.bottomMargin = dp(11);
        page.addView(setupTitle, stp);

        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.VERTICAL);
        statusCard.setPadding(dp(16), dp(14), dp(16), dp(14));
        statusCard.setBackground(roundRect(CARD, dp(17), Color.rgb(45, 48, 63)));
        TextView statusTitle = text("Keyboard status", 14, TEXT, true);
        statusCard.addView(statusTitle);
        status = text("", 12, MUTED, false);
        LinearLayout.LayoutParams statusP = new LinearLayout.LayoutParams(-1, -2);
        statusP.topMargin = dp(6);
        statusCard.addView(status, statusP);
        LinearLayout.LayoutParams cardP = new LinearLayout.LayoutParams(-1, -2);
        cardP.bottomMargin = dp(12);
        page.addView(statusCard, cardP);

        TextView enable = actionButton("01", "Enable Neon Keyboard", "Open Android input settings");
        page.addView(enable, actionParams());
        enable.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));

        TextView choose = actionButton("02", "Select Neon Keyboard", "Choose it as your active keyboard");
        page.addView(choose, actionParams());
        choose.setOnClickListener(v -> {
            InputMethodManager imm = (InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        });

        TextView privacy = text("PRIVATE BY DESIGN  ·  NO INTERNET PERMISSION", 9, MUTED, true);
        privacy.setGravity(Gravity.CENTER);
        privacy.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams privacyP = new LinearLayout.LayoutParams(-1, dp(30));
        privacyP.topMargin = dp(17);
        page.addView(privacy, privacyP);

        setContentView(scroll);
        refreshStatus();
    }

    @Override protected void onResume() {
        super.onResume();
        if (status != null) refreshStatus();
    }

    private View buildPreview() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(13), dp(12), dp(13));
        card.setBackground(roundRect(CARD, dp(19), Color.rgb(48, 50, 68)));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView sampleLabel = text("LIVE PREVIEW", 9, MUTED, true);
        sampleLabel.setLetterSpacing(0.14f);
        top.addView(sampleLabel, new LinearLayout.LayoutParams(0, -2, 1f));
        top.addView(text("RU  ·  EN", 10, ACCENT, true));
        card.addView(top);

        TextView sample = text("The quick brown fox", 17, TEXT, false);
        LinearLayout.LayoutParams sampleP = new LinearLayout.LayoutParams(-1, dp(43));
        sampleP.topMargin = dp(7);
        card.addView(sample, sampleP);

        String[][] rows = {
            {"q","w","e","r","t","y","u","i","o","p"},
            {"a","s","d","f","g","h","j","k","l"},
            {"⇧","z","x","c","v","b","n","m","⌫"}
        };
        for (String[] row : rows) {
            LinearLayout line = new LinearLayout(this);
            line.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(32));
            lp.topMargin = dp(4);
            card.addView(line, lp);
            for (String letter : row) {
                TextView key = text(letter, 11, TEXT, true);
                key.setGravity(Gravity.CENTER);
                key.setBackground(roundRect(Color.rgb(43, 46, 61), dp(7), Color.rgb(57, 59, 76)));
                LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(0, -1, 1f);
                kp.setMargins(dp(2), 0, dp(2), 0);
                line.addView(key, kp);
            }
        }
        return card;
    }

    private TextView actionButton(String number, String title, String detail) {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_VERTICAL);
        content.setPadding(dp(15), 0, dp(15), 0);

        TextView button = new TextView(this);
        button.setText(number + "     " + title + "\n          " + detail + "     ›");
        button.setTextColor(TEXT);
        button.setTextSize(14);
        button.setLineSpacing(dp(3), 1f);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setGravity(Gravity.CENTER_VERTICAL);
        button.setBackground(ripple(roundRect(Color.rgb(39, 35, 57), dp(15), Color.rgb(82, 68, 119))));
        button.setPadding(dp(15), dp(12), dp(15), dp(12));
        button.setClickable(true);
        button.setFocusable(true);
        button.setOnTouchListener((v, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.985f).scaleY(0.985f).setDuration(70).start();
            } else if (event.getAction() == android.view.MotionEvent.ACTION_UP ||
                       event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).setDuration(90).start();
            }
            return false;
        });
        return button;
    }

    private LinearLayout.LayoutParams actionParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(66));
        p.bottomMargin = dp(9);
        return p;
    }

    private void refreshStatus() {
        boolean enabled = false;
        InputMethodManager imm = (InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            for (InputMethodInfo info : imm.getEnabledInputMethodList()) {
                if (getPackageName().equals(info.getPackageName())) {
                    enabled = true;
                    break;
                }
            }
        }
        status.setText(enabled
            ? "Neon Keyboard is enabled. Choose it from the keyboard switcher to start typing."
            : "One quick step left: enable Neon Keyboard in Android settings.");
        status.setTextColor(enabled ? Color.rgb(180, 160, 255) : MUTED);
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return t;
    }

    private android.graphics.drawable.Drawable ripple(GradientDrawable shape) {
        return new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(Color.argb(35, 205, 190, 255)),
            shape, roundRect(Color.WHITE, dp(15), Color.WHITE));
    }

    private GradientDrawable roundRect(int color, float radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        if (stroke != Color.TRANSPARENT) d.setStroke(dp(1), stroke);
        return d;
    }
}