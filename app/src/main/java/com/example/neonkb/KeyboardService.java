package com.example.neonkb;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.LinearLayout;
import android.widget.TextView;

public class KeyboardService extends InputMethodService {
    private static final int BG = Color.rgb(17, 19, 27);
    private static final int SURFACE = Color.rgb(29, 32, 44);
    private static final int SURFACE_ALT = Color.rgb(39, 42, 57);
    private static final int ACCENT = Color.rgb(157, 125, 255);
    private static final int TEXT = Color.rgb(245, 244, 250);
    private static final int MUTED = Color.rgb(157, 160, 178);

    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout keyboard;
    private boolean shifted;
    private boolean capsLock;
    private boolean symbols;
    private boolean russian = true;
    private boolean repeatingDelete;

    private final String[][] en = {
        {"q","w","e","r","t","y","u","i","o","p"},
        {"a","s","d","f","g","h","j","k","l"},
        {"⇧","z","x","c","v","b","n","m","⌫"},
        {"?123",",","☺","space",".","↵"}
    };
    private final String[][] ru = {
        {"й","ц","у","к","е","н","г","ш","щ","з","х"},
        {"ф","ы","в","а","п","р","о","л","д","ж","э"},
        {"⇧","я","ч","с","м","и","т","ь","б","ю","⌫"},
        {"?123",",","☺","space",".","↵"}
    };
    private final String[][] nums = {
        {"1","2","3","4","5","6","7","8","9","0"},
        {"@","#","$","%","&","-","+","(",")"},
        {"=","*","\"","' ",":",";","!","?","⌫"},
        {"ABC",",","☺","space",".","↵"}
    };

    @Override public View onCreateInputView() {
        keyboard = new LinearLayout(this);
        keyboard.setOrientation(LinearLayout.VERTICAL);
        keyboard.setGravity(Gravity.CENTER_HORIZONTAL);
        keyboard.setPadding(dp(7), dp(8), dp(7), dp(7));
        keyboard.setBackgroundColor(BG);
        renderKeys();
        return keyboard;
    }

    private void renderKeys() {
        if (keyboard == null) return;
        keyboard.removeAllViews();

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, dp(34));
        tp.bottomMargin = dp(8);
        keyboard.addView(toolbar, tp);

        TextView language = toolChip(russian ? "RU  ⌄" : "EN  ⌄", ACCENT);
        language.setOnClickListener(v -> switchLanguage());
        toolbar.addView(language, new LinearLayout.LayoutParams(dp(62), -1));

        TextView brand = new TextView(this);
        brand.setText("NEON  /  KEYBOARD");
        brand.setTextColor(MUTED);
        brand.setTextSize(10);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        brand.setGravity(Gravity.CENTER);
        brand.setLetterSpacing(0.12f);
        toolbar.addView(brand, new LinearLayout.LayoutParams(0, -1, 1f));

        TextView emoji = toolChip("☺", SURFACE_ALT);
        emoji.setOnClickListener(v -> commit("😊"));
        toolbar.addView(emoji, new LinearLayout.LayoutParams(dp(42), -1));

        String[][] layout = symbols ? nums : (russian ? ru : en);
        for (int i = 0; i < layout.length; i++) {
            addKeyRow(layout[i], i == layout.length - 1 ? 49 : 47);
        }

