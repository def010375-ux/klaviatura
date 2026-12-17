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
    private boolean shifted = false, symbols = false, russian = true;

    private final String[][] en = {
        {"q","w","e","r","t","y","u","i","o","p"},
        {"a","s","d","f","g","h","j","k","l"},
        {"⇧","z","x","c","v","b","n","m","⌫"},
        {"?123",",","🌐","☻","space",".","↵"}
    };
    private final String[][] ru = {
        {"й","ц","у","к","е","н","г","ш","щ","з","х"},
        {"ф","ы","в","а","п","р","о","л","д","ж","э"},
        {"⇧","я","ч","с","м","и","т","ь","б","ю","⌫"},
        {"?123",",","🌐","☻","space",".","↵"}
    };
    private final String[][] nums = {
        {"1","2","3","4","5","6","7","8","9","0"},
        {"@","#","$","%","&","-","+","(",")"},
        {"⇧","*","\"","' ",":",";","!","?","⌫"},
        {"ABC",",","🌐","☻","space",".","↵"}
    };

    @Override public View onCreateInputView() {
        keyboard = new LinearLayout(this);
        keyboard.setOrientation(LinearLayout.VERTICAL);
        keyboard.setPadding(dp(5), dp(8), dp(5), dp(8));
        keyboard.setBackgroundColor(Color.rgb(17,18,30));
        renderKeys();
        return keyboard;
    }

    private void renderKeys() {
        keyboard.removeAllViews();
        String[][] layout = symbols ? nums : (russian ? ru : en);
        for (String[] keys : layout) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, dp(49));
            rp.bottomMargin = dp(6);
            keyboard.addView(row, rp);
            for (String key : keys) {
                Button b = new Button(this);
                String label = key;
                if (key.equals("space")) label = "space";
                else if (key.length() == 1 && !key.equals("☻") && !key.equals("🌐"))
                    label = shifted && !symbols ? key.toUpperCase() : key;
                b.setText(label);
                b.setAllCaps(false);
                b.setTextSize(key.equals("space") ? 12 : 17);
                b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                b.setTextColor(Color.WHITE);
                b.setPadding(0,0,0,0);
                b.setMinWidth(0);
                b.setMinimumWidth(0);
                b.setBackground(keyBg(isSpecial(key) ? Color.rgb(67,55,112) : Color.rgb(39,41,61)));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(46), weight(key));
                p.setMargins(dp(2),0,dp(2),0);
                row.addView(b,p);
                b.setOnClickListener(v -> handleKey(key));
            }
        }
        TextView footer = new TextView(this);
        footer.setText("NEON KEYBOARD  •  " + (russian ? "РУССКИЙ" : "ENGLISH"));
        footer.setTextColor(Color.rgb(155,143,220));
        footer.setTextSize(10);
        footer.setGravity(Gravity.CENTER);
        keyboard.addView(footer,new LinearLayout.LayoutParams(-1,dp(17)));
    }

    private boolean isSpecial(String k) {
        return k.equals("⇧") || k.equals("⌫") || k.equals("↵") || k.equals("?123") || k.equals("ABC") || k.equals("🌐");
    }
    private float weight(String k) {
        if (k.equals("space")) return 2.7f;
        if (k.equals("⇧") || k.equals("⌫") || k.equals("?123") || k.equals("ABC")) return 1.45f;
        if (k.equals("🌐") || k.equals("☻")) return 1.2f;
        return 1f;
    }
    private void handleKey(String key) {
        if (key.equals("⇧")) { shifted = !shifted; renderKeys(); return; }
        if (key.equals("?123")) { symbols = true; renderKeys(); return; }
        if (key.equals("ABC")) { symbols = false; renderKeys(); return; }
        if (key.equals("🌐")) { russian = !russian; symbols = false; shifted = false; renderKeys(); return; }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        switch (key) {
            case "⌫": ic.deleteSurroundingText(1,0); break;
            case "↵": ic.commitText("\n",1); break;
            case "space": ic.commitText(" ",1); break;
            case "☻": ic.commitText("😊",1); break;
            default:
                ic.commitText(shifted && !symbols ? key.toUpperCase() : key,1);
                if (shifted) { shifted = false; renderKeys(); }
        }
    }
    private GradientDrawable keyBg(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(9));
        d.setStroke(dp(1),Color.rgb(83,72,135)); return d;
    }
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
}