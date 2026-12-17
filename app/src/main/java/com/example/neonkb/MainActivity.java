package com.example.neonkb;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;

public class MainActivity extends Activity {
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(24), dp(24), dp(24), dp(24));
        root.setBackgroundColor(Color.rgb(17,18,30));

        TextView title = new TextView(this);
        title.setText("NEON KEYBOARD");
        title.setTextColor(Color.WHITE);
        title.setTextSize(27);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(60)));

        TextView subtitle = new TextView(this);
        subtitle.setText("Твоя клавиатура. Твой стиль.\nВерсия 3.0");
        subtitle.setTextColor(Color.rgb(175,165,220));
        subtitle.setTextSize(15);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(70));
        sp.bottomMargin = dp(28);
        root.addView(subtitle, sp);

        Button enable = makeButton("1. Включить Neon Keyboard");
        root.addView(enable, buttonParams());
        enable.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));

        Button choose = makeButton("2. Выбрать клавиатуру");
        root.addView(choose, buttonParams());
        choose.setOnClickListener(v -> {
            InputMethodManager imm = (InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        });

        TextView note = new TextView(this);
        note.setText("После включения выбери Neon Keyboard в списке способов ввода.\nКлавиатура не отправляет введённый текст в интернет.");
        note.setTextColor(Color.LTGRAY);
        note.setTextSize(13);
        note.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, dp(90));
        np.topMargin = dp(22);
        root.addView(note, np);
        setContentView(root);
    }

    private Button makeButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(15);
        b.setBackground(bg());
        return b;
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(54));
        p.setMargins(0, dp(7), 0, dp(7));
        return p;
    }

    private GradientDrawable bg() {
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.rgb(65,53,108));
        d.setCornerRadius(dp(14));
        d.setStroke(dp(1), Color.rgb(135,111,220));
        return d;
    }
}