        TextView footer = new TextView(this);
        footer.setText("•  " + (symbols ? "123  /  SYMBOLS" : russian ? "РУССКАЯ РАСКЛАДКА" : "ENGLISH LAYOUT"));
        footer.setTextColor(Color.rgb(105, 108, 128));
        footer.setTextSize(9);
        footer.setGravity(Gravity.CENTER);
        footer.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, dp(15));
        fp.topMargin = dp(1);
        keyboard.addView(footer, fp);
    }

    private void addKeyRow(String[] keys, int height) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, dp(height));
        rp.bottomMargin = dp(6);
        keyboard.addView(row, rp);

        for (String key : keys) {
            TextView button = new TextView(this);
            button.setText(labelFor(key));
            button.setGravity(Gravity.CENTER);
            button.setTextColor(TEXT);
            button.setTextSize(textSize(key));
            button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            button.setIncludeFontPadding(false);
            button.setBackground(keyBackground(key));
            button.setClickable(true);
            button.setFocusable(true);

            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, weight(key));
            p.setMargins(dp(2), 0, dp(2), 0);
            row.addView(button, p);

            button.setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    v.animate().scaleX(0.94f).scaleY(0.92f).setDuration(75).start();
                } else if (event.getAction() == MotionEvent.ACTION_UP ||
                           event.getAction() == MotionEvent.ACTION_CANCEL) {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(95).start();
                }
                return false;
            });

            if (key.equals("⌫")) {
                button.setOnLongClickListener(v -> {
                    startDeleteRepeat();
                    return true;
                });
                button.setOnTouchListener((v, event) -> {
                    if (event.getAction() == MotionEvent.ACTION_DOWN) {
                        v.animate().scaleX(0.94f).scaleY(0.92f).setDuration(75).start();
                    } else if (event.getAction() == MotionEvent.ACTION_UP ||
                               event.getAction() == MotionEvent.ACTION_CANCEL) {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(95).start();
                        stopDeleteRepeat();
                    }
                    return false;
                });
            }

            button.setOnClickListener(v -> {
                button.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
                handleKey(key);
            });
        }
    }

    private String labelFor(String key) {
        if (key.equals("space")) return russian ? "Русский" : "English";
        if (key.length() == 1 && !isControl(key) && !symbols) {
            return shifted || capsLock ? key.toUpperCase() : key;
        }
        return key;
    }

    private float textSize(String key) {
        if (key.equals("space")) return 11;
        if (key.equals("?123") || key.equals("ABC") || key.equals("↵") || key.equals("⇧") || key.equals("⌫")) return 15;
        return 17;
    }

    private float weight(String key) {
        if (key.equals("space")) return 2.5f;
        if (key.equals("⇧") || key.equals("⌫")) return 1.35f;
        if (key.equals("?123") || key.equals("ABC") || key.equals("↵")) return 1.45f;
        if (key.equals("☺")) return 1.05f;
        return 1f;
    }

    private boolean isControl(String key) {
        return key.equals("⇧") || key.equals("⌫") || key.equals("↵") ||
               key.equals("?123") || key.equals("ABC") || key.equals("☺");
    }

    private TextView toolChip(String text, int color) {
        TextView chip = new TextView(this);
        chip.setText(text);
        chip.setTextColor(TEXT);
        chip.setTextSize(12);
        chip.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        chip.setGravity(Gravity.CENTER);
        chip.setBackground(roundRect(color, dp(12), Color.TRANSPARENT));
        chip.setClickable(true);
        return chip;
    }

    private android.graphics.drawable.Drawable keyBackground(String key) {
        int fill = SURFACE;
        int stroke = Color.rgb(47, 50, 66);
        if (key.equals("⇧") || key.equals("⌫") || key.equals("?123") || key.equals("ABC")) {
            fill = SURFACE_ALT;
            stroke = Color.rgb(77, 70, 105);
        } else if (key.equals("↵")) {
            fill = ACCENT;
            stroke = ACCENT;
        } else if (key.equals("space")) {
            fill = Color.rgb(34, 37, 51);
        }
        GradientDrawable shape = roundRect(fill, dp(10), stroke);
        GradientDrawable mask = roundRect(Color.WHITE, dp(10), Color.WHITE);
        return new RippleDrawable(ColorStateList.valueOf(Color.argb(48, 210, 198, 255)), shape, mask);
    }

    private GradientDrawable roundRect(int color, float radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        if (stroke != Color.TRANSPARENT) d.setStroke(dp(1), stroke);
        return d;
    }

    private void switchLanguage() {
        russian = !russian;
        symbols = false;
        shifted = false;
        capsLock = false;
        renderKeys();
    }

    private void handleKey(String key) {
        if (key.equals("⇧")) {
            if (shifted) capsLock = !capsLock;
            shifted = !shifted;
            renderKeys();
            return;
        }
        if (key.equals("?123")) { symbols = true; shifted = false; renderKeys(); return; }
        if (key.equals("ABC")) { symbols = false; shifted = false; renderKeys(); return; }
        if (key.equals("☺")) { commit("😊"); return; }
        if (key.equals("⌫")) { deleteOne(); return; }
        if (key.equals("↵")) { sendEnter(); return; }
        if (key.equals("space")) { commit(" "); return; }
        if (key.equals("," ) || key.equals(".")) { commit(key); return; }

        commit((shifted || capsLock) && !symbols ? key.toUpperCase() : key);
        if (shifted && !capsLock) {
            shifted = false;
            renderKeys();
        }
    }

    private void commit(String value) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.commitText(value, 1);
    }

    private void sendEnter() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        EditorInfo info = getCurrentInputEditorInfo();
        if (info != null && info.imeOptions != EditorInfo.IME_ACTION_NONE &&
            info.imeOptions != EditorInfo.IME_ACTION_UNSPECIFIED) {
            if (!ic.performEditorAction(info.imeOptions & EditorInfo.IME_MASK_ACTION)) {
                ic.commitText("\n", 1);
            }
        } else {
            ic.commitText("\n", 1);
        }
    }

    private void deleteOne() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence before = ic.getTextBeforeCursor(2, 0);
        if (before != null && before.length() == 2 &&
            Character.isSurrogatePair(before.charAt(0), before.charAt(1))) {
            ic.deleteSurroundingText(2, 0);
        } else {
            ic.deleteSurroundingText(1, 0);
        }
    }

    private final Runnable deleteRunnable = new Runnable() {
        @Override public void run() {
            if (!repeatingDelete) return;
            deleteOne();
            handler.postDelayed(this, 55);
        }
    };

    private void startDeleteRepeat() {
        if (repeatingDelete) return;
        repeatingDelete = true;
        handler.postDelayed(deleteRunnable, 330);
    }

    private void stopDeleteRepeat() {
        repeatingDelete = false;
        handler.removeCallbacks(deleteRunnable);
    }

    private int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override public void onDestroy() {
        stopDeleteRepeat();
        super.onDestroy();
    }
}