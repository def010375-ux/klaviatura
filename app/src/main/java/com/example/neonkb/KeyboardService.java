package com.example.neonkb;

import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class KeyboardService extends InputMethodService {
    private static final int BG = Color.rgb(17, 19, 27);
    private static final int SURFACE = Color.rgb(29, 32, 44);
    private static final int SURFACE_ALT = Color.rgb(39, 42, 57);
    private static final int ACCENT = Color.rgb(157, 125, 255);
    private static final int TEXT = Color.rgb(245, 244, 250);
    private static final int MUTED = Color.rgb(157, 160, 178);

    private final Handler handler = new Handler(Looper.getMainLooper());
    private FrameLayout root;
    private LinearLayout keyboard;
    private boolean shifted, capsLock, symbols, russian = true, repeatingDelete;
    private String activeEmojiCategory = "Недавние";
    private String emojiQuery = "";
    private final Map<String, String> emojiCatalog = new LinkedHashMap<>();

    private final String[][] en = {
        {"q","w","e","r","t","y","u","i","o","p"},
        {"a","s","d","f","g","h","j","k","l"},
        {"⇧","z","x","c","v","b","n","m","⌫"},
        {"?123",",","☺","space",".","↵"}
    };
    private final String[][] ru = {
        {"ё","й","ц","у","к","е","н","г","ш","щ","з","х"},
        {"ф","ы","в","а","п","р","о","л","д","ж","э"},
        {"⇧","я","ч","с","м","и","т","ь","б","ю","⌫"},
        {"?123",",","☺","space",".","↵"}
    };
    private final String[][] nums = {
        {"1","2","3","4","5","6","7","8","9","0"},
        {"@","#","$","%","&","-","+","(",")"},
        {"=","*","\"","'",":",";","!","?","⌫"},
        {"ABC",",","☺","space",".","↵"}
    };

    private void initEmojiCatalog() {
        emojiCatalog.put("Недавние", "");
        emojiCatalog.put("Смайлы", "😀 😃 😄 😁 😆 😅 😂 🤣 🥲 ☺️ 😊 😇 🙂 🙃 😉 😌 😍 🥰 😘 😗 😙 😚 😋 😛 😝 😜 🤪 🤨 🧐 🤓 😎 🥸 🤩 🥳 😏 😒 😞 😔 😟 😕 🙁 ☹️ 😣 😖 😫 😩 🥺 😢 😭 😤 😠 😡 🤬 🤯 😳 🥵 🥶 😱 😨 😰 😥 😓 🤗 🤔 🫣 🤭 🫢 🫡 🤫 🫠 🤥 😶 😐 😑 😬 🙄 😯 😦 😧 😮 😲 🥱 😴 🤤 😪 😵 🫥 🤐 🥴 🤢 🤮 🤧 😷 🤒 🤕 🤑 🤠 😈 👿 👹 👺 💀 ☠️ 👻 👽 👾 🤖 💩");
        emojiCatalog.put("Жесты", "👋 🤚 🖐️ ✋ 🖖 🫱 🫲 🫳 🫴 👌 🤌 🤏 ✌️ 🤞 🫰 🤟 🤘 🤙 👈 👉 👆 🖕 👇 ☝️ 🫵 👍 👎 ✊ 👊 🤛 🤜 👏 🙌 🫶 👐 🤲 🙏 ✍️ 💅 🤳 💪 🦾 🦿 🦵 🦶 👂 🦻 👃 🧠 🫀 🫁 🦷 🦴 👀 👁️ 👅 👄 🫦");
        emojiCatalog.put("Люди", "👶 🧒 👦 👧 🧑 👨 👩 🧔 👴 👵 🧓 🙍 🙎 🙅 🙆 💁 🙋 🧏 🙇 🤦 🤷 👮 🕵️ 💂 🥷 👷 🫅 🤴 👸 👳 👲 🧕 🤵 👰 🤰 🫃 🫄 🤱 👼 🎅 🤶 🧑‍🎄 🦸 🦹 🧙 🧚 🧛 🧜 🧝 🧞 🧟 💆 💇 🚶 🧍 🧎 🏃 💃 🕺 🕴️ 👯 🧖 🧗 🤺 🏇 ⛷️ 🏂 🏌️ 🏄 🚣 🏊 ⛹️ 🏋️ 🚴 🚵 🤸 🤼 🤽 🤾 🤹 🧘 🛀 🛌");
        emojiCatalog.put("Животные", "🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐻‍❄️ 🐨 🐯 🦁 🐮 🐷 🐽 🐸 🐵 🙈 🙉 🙊 🐒 🦍 🦧 🐔 🐧 🐦 🐤 🐣 🐥 🦆 🦅 🦉 🦇 🐺 🐗 🐴 🦄 🐝 🪱 🐛 🦋 🐌 🐞 🐜 🪰 🪲 🪳 🦟 🦗 🕷️ 🦂 🐢 🐍 🦎 🦖 🦕 🐙 🦑 🦐 🦞 🦀 🐡 🐠 🐟 🐬 🐳 🐋 🦈 🦭 🐊 🐅 🐆 🦓 🦍 🦣 🐘 🦛 🦏 🐪 🐫 🦒 🦘 🦬 🐃 🐂 🐄 🐎 🐖 🐏 🐑 🦙 🐐 🦌 🐕 🦮 🐕‍🦺 🐈 🐈‍⬛ 🪶 🐓 🦃 🦤 🦚 🦜 🦢 🦩 🕊️ 🐇 🦝 🦨 🦡 🦫 🦦 🦥 🐁 🐀 🐿️ 🦔");
        emojiCatalog.put("Природа", "🌵 🎄 🌲 🌳 🌴 🪵 🌱 🌿 ☘️ 🍀 🎍 🪴 🎋 🍃 🍂 🍁 🪺 🪹 🍄 🐚 🌾 💐 🌷 🪷 🌹 🥀 🌺 🌸 🌼 🌻 🌞 🌝 🌛 🌜 🌚 🌕 🌖 🌗 🌘 🌑 🌒 🌓 🌔 🌙 🌎 🌍 🌏 🪐 💫 ⭐ 🌟 ✨ ⚡ ☄️ 💥 🔥 🌪️ 🌈 ☀️ 🌤️ ⛅ 🌥️ ☁️ 🌦️ 🌧️ ⛈️ 🌩️ 🌨️ ❄️ ☃️ ⛄ 🌬️ 💨 💧 💦 ☔ 🌊");
        emojiCatalog.put("Еда", "🍏 🍎 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🫐 🍈 🍒 🍑 🥭 🍍 🥥 🥝 🍅 🫒 🥑 🍆 🥔 🥕 🌽 🌶️ 🫑 🥒 🥬 🥦 🧄 🧅 🍄 🥜 🌰 🍞 🥐 🥖 🫓 🥨 🥯 🥞 🧇 🧀 🍖 🍗 🥩 🥓 🍔 🍟 🍕 🌭 🥪 🌮 🌯 🫔 🥙 🧆 🥚 🍳 🥘 🍲 🫕 🥣 🥗 🍿 🧈 🧂 🥫 🍱 🍘 🍙 🍚 🍛 🍜 🍝 🍠 🍢 🍣 🍤 🍥 🥮 🍡 🥟 🥠 🥡 🦪 🍦 🍧 🍨 🍩 🍪 🎂 🍰 🧁 🥧 🍫 🍬 🍭 🍮 🍯 🍼 🥛 ☕ 🫖 🍵 🧃 🥤 🧋 🍶 🍺 🍻 🥂 🍷 🥃 🍸 🍹 🧉 🧊");
        emojiCatalog.put("Транспорт", "🚗 🚕 🚙 🚌 🚎 🏎️ 🚓 🚑 🚒 🚐 🛻 🚚 🚛 🚜 🦯 🦽 🦼 🛴 🚲 🛵 🏍️ 🛺 🚨 🚔 🚍 🚘 🚖 🚡 🚠 🚟 🚃 🚋 🚞 🚝 🚄 🚅 🚈 🚂 🚆 🚇 🚊 🚉 ✈️ 🛫 🛬 🛩️ 💺 🛰️ 🚀 🛸 🚁 🛶 ⛵ 🚤 🛥️ 🛳️ ⛴️ 🚢 ⚓ 🛟");
        emojiCatalog.put("Спорт", "⚽ 🏀 🏈 ⚾ 🥎 🎾 🏐 🏉 🥏 🎱 🪀 🏓 🏸 🏒 🏑 🥍 🏏 🪃 🥅 ⛳ 🪁 🏹 🎣 🤿 🥊 🥋 🎽 🛹 🛼 🛷 ⛸️ 🥌 🎿 🏆 🥇 🥈 🥉 🏅 🎖️ 🏵️ 🎗️ 🎫 🎟️ 🎪 🤹 🎭 🩰 🎨 🎬 🎤 🎧 🎼 🎹 🥁 🪘 🎷 🎺 🎸 🪕 🎻");
        emojiCatalog.put("Предметы", "⌚ 📱 📲 💻 ⌨️ 🖥️ 🖨️ 🖱️ 🖲️ 💽 💾 💿 📀 📼 📷 📸 📹 🎥 📽️ 🎞️ 📞 ☎️ 📟 📠 🔋 🪫 🔌 💡 🔦 🕯️ 🪔 🧯 🛢️ 💸 💵 💴 💶 💷 🪙 💰 💳 🧾 💎 ⚖️ 🪜 🧰 🪛 🔧 🔨 ⚒️ 🛠️ ⛏️ 🪚 🔩 ⚙️ 🧱 ⛓️ 🧲 🔫 💣 🧨 🪓 🪃 🛡️ 🪬 🔮 📿 🧿 🪄 🎩 🧢 👑 🎓 🪖 🧣 🧤 🧥 🧦 👗 👘 🥻 🩱 🩲 🩳 👙 👚 👛 👜 👝 🎒 🩴 👞 👟 🥾 🥿 👠 👡 🩰 👢");
        emojiCatalog.put("Символы", "❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 🩷 🩵 🩶 💔 ❤️‍🔥 ❤️‍🩹 ❣️ 💕 💞 💓 💗 💖 💘 💝 💟 ☮️ ✝️ ☪️ 🕉️ ☸️ ✡️ 🔯 🕎 ☯️ ☦️ 🛐 ⛎ ♈ ♉ ♊ ♋ ♌ ♍ ♎ ♏ ♐ ♑ ♒ ♓ 🆔 ⚛️ 🉑 ☢️ ☣️ 📴 📳 🈶 🈚 🈸 🈺 🈷️ ✴️ 🆚 💮 🉐 ㊙️ ㊗️ 🈴 🈵 🈹 🈲 🅰️ 🅱️ 🆎 🆑 🅾️ 🆘 ❌ ⭕ 🛑 ⛔ 📛 🚫 💯 💢 ♨️ 🚷 🚯 🚳 🚱 🔞 📵 🚭 ❗ ❕ ❓ ❔ ‼️ ⁉️ 🔅 🔆〽️ ⚠️ 🚸 🔱 ⚜️ 🔰 ♻️ ✅ ❎ 🌐 💠 🌀 ➿ 🔃 🔄 🔙 🔚 🔛 🔜 🔝");
        emojiCatalog.put("Флаги", "🏳️ 🏴 🏁 🚩 🏳️‍🌈 🏳️‍⚧️ 🇷🇺 🇺🇦 🇳🇱 🇺🇸 🇬🇧 🇨🇦 🇩🇪 🇫🇷 🇮🇹 🇪🇸 🇵🇹 🇵🇱 🇯🇵 🇰🇷 🇨🇳 🇮🇳 🇧🇷 🇲🇽 🇦🇺 🇳🇿 🇸🇪 🇳🇴 🇫🇮 🇩🇰 🇨🇭 🇦🇹 🇧🇪 🇬🇷 🇹🇷 🇮🇱 🇸🇦 🇦🇪 🇪🇬 🇿🇦 🇦🇷 🇨🇱 🇨🇴 🇮🇩 🇹🇭 🇻🇳 🇵🇭 🇸🇬 🇲🇾 🇵🇰 🇧🇩 🇮🇪 🇮🇸 🇨🇿 🇸🇰 🇭🇺 🇷🇴 🇧🇬 🇭🇷 🇷🇸 🇸🇮 🇱🇹 🇱🇻 🇪🇪 🇺🇳");
    }

    @Override public View onCreateInputView() {
        initEmojiCatalog();
        root = new FrameLayout(this);
        keyboard = new LinearLayout(this);
        keyboard.setOrientation(LinearLayout.VERTICAL);
        keyboard.setGravity(Gravity.CENTER_HORIZONTAL);
        keyboard.setPadding(dp(7), dp(8), dp(7), dp(7));
        keyboard.setBackgroundColor(BG);
        root.addView(keyboard, new FrameLayout.LayoutParams(-1, -1));
        renderKeys();
        return root;
    }

    private void renderKeys() {
        if (keyboard == null) return;
        keyboard.removeAllViews();
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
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

        TextView emoji = toolChip("☺  Emoji", SURFACE_ALT);
        emoji.setOnClickListener(v -> showEmojiPicker());
        toolbar.addView(emoji, new LinearLayout.LayoutParams(dp(86), -1));

        String[][] layout = symbols ? nums : (russian ? ru : en);
        for (int i = 0; i < layout.length; i++) addKeyRow(layout[i], i == layout.length - 1 ? 49 : 47);

        TextView footer = new TextView(this);
        footer.setText("•  " + (symbols ? "123  /  SYMBOLS" : russian ? "РУССКАЯ РАСКЛАДКА · Ё" : "ENGLISH LAYOUT"));
        footer.setTextColor(Color.rgb(105, 108, 128));
        footer.setTextSize(9);
        footer.setGravity(Gravity.CENTER);
        footer.setLetterSpacing(0.12f);
        keyboard.addView(footer, new LinearLayout.LayoutParams(-1, dp(15)));
    }

    private void addKeyRow(String[] keys, int height) {
        LinearLayout row = new LinearLayout(this);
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
            p.setMargins(dp(1), 0, dp(1), 0);
            row.addView(button, p);
            button.setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_DOWN) v.animate().scaleX(.94f).scaleY(.92f).setDuration(75).start();
                else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) v.animate().scaleX(1f).scaleY(1f).setDuration(95).start();
                if (key.equals("⌫") && (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL)) stopDeleteRepeat();
                return false;
            });
            if (key.equals("⌫")) button.setOnLongClickListener(v -> { startDeleteRepeat(); return true; });
            button.setOnClickListener(v -> {
                button.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
                handleKey(key);
            });
        }
    }

    private String labelFor(String key) {
        if (key.equals("space")) return russian ? "Русский" : "English";
        if (key.length() == 1 && !isControl(key) && !symbols) return shifted || capsLock ? key.toUpperCase() : key;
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
        return key.equals("⇧") || key.equals("⌫") || key.equals("↵") || key.equals("?123") || key.equals("ABC") || key.equals("☺");
    }
    private TextView toolChip(String text, int color) {
        TextView chip = new TextView(this);
        chip.setText(text); chip.setTextColor(TEXT); chip.setTextSize(12);
        chip.setTypeface(Typeface.DEFAULT, Typeface.BOLD); chip.setGravity(Gravity.CENTER);
        chip.setBackground(roundRect(color, dp(12), Color.TRANSPARENT)); chip.setClickable(true);
        return chip;
    }
    private android.graphics.drawable.Drawable keyBackground(String key) {
        int fill = SURFACE, stroke = Color.rgb(47, 50, 66);
        if (key.equals("⇧") || key.equals("⌫") || key.equals("?123") || key.equals("ABC")) { fill = SURFACE_ALT; stroke = Color.rgb(77, 70, 105); }
        else if (key.equals("↵")) { fill = ACCENT; stroke = ACCENT; }
        else if (key.equals("space")) fill = Color.rgb(34, 37, 51);
        return new RippleDrawable(ColorStateList.valueOf(Color.argb(48, 210, 198, 255)), roundRect(fill, dp(10), stroke), roundRect(Color.WHITE, dp(10), Color.WHITE));
    }
    private GradientDrawable roundRect(int color, float radius, int stroke) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius);
        if (stroke != Color.TRANSPARENT) d.setStroke(dp(1), stroke);
        return d;
    }

    private void switchLanguage() { russian = !russian; symbols = false; shifted = false; capsLock = false; renderKeys(); }
    private void handleKey(String key) {
        if (key.equals("⇧")) { if (shifted) capsLock = !capsLock; shifted = !shifted; renderKeys(); return; }
        if (key.equals("?123")) { symbols = true; shifted = false; renderKeys(); return; }
        if (key.equals("ABC")) { symbols = false; shifted = false; renderKeys(); return; }
        if (key.equals("☺")) { showEmojiPicker(); return; }
        if (key.equals("⌫")) { deleteOne(); return; }
        if (key.equals("↵")) { sendEnter(); return; }
        if (key.equals("space")) { commit(" "); return; }
        if (key.equals(",") || key.equals(".")) { commit(key); return; }
        commit((shifted || capsLock) && !symbols ? key.toUpperCase() : key);
        if (shifted && !capsLock) { shifted = false; renderKeys(); }
    }

    private void commit(String value) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            ic.commitText(value, 1);
            if (value.length() == 1 && Character.isLetter(value.charAt(0))) checkDarknes(value);
        }
    }

    private final StringBuilder typedTail = new StringBuilder();
    private void checkDarknes(String value) {
        char c = Character.toLowerCase(value.charAt(0));
        typedTail.append(c);
        if (typedTail.length() > 7) typedTail.delete(0, typedTail.length() - 7);
        if (typedTail.toString().endsWith("darknes")) {
            typedTail.setLength(0);
            showDarknesEasterEgg();
        }
    }

    private void showDarknesEasterEgg() {
        if (root == null) return;
        final BlackHoleView effect = new BlackHoleView(this);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, -1);
        root.addView(effect, p);
        effect.setAlpha(0f);
        effect.animate().alpha(1f).setDuration(220).start();
        handler.postDelayed(() -> {
            if (root != null && effect.getParent() == root) {
                effect.animate().alpha(0f).setDuration(350).withEndAction(() -> root.removeView(effect)).start();
            }
        }, 3000);
    }

    private class BlackHoleView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final long start = System.currentTimeMillis();
        private final Runnable ticker = new Runnable() {
            @Override public void run() { if (getParent() != null) { invalidate(); postDelayed(this, 32); } }
        };
        BlackHoleView(android.content.Context context) { super(context); setLayerType(View.LAYER_TYPE_SOFTWARE, null); post(ticker); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float t = (System.currentTimeMillis() - start) / 1000f;
            paint.setShader(new RadialGradient(cx, cy, dp(145), new int[]{0x00000000, 0x442d1c65, 0x99201836, 0xdd090a12}, null, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(7));
            paint.setColor(0x887f5cff);
            canvas.save(); canvas.rotate(t * 45f, cx, cy);
            canvas.drawOval(cx-dp(82), cy-dp(25), cx+dp(82), cy+dp(25), paint);
            paint.setColor(0x66d7aaff); paint.setStrokeWidth(dp(3));
            canvas.drawOval(cx-dp(102), cy-dp(32), cx+dp(102), cy+dp(32), paint);
            canvas.restore();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.BLACK);
            canvas.drawCircle(cx, cy, dp(43), paint);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(2)); paint.setColor(0xffc7a6ff);
            canvas.drawCircle(cx, cy, dp(47) + (float)Math.sin(t*4)*dp(2), paint);
            paint.setStyle(Paint.Style.FILL);
            for (int i=0;i<42;i++) {
                double a = i * 2.399 + t * (i%2==0 ? 1.1 : -.7);
                float r = dp(62 + (i*19)%72);
                float x = cx + (float)Math.cos(a)*r;
                float y = cy + (float)Math.sin(a)*r*.35f;
                paint.setColor(i%3==0 ? 0xffffc5ff : 0xff9d7dff);
                canvas.drawCircle(x,y,dp(1+(i%3)),paint);
            }
            paint.setStyle(Paint.Style.FILL); paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            paint.setTextSize(dp(15)); paint.setColor(TEXT);
            canvas.drawText("D A R K N E S", cx, cy+dp(105), paint);
            paint.setTextSize(dp(9)); paint.setColor(0xffb7a9d8);
            canvas.drawText("A LITTLE PIECE OF YOUR OLD UNIVERSE", cx, cy+dp(123), paint);
        }
    }

    private void showEmojiPicker() {
        if (keyboard == null) return;
        keyboard.removeAllViews();
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = toolChip("‹  ABC", SURFACE_ALT);
        back.setOnClickListener(v -> renderKeys());
        header.addView(back, new LinearLayout.LayoutParams(dp(76), dp(38)));
        TextView title = new TextView(this);
        title.setText("EMOJI  COLLECTION"); title.setTextColor(TEXT); title.setTextSize(11);
        title.setGravity(Gravity.CENTER); title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(38), 1f));
        TextView heart = toolChip("♡", SURFACE_ALT);
        heart.setOnClickListener(v -> { activeEmojiCategory = "Избранное"; renderEmojiPicker(); });
        header.addView(heart, new LinearLayout.LayoutParams(dp(42), dp(38)));
        keyboard.addView(header, new LinearLayout.LayoutParams(-1, dp(40)));

        EditText search = new EditText(this);
        search.setSingleLine(true); search.setTextSize(13); search.setTextColor(TEXT);
        search.setHintTextColor(MUTED); search.setHint("Поиск по символу или вставь эмодзи");
        search.setPadding(dp(13), 0, dp(13), 0);
        search.setBackground(roundRect(SURFACE, dp(12), Color.rgb(58, 53, 78)));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(42));
        sp.topMargin = dp(7); sp.bottomMargin = dp(7);
        keyboard.addView(search, sp);

        HorizontalScrollView categories = new HorizontalScrollView(this);
        categories.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        chips.setGravity(Gravity.CENTER_VERTICAL);
        for (String name : emojiCatalog.keySet()) {
            TextView chip = toolChip(name, name.equals(activeEmojiCategory) ? ACCENT : SURFACE_ALT);
            chip.setPadding(dp(10), 0, dp(10), 0);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, dp(32));
            cp.setMargins(0, 0, dp(5), 0);
            chips.addView(chip, cp);
            chip.setOnClickListener(v -> { activeEmojiCategory = name; emojiQuery = ""; renderEmojiGrid(); });
        }
        TextView fav = toolChip("Избранное", "Избранное".equals(activeEmojiCategory) ? ACCENT : SURFACE_ALT);
        chips.addView(fav, new LinearLayout.LayoutParams(-2, dp(32)));
        fav.setOnClickListener(v -> { activeEmojiCategory = "Избранное"; emojiQuery = ""; renderEmojiGrid(); });
        categories.addView(chips);
        keyboard.addView(categories, new LinearLayout.LayoutParams(-1, dp(36)));

        ScrollView scroll = new ScrollView(this);
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(8);
        grid.setUseDefaultMargins(false);
        scroll.addView(grid);
        keyboard.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int st,int c,int a) {}
            public void onTextChanged(CharSequence s,int st,int before,int count) { emojiQuery=s.toString(); fillEmojiGrid(grid); }
            public void afterTextChanged(Editable e) {}
        });
        fillEmojiGrid(grid);
    }

    private void renderEmojiPicker() { showEmojiPicker(); }
    private void renderEmojiGrid() { showEmojiPicker(); }
    private void fillEmojiGrid(GridLayout grid) {
        grid.removeAllViews();
        List<String> items = new ArrayList<>();
        if ("Избранное".equals(activeEmojiCategory)) {
            Set<String> fav = getSharedPreferences("neon_emoji", MODE_PRIVATE).getStringSet("favorites", java.util.Collections.emptySet());
            items.addAll(fav);
        } else if ("Недавние".equals(activeEmojiCategory)) {
            String recent = getSharedPreferences("neon_emoji", MODE_PRIVATE).getString("recent", "");
            if (!recent.isEmpty()) for (String e : recent.split(" ")) if (!e.isEmpty()) items.add(e);
        } else {
            String data = emojiCatalog.get(activeEmojiCategory);
            if (data != null) for (String e : data.split(" ")) if (!e.isEmpty()) items.add(e);
        }
        if (!emojiQuery.isEmpty()) {
            String q = emojiQuery.trim();
            List<String> filtered = new ArrayList<>();
            for (String e : items) if (e.contains(q)) filtered.add(e);
            items = filtered;
        }
        for (String symbol : items) {
            TextView cell = new TextView(this);
            cell.setText(symbol); cell.setTextSize(25); cell.setGravity(Gravity.CENTER);
            cell.setBackground(keyBackground("emoji"));
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams();
            gp.width = getResources().getDisplayMetrics().widthPixels / 8 - dp(2);
            gp.height = dp(43); gp.setMargins(dp(1), dp(1), dp(1), dp(1));
            grid.addView(cell, gp);
            cell.setOnClickListener(v -> insertEmoji(symbol));
            cell.setOnLongClickListener(v -> { toggleFavorite(symbol); return true; });
        }
    }

    private void insertEmoji(String emoji) {
        commit(emoji);
        android.content.SharedPreferences prefs = getSharedPreferences("neon_emoji", MODE_PRIVATE);
        String old = prefs.getString("recent", "");
        List<String> recent = new ArrayList<>();
        recent.add(emoji);
        for (String e : old.split(" ")) if (!e.isEmpty() && !e.equals(emoji) && recent.size()<35) recent.add(e);
        prefs.edit().putString("recent", android.text.TextUtils.join(" ", recent)).apply();
        renderKeys();
    }
    private void toggleFavorite(String emoji) {
        android.content.SharedPreferences prefs = getSharedPreferences("neon_emoji", MODE_PRIVATE);
        Set<String> current = new java.util.HashSet<>(prefs.getStringSet("favorites", java.util.Collections.emptySet()));
        if (current.contains(emoji)) current.remove(emoji); else current.add(emoji);
        prefs.edit().putStringSet("favorites", current).apply();
        renderEmojiGrid();
    }

    private void sendEnter() {
        InputConnection ic = getCurrentInputConnection(); if (ic == null) return;
        EditorInfo info = getCurrentInputEditorInfo();
        if (info != null && info.imeOptions != EditorInfo.IME_ACTION_NONE && info.imeOptions != EditorInfo.IME_ACTION_UNSPECIFIED) {
            if (!ic.performEditorAction(info.imeOptions & EditorInfo.IME_MASK_ACTION)) ic.commitText("\n", 1);
        } else ic.commitText("\n", 1);
    }
    private void deleteOne() {
        InputConnection ic = getCurrentInputConnection(); if (ic == null) return;
        CharSequence before = ic.getTextBeforeCursor(2, 0);
        if (before != null && before.length()==2 && Character.isSurrogatePair(before.charAt(0), before.charAt(1))) ic.deleteSurroundingText(2,0);
        else ic.deleteSurroundingText(1,0);
    }
    private final Runnable deleteRunnable = new Runnable() {
        @Override public void run() { if (!repeatingDelete) return; deleteOne(); handler.postDelayed(this,55); }
    };
    private void startDeleteRepeat() { if (repeatingDelete) return; repeatingDelete=true; handler.postDelayed(deleteRunnable,330); }
    private void stopDeleteRepeat() { repeatingDelete=false; handler.removeCallbacks(deleteRunnable); }
    private int dp(float value) { return (int)(value*getResources().getDisplayMetrics().density+.5f); }
    @Override public void onDestroy() { stopDeleteRepeat(); handler.removeCallbacksAndMessages(null); super.onDestroy(); }
}
