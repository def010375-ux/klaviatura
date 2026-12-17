package com.example.neonkb;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputConnection;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class KeyboardService extends InputMethodService {
    private LinearLayout keyboard;
    private boolean shifted = false;
    private boolean symbols = false;

    private final String[][] letters = {
        {"q","w","e","r","t","y","u","i","o","p"},
        {"a","s","d","f","g","h","j","k","l"},
        {"⇧","z","x","c","v","b","n","m","⌫"},
        {"?123",",","☻","space",".","↵"}
    };

    private final String[][] numbers = {
        {"1","2","3","4","5","6","7","8","9","0"},
        {"@","#","$","%","&","-","+","(",")"},
        {"⇧","*","\"","' ",":",";","!","?","⌫"},
        {"ABC",",","☻","space",".","↵"}
    };

    @Override
    public View onCreateInputView() {
        keyboard = new LinearLayout(this);
        keyboard.setOrientation(LinearLayout.VERTICAL);
        keyboard.setPadding(dp(5), dp(8), dp(5), dp(8));
        keyboard.setBackgroundColor(Color.rgb(17, 18, 30));
        renderKeys();
        return keyboard;
    }

    private void renderKeys() {
        keyboard.removeAllViews();
        String[][] layout = symbols ? numbers : letters;
        for (int r = 0; r < layout.length; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(49));
            rowParams.bottomMargin = dp(6);
            keyboard.addView(row, rowParams);

            for (String key : layout[r]) {
                Button button = new Button(this);
                String label = key.equals("space") ? " " : key;
                if (key.length() == 1 && !key.equals("☻") && !key.equals("⇧"))
                    label = shifted && !symbols ? key.toUpperCase() : key;
                if (key.equals("space")) label = "English  •  Русский";
                button.setText(label);
                button.setAllCaps(false);
                button.setTextSize(key.equals("space") ? 11 : 17);
                button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                button.setTextColor(Color.WHITE);
                button.setPadding(0, 0, 0, 0);
                button.setMinWidth(0);
                button.setMinimumWidth(0);
                button.setBackground(roundColor(isSpecial(key) ? Color.rgb(67, 55, 112) : Color.rgb(39, 41, 61)));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(46), keyWeight(key));
                p.setMargins(dp(2), 0, dp(2), 0);
                row.addView(button, p);
                final String value = key;
                button.setOnClickListener(v -> handleKey(value));
            }
        }
        TextView footer = new TextView(this);
        footer.setText("NEON KEYBOARD  •  tap 🌐 to switch keyboards");
        footer.setTextColor(Color.rgb(155, 143, 220));
        footer.setTextSize(10);
        footer.setGravity(Gravity.CENTER);
        keyboard.addView(footer, new LinearLayout.LayoutParams(-1, dp(17)));
    }

    private boolean isSpecial(String k) {
        return k.equals("⇧") || k.equals("⌫") || k.equals("↵") || k.equals("?123") || k.equals("ABC");
    }

    private float keyWeight(String k) {
        if (k.equals("space")) return 4.2f;
        if (k.equals("⇧") || k.equals("⌫") || k.equals("?123") || k.equals("ABC")) return 1.5f;
        if (k.equals("☻")) return 1.15f;
        return 1f;
    }

    private void handleKey(String key) {
        if (key.equals("⇧")) { shifted = !shifted; renderKeys(); return; }
        if (key.equals("?123")) { symbols = true; renderKeys(); return; }
        if (key.equals("ABC")) { symbols = false; renderKeys(); return; }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        switch (key) {
            case "⌫": ic.deleteSurroundingText(1, 0); break;
            case "↵": ic.commitText("\n", 1); break;
            case "space": ic.commitText(" ", 1); break;
            case "☻": ic.commitText("😊", 1); break;
            default:
                String out = shifted && !symbols ? key.toUpperCase() : key;
                ic.commitText(out, 1);
                if (shifted) { shifted = false; renderKeys(); }
        }
    }

    private GradientDrawable roundColor(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(9));
        d.setStroke(dp(1), Color.rgb(83, 72, 135));
        return d;
    }

    private int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }
}