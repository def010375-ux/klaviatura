package com.example.neonkb;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.*;
import android.os.Bundle;
import android.os.SystemClock;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.*;
import android.widget.Toast;
import java.util.*;

class KeyboardView extends View {
    // STRIP: полоса с кнопками и помощником внутри клавиатуры, TOP: прозрачная зона над ней для пузырей
    static final int STRIP = 52, TOP = 150;

    // фон, клавиша, служебная, текст, акцент
    private static final int[][] COLORS = {
        {0xFF1B1B1D, 0xFF4B4B4D, 0xFF343436, 0xFFFFFFFF, 0xFF0A84FF},
        {0xFF141A26, 0x2CFFFFFF, 0x14FFFFFF, 0xFFFFFFFF, 0xCC0A84FF},
        {0xFFF5E6E1, 0xFFFFFCFA, 0xFFE9D0C9, 0xFF5A3D3A, 0xFFE57C8A},
        {0xFF000000, 0xFF1C1C1E, 0xFF101011, 0xFFF5F5F5, 0xFFD71921},
        {0xFF2A1233, 0xFF4A2350, 0xFF361A3F, 0xFFFFF1E6, 0xFFFF7A59},
        {0xFF020A04, 0xFF0B1F10, 0xFF06140A, 0xFF7CFF9B, 0xFF00C853},
        {0xFF0A1F2E, 0xFF14445E, 0xFF0F3247, 0xFFE6F6FF, 0xFF1FB6D9},
        {0xFFFFEFF4, 0xFFFFFFFF, 0xFFFAD4E0, 0xFF6B3A4C, 0xFFF06292},
    };
    private static final String[] TABS = {"😀", "❤", "👍", "🐱", "🍕", "⚽", "🚗"};
    private static final String[] EMOJI = {
        "😀😃😄😁😆😅😂🤣😊😇🙂🙃😉😌😍🥰😘😗😙😚😋😛😝😜🤪🤨🧐🤓😎🤩🥳😏😒😞😔😟😕🙁😣😖😫😩🥺😢😭😤😠😡🤬🤯😳🥵🥶😱😨😰😥😓🤗🤔🤭🤫🤥😶😐😑😬🙄😯😦😧😮😲🥱😴🤤😪😵🤐🥴🤢🤮🤧😷🤒🤕🤑🤠😈👿👹👺🤡💩👻💀👽🤖🎃😺😸😹😻😼😽🙀😿😾",
        "❤🧡💛💚💙💜🖤🤍🤎💔💕💞💓💗💖💘💝💟💋💯💢💥💫💦💨💬💭💤✨⭐🌟🔥⚡☀🌈❄☔✅❌❓❗⭕🚫🔞♻✔➕➖🔔🎵🎶💡🔒🔑",
        "👍👎👌✌🤞🤟🤘🤙👈👉👆👇☝👏🙌👐🤲🤝🙏✍💪🖐✋🤚👋🤏👀👅👄🧠👂👃👶🧒👦👧👨👩🧓👴👵🙋🙆🙅💁🤦🤷",
        "🐶🐱🐭🐹🐰🦊🐻🐼🐨🐯🦁🐮🐷🐸🐵🙈🙉🙊🐔🐧🐦🐤🦆🦅🦉🦇🐺🐗🐴🦄🐝🐛🦋🐌🐞🐜🐢🐍🐙🦑🦀🐠🐟🐬🐳🦈🐊🐘🦒🦓🐪🐕🐩🐈🐇🌵🎄🌲🌳🌴🌱🍀🍁🍂🌺🌸🌼🌻🌹🌷💐",
        "🍏🍎🍐🍊🍋🍌🍉🍇🍓🍒🍑🍍🥥🥝🍅🥑🥦🥕🌽🥔🍞🥐🧀🥚🍳🥞🥓🥩🍗🍖🌭🍔🍟🍕🥪🌮🌯🥗🍝🍜🍲🍛🍣🍱🍤🍙🍚🍩🍪🍰🎂🍮🍭🍬🍫🍿☕🍵🍺🍻🥂🍷🍸🍹🥤",
        "⚽🏀🏈⚾🎾🏐🏉🎱🏓🏸🥅🏒⛳🏹🎣🥊🥋🛹🎿🏂🏆🥇🥈🥉🏅🎪🎭🎨🎬🎤🎧🎼🎹🥁🎷🎺🎸🎻🎲🎯🎳🎮🎰🧩",
        "🚗🚕🚙🚌🚎🚓🚑🚒🚚🚜🛵🏍🚲🛴🚂🚆🚇✈🚀🛸🚁⛵🚤⚓🏠🏢🏰🗽🗼🎡🎢🏖🏝🌋🗻⌚📱💻⌨📷📹🎥📺📻⏰🔋🔌💰💳💎🔧🔨⚙💣🔪🛡🔮🧸🎁🎈🎉🎊",
    };
    private static final String[] TABLE = {"её", "ьъ", "aàáâäãå", "eèéêë", "iìíîï", "oòóôöõ", "uùúûü", "cç", "nñ", "sß", "yý", ".?!…", ",!:;"};
    private static final String[] CHIPS = {"theme", "press", "vib", "snd", "nums", "parts", "assist", "bubs", "h-", "h+", "back"};
    private static final String[][] REPLIES = {{"Привет!", "Спасибо", "Скоро отвечу"}, {"Hi!", "Thanks", "Call you later"}};

    private static class Key {
        final String code;
        final RectF r = new RectF();
        String alt, hint;
        Runnable task;
        float v, speed;
        boolean down, used, cell;
        Key(String code) { this.code = code; }
        boolean text() { return code.length() == 1 || cell; }
    }

    // плавающий пузырь: 0 часы, 1 музыка, 2 буфер обмена, 3 быстрый ответ
    private static class B {
        final RectF r = new RectF();
        final int type;
        final String text;
        float f, hy, y, vy, rot, w, sc, sv, phase;
        boolean drag, dying;
        long died;
        B(int type, String text) { this.type = type; this.text = text; }
    }

    private final KeyboardService ime;
    private final SharedPreferences sp;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF tmp = new RectF(), assistR = new RectF();
    private final Random rnd = new Random();
    private final List<Key> keys = new ArrayList<>(), cells = new ArrayList<>();
    private final List<B> bubs = new ArrayList<>();
    private final LinkedList<String> clips = new LinkedList<>();
    private final List<float[]> fx = new ArrayList<>();
    private final Map<Integer, Key> held = new HashMap<>();
    private final Map<String, Bitmap> dotCache = new HashMap<>();
    private final B clock = new B(0, null), music = new B(1, null);
    private Shader rim, light1, light2;
    private int theme, press, height, lang, shift, panel, cat, emo;
    private boolean sym, trans, sparks, vib, snd, nums, folded, showBubs, assist, listening, moved, playing;
    private float appear, spaceX, scroll, scrollMax, vel, gridTop, gridBot, lastY, themeT = 1;
    private float mv, msp, dragDx, dragDy, downX, downY, popBase, popDir;
    private long frame, lastShift, emoUntil, popT;
    private int dragId, popSel;
    private B dragB;
    private Key popKey;
    private String popAlts = "", hh = "--", mm = "--", title = "", artist = "";
    private MediaController ctl;
    private SpeechRecognizer sr;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            long now = SystemClock.uptimeMillis();
            readClock();
            readMusic();
            if (!listening && now > emoUntil) {
                emo = 0;
                if (rnd.nextInt(6) == 0) { emo = rnd.nextBoolean() ? 4 : 1; emoUntil = now + 1600; }
            }
            syncBubbles();
            invalidate();
            postDelayed(this, 500);
        }
    };

    KeyboardView(KeyboardService ime) {
        super(ime);
        this.ime = ime;
        sp = ime.getSharedPreferences("kb", Context.MODE_PRIVATE);
        bubs.add(clock);
        bubs.add(music);
        load();
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    void load() {
        theme = Math.min(sp.getInt("theme", 0), COLORS.length - 1);
        press = sp.getInt("press", 0);
        height = sp.getInt("h", 48);
        lang = sp.getInt("lang", 0);
        trans = sp.getBoolean("trans", true);
        sparks = sp.getBoolean("parts", false);
        vib = sp.getBoolean("vib", true);
        snd = sp.getBoolean("snd", false);
        nums = sp.getBoolean("nums", false);
        assist = sp.getBoolean("assist", true);
        showBubs = sp.getBoolean("bubs", false);
        clock.f = sp.getFloat("cf", .1f);
        clock.hy = dp(sp.getFloat("cy", 26));
        music.f = sp.getFloat("mf", .5f);
        music.hy = dp(sp.getFloat("my", -30));
        clock.y = clock.hy;
        music.y = music.hy;
        panel = 0;
        folded = false;
        sym = false;
        shift = 0;
        requestLayout();
        build(true);
    }

    void release() {
        for (Key k : held.values()) {
            removeCallbacks(k.task);
            k.down = false;
        }
        held.clear();
        popKey = null;
        if (dragB != null) { dragB.drag = false; dragB = null; }
        if (listening && sr != null) sr.cancel();
        listening = false;
    }

    void setAutoShift(boolean on) {
        if (shift == 2) return;
        shift = on ? 1 : 0;
        invalidate();
    }

    int bodyTop() { return (int) dp(TOP); }

    // зона, где клавиатура принимает нажатия: сама клавиатура и пузыри над ней
    void touchRegion(Region out) {
        out.set(0, bodyTop(), getWidth(), getHeight());
        for (B b : bubs) {
            if (b.dying || (b == music && mv <= .02f)) continue;
            out.union(new Rect((int) b.r.left - 12, (int) b.r.top + bodyTop() - 12,
                    (int) b.r.right + 12, (int) b.r.bottom + bodyTop() + 12));
        }
    }

    void onClip(String s) {
        s = s.trim();
        if (s.isEmpty()) return;
        clips.remove(s);
        clips.addFirst(s);
        while (clips.size() > 2) clips.removeLast();
        syncBubbles();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        tick.run();
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        if (sr != null) { sr.destroy(); sr = null; }
        super.onDetachedFromWindow();
    }

    @Override protected void onMeasure(int w, int h) {
        float body = dp(STRIP + 8) + (folded ? 0 : (nums ? 5 : 4) * dp(height + 10));
        setMeasuredDimension(MeasureSpec.getSize(w), (int) (dp(TOP) + body));
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) { build(false); }

    private void build(boolean animate) {
        float w = getWidth();
        if (w == 0) return;
        keys.clear();
        cells.clear();
        float side = dp(3), full = w - side * 2, pitch = dp(height + 10), y0 = dp(STRIP + 2);
        String[] strip = {"gear", "bub", "fold"};
        for (int i = 0; i < 3; i++) {
            Key k = new Key(strip[i]);
            float x = w - dp(6) - dp(38) * (3 - i);
            k.r.set(x, dp(9), x + dp(34), dp(43));
            keys.add(k);
        }
        if (!folded) {
            if (panel == 2) buildSettings(side, full, y0);
            else if (panel == 1) buildEmoji(side, full, pitch, y0);
            else buildLetters(w, side, full, pitch, y0);
        }
        rim = new LinearGradient(0, y0, 0, y0 + pitch,
                new int[]{0xB0FFFFFF, 0x10FFFFFF, 0x50FFFFFF}, null, Shader.TileMode.REPEAT);
        light1 = new RadialGradient(w * .15f, dp(60), w * .6f, 0x905E5CE6, 0, Shader.TileMode.CLAMP);
        light2 = new RadialGradient(w * .9f, dp(220), w * .6f, 0x8030B0C7, 0, Shader.TileMode.CLAMP);
        appear = animate && trans ? 0 : 1;
        syncBubbles();
        invalidate();
    }

    private void buildLetters(float w, float side, float full, float pitch, float y0) {
        String[] rows = sym ? new String[]{"1234567890", "@#№_&-+()/", "\"':;!?%"}
                : lang == 0 ? new String[]{"йцукенгшщзх", "фывапролджэ", "ячсмитьбю"}
                : new String[]{"qwertyuiop", "asdfghjkl", "zxcvbnm"};
        float unit = full / rows[0].length(), y = y0;
        if (nums) {
            String top = sym ? "[]{}<>^~|\\" : "1234567890";
            for (int i = 0; i < 10; i++) add(top.substring(i, i + 1), side + i * full / 10, y, full / 10);
            y += pitch;
        }
        for (int i = 0; i < 3; i++) {
            float x = (w - rows[i].length() * unit) / 2;
            for (int j = 0; j < rows[i].length(); j++) {
                Key k = add(rows[i].substring(j, j + 1), x + j * unit, y, unit);
                String dg = i == 0 && !sym && !nums && j < 10 ? "1234567890".substring(j, j + 1) : "";
                k.alt = alts(k.code, dg);
                k.hint = dg.isEmpty() ? null : dg;
            }
            if (i == 2) {
                add(sym ? "=" : "shift", side, y, x - side);
                add("del", w - x, y, x - side);
            }
            y += pitch;
        }
        String[] bottom = {"sym", "emoji", "lang", ",", " ", ".", "enter"};
        float[] widths = {.13f, .10f, .10f, .09f, .35f, .09f, .14f};
        float x = side;
        for (int i = 0; i < bottom.length; i++) {
            add(bottom[i], x, y, full * widths[i]);
            x += full * widths[i];
        }
    }

    private void buildSettings(float side, float full, float y0) {
        float cw = (full - dp(8)) / 2, ch = dp(32), y = y0;
        for (int i = 0; i < CHIPS.length; i++) {
            Key k = new Key("set:" + CHIPS[i]);
            float x = side + (i % 2) * (cw + dp(8));
            k.r.set(x, y, x + cw, y + ch);
            keys.add(k);
            if (i % 2 == 1) y += ch + dp(5);
        }
    }

    private void buildEmoji(float side, float full, float pitch, float y0) {
        float tab = full / TABS.length, cw = full / 8;
        for (int i = 0; i < TABS.length; i++) add("tab" + i, side + i * tab, y0, tab);
        gridTop = y0 + pitch;
        gridBot = y0 + ((nums ? 5 : 4) - 1) * pitch;
        List<String> list = emojiList(EMOJI[cat]);
        for (int n = 0; n < list.size(); n++) {
            Key k = new Key(list.get(n));
            k.cell = true;
            float x = side + n % 8 * cw, y = gridTop + n / 8 * cw;
            k.r.set(x + dp(1), y + dp(1), x + cw - dp(1), y + cw - dp(1));
            cells.add(k);
        }
        scrollMax = Math.max(0, (list.size() + 7) / 8 * cw - (gridBot - gridTop));
        scroll = Math.min(scroll, scrollMax);
        add("abc", side, gridBot, full * .25f);
        add(" ", side + full * .25f, gridBot, full * .5f);
        add("del", side + full * .75f, gridBot, full * .25f);
    }

    private static List<String> emojiList(String s) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            out.add(new String(Character.toChars(cp)) + (cp < 0x10000 ? "\uFE0F" : ""));
        }
        return out;
    }

    private Key add(String code, float x, float y, float width) {
        Key k = new Key(code);
        k.r.set(x + dp(2.5f), y, x + width - dp(2.5f), y + dp(height));
        k.alt = alts(code, "");
        keys.add(k);
        return k;
    }

    private static String alts(String c, String digit) {
        String s = digit;
        for (String t : TABLE) if (t.startsWith(c)) { s = t.substring(1) + digit; break; }
        return s.isEmpty() ? null : s;
    }

    private String cased(String s) { return shift > 0 && !sym ? s.toUpperCase() : s; }

    private int tile(int[] col) { return theme == 1 ? 0xFF1B2438 : col[2] | 0xFF000000; }

    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float dt = Math.min(.032f, (now - frame) / 1000f);
        frame = now;
        boolean busy = false;
        int[] col = COLORS[theme];
        float W = getWidth(), bh = getHeight() - dp(TOP);
        c.translate(0, dp(TOP));
        // фон со скруглёнными верхними краями
        p.setStyle(Paint.Style.FILL);
        p.setColor(col[0]);
        c.drawRoundRect(0, 0, W, bh + dp(40), dp(26), dp(26), p);
        if (theme == 1) {
            p.setColor(Color.BLACK);
            p.setShader(light1);
            c.drawRoundRect(0, 0, W, bh + dp(40), dp(26), dp(26), p);
            p.setShader(light2);
            c.drawRoundRect(0, 0, W, bh + dp(40), dp(26), dp(26), p);
            p.setShader(null);
        }
        appear = Math.min(1, appear + dt / .18f);
        float e = 1 - (float) Math.pow(1 - appear, 3);
        if (appear < 1) {
            busy = true;
            c.saveLayerAlpha(0, 0, W, bh, (int) (255 * e));
            c.scale(.96f + .04f * e, .96f + .04f * e, W / 2, bh / 2);
        } else c.save();
        for (Key k : keys) busy |= drawSpring(c, k, col, dt);
        if (panel == 1 && !folded) {
            if (held.isEmpty() && vel != 0) {
                scroll = Math.max(0, Math.min(scrollMax, scroll + vel * dt));
                vel *= .94f;
                if (Math.abs(vel) < 12) vel = 0; else busy = true;
            }
            c.save();
            c.clipRect(0, gridTop, W, gridBot);
            c.translate(0, -scroll);
            for (Key k : cells)
                if (k.r.bottom - scroll > gridTop && k.r.top - scroll < gridBot) busy |= drawSpring(c, k, col, dt);
            c.restore();
        }
        c.restore();
        if (assist) busy |= assistant(c, col, now);
        for (Iterator<float[]> it = fx.iterator(); it.hasNext(); ) {
            float[] f = it.next();
            f[2] += dt * 2.2f;
            if (f[2] >= 1) { it.remove(); continue; }
            busy = true;
            p.setColor(col[4]);
            p.setAlpha((int) (200 * (1 - f[2])));
            if (theme == 2) {
                float y = f[1] - dp(45) * f[2];
                c.drawCircle(f[0], y, dp(5), p);
                for (int i = -1; i <= 1; i++) c.drawCircle(f[0] + i * dp(6), y - dp(i == 0 ? 9 : 6), dp(2.4f), p);
            } else {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(1.5f));
                c.drawCircle(f[0], f[1], dp(10) + dp(30) * f[2], p);
                p.setStyle(Paint.Style.FILL);
            }
        }
        if (press != 2)
            for (Key k : held.values())
                if (k.text() && !k.cell && !k.code.equals(" ") && k != popKey) preview(c, k, col);
        busy |= drawPop(c, col, now);
        busy |= bubbles(c, dt, col, now);
        if (themeT < 1) {
            themeT = Math.min(1, themeT + dt / .55f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(3));
            p.setColor(col[4] | 0xFF000000);
            p.setAlpha((int) (200 * (1 - themeT)));
            c.drawCircle(W / 2, bh * .6f, (float) Math.hypot(W, bh) * themeT, p);
            p.setStyle(Paint.Style.FILL);
            busy = true;
        }
        if (busy) postInvalidateOnAnimation();
    }

    private boolean drawSpring(Canvas c, Key k, int[] col, float dt) {
        float target = k.down ? 1 : 0;
        k.speed += ((target - k.v) * 600 - k.speed * 28) * dt;
        k.v += k.speed * dt;
        boolean busy = Math.abs(target - k.v) > .005f || Math.abs(k.speed) > .05f;
        if (!busy) { k.v = target; k.speed = 0; }
        float s = press == 2 ? 1 : 1 + (press == 0 ? -.08f : .1f) * k.v;
        c.save();
        c.scale(s, s, k.r.centerX(), k.r.centerY());
        drawKey(c, k, col);
        c.restore();
        return busy;
    }

    private void drawKey(Canvas c, Key k, int[] col) {
        RectF r = k.r;
        if (k.cell) {
            p.setColor(Color.WHITE);
            text(c, k.code, r.centerX(), r.centerY(), 26);
            return;
        }
        boolean chip = k.code.startsWith("set:"), tab = k.code.startsWith("tab");
        boolean accent = k.code.equals("enter") || (k.code.equals("shift") && shift > 0)
                || (chip && chipOn(k.code.substring(4))) || (tab && k.code.charAt(3) - '0' == cat);
        boolean func = !k.text();
        float rad = dp(theme == 0 ? 8 : theme == 2 ? 15 : 12);
        path.reset();
        path.addRoundRect(r, rad, rad, Path.Direction.CW);
        if (theme == 2 && !func && !k.code.equals(" ")) {
            float ear = r.width() * .42f, tip = r.top - dp(7) - dp(3) * k.v;
            path.moveTo(r.left + dp(1), r.top + dp(13));
            path.quadTo(r.left + dp(1), tip, r.left + dp(5), tip);
            path.lineTo(r.left + ear, r.top + dp(2));
            path.close();
            path.moveTo(r.right - ear, r.top + dp(2));
            path.lineTo(r.right - dp(5), tip);
            path.quadTo(r.right - dp(1), tip, r.right - dp(1), r.top + dp(13));
            path.close();
        }
        if (theme != 1) {
            p.setColor(0x38000000);
            c.save();
            c.translate(0, dp(1.5f));
            c.drawPath(path, p);
            c.restore();
        }
        p.setColor(accent ? col[4] : func ? col[2] : col[1]);
        c.drawPath(path, p);
        if (k.v > 0) {
            p.setColor(theme == 2 || theme == 7 ? 0xFF7A3040 : Color.WHITE);
            p.setAlpha((int) (Math.min(1, k.v) * 40));
            c.drawPath(path, p);
        }
        if (theme == 1) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1));
            p.setColor(Color.BLACK);
            p.setShader(rim);
            c.drawRoundRect(r, rad, rad, p);
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
        }
        p.setColor(accent ? Color.WHITE : col[3]);
        float x = r.centerX(), y = r.centerY();
        if (chip) text(c, chipLabel(k.code.substring(4)), x, y, 13);
        else if (tab) text(c, TABS[k.code.charAt(3) - '0'] + (k.code.charAt(3) == '1' ? "\uFE0F" : ""), x, y, 22);
        else if (k.code.equals(" ")) {
            p.setAlpha(140);
            if (theme == 3) dots(c, lang == 0 ? "РУ" : "EN", x, y, dp(1.6f));
            else text(c, lang == 0 ? "Русский" : "English", x, y, 13);
        } else if (k.text()) {
            text(c, cased(k.code), x, y, 22);
            if (k.hint != null) {
                p.setAlpha(110);
                text(c, k.hint, r.right - dp(7), r.top + dp(9), 10);
            }
        } else if (k.code.equals("sym")) text(c, sym ? "АБВ" : "?123", x, y, 14);
        else if (k.code.equals("abc")) text(c, "АБВ", x, y, 14);
        else icon(c, k.code, x, y);
    }

    private void text(Canvas c, String s, float x, float y, float size) {
        p.setTextSize(dp(size));
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText(s, x, y - (p.ascent() + p.descent()) / 2, p);
    }

    private void icon(Canvas c, String code, float x, float y) {
        c.save();
        c.translate(x, y);
        c.scale(dp(1), dp(1));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.7f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        path.reset();
        switch (code) {
            case "shift":
                if (shift > 0) p.setStyle(Paint.Style.FILL_AND_STROKE);
                path.moveTo(0, -8); path.lineTo(8, 0); path.lineTo(4, 0); path.lineTo(4, 6);
                path.lineTo(-4, 6); path.lineTo(-4, 0); path.lineTo(-8, 0); path.close();
                if (shift == 2) { path.moveTo(-4, 10); path.lineTo(4, 10); }
                break;
            case "del":
                path.moveTo(-10, 0); path.lineTo(-4, -7); path.lineTo(9, -7); path.lineTo(9, 7);
                path.lineTo(-4, 7); path.close();
                path.moveTo(-1, -3); path.lineTo(5, 3); path.moveTo(5, -3); path.lineTo(-1, 3);
                break;
            case "enter":
                path.moveTo(7, -6); path.lineTo(7, 2); path.lineTo(-7, 2);
                path.moveTo(-3, -2); path.lineTo(-7, 2); path.lineTo(-3, 6);
                break;
            case "gear":
                path.addCircle(0, 0, 5, Path.Direction.CW);
                for (int a = 0; a < 8; a++) {
                    double r = Math.toRadians(a * 45);
                    path.moveTo((float) Math.cos(r) * 7, (float) Math.sin(r) * 7);
                    path.lineTo((float) Math.cos(r) * 10, (float) Math.sin(r) * 10);
                }
                break;
            case "bub":
                tmp.set(-9, -7, 9, 5);
                path.addRoundRect(tmp, 4, 4, Path.Direction.CW);
                path.moveTo(-3, 5); path.lineTo(-5, 9); path.lineTo(1, 5);
                break;
            case "fold":
                path.moveTo(-7, folded ? 3 : -3); path.lineTo(0, folded ? -4 : 4); path.lineTo(7, folded ? 3 : -3);
                break;
            case "emoji":
                path.addCircle(0, 0, 9, Path.Direction.CW);
                path.addCircle(-3.2f, -2.5f, .6f, Path.Direction.CW);
                path.addCircle(3.2f, -2.5f, .6f, Path.Direction.CW);
                tmp.set(-5, -3, 5, 6);
                path.addArc(tmp, 25, 130);
                break;
            default:
                path.addCircle(0, 0, 8, Path.Direction.CW);
                path.addOval(-3.5f, -8, 3.5f, 8, Path.Direction.CW);
                path.moveTo(-8, 0); path.lineTo(8, 0);
        }
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
        c.restore();
    }

    private void preview(Canvas c, Key k, int[] col) {
        float w = k.r.width() * 1.5f, h = dp(height) * 1.15f;
        float x = Math.max(w / 2, Math.min(getWidth() - w / 2, k.r.centerX()));
        float top = k.r.top - h - dp(6);
        float s = .7f + .3f * Math.min(1.08f, k.v);
        c.save();
        c.scale(s, s, x, top + h);
        p.setColor(0x55000000);
        c.drawRoundRect(x - w / 2, top + dp(3), x + w / 2, top + h + dp(3), dp(14), dp(14), p);
        p.setColor(theme == 1 ? 0xF0404A5E : col[1] | 0xFF000000);
        c.drawRoundRect(x - w / 2, top, x + w / 2, top + h, dp(14), dp(14), p);
        p.setColor(col[3]);
        String label = cased(k.code);
        if (theme == 3) dots(c, label, x, top + h / 2, dp(2.3f));
        else text(c, label, x, top + h / 2, 30);
        c.restore();
    }

    private void dots(Canvas c, String s, float cx, float cy, float step) {
        Bitmap b = dotCache.get(s);
        if (b == null) {
            Paint t = new Paint();
            t.setTextSize(14);
            t.setColor(Color.WHITE);
            b = Bitmap.createBitmap((int) t.measureText(s) + 2, 20, Bitmap.Config.ARGB_8888);
            new Canvas(b).drawText(s, 1, 14, t);
            dotCache.put(s, b);
        }
        for (int x = 0; x < b.getWidth(); x++)
            for (int y = 0; y < 20; y++)
                if (Color.alpha(b.getPixel(x, y)) > 90)
                    c.drawCircle(cx + (x - b.getWidth() / 2f) * step, cy + (y - 9) * step, step * .45f, p);
    }

    // тёмное дымчатое стекло с бликами по краям, как у виджетов на фото
    private void glass(Canvas c, RectF r, float rad, int[] col) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x66000000);
        c.drawRoundRect(r.left, r.top + dp(3), r.right, r.bottom + dp(4), rad, rad, p);
        p.setColor(tile(col));
        p.setAlpha(0xD0);
        c.drawRoundRect(r, rad, rad, p);
        p.setColor(Color.BLACK);
        p.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                new int[]{0x3CFFFFFF, 0x00FFFFFF, 0x1AFFFFFF}, null, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1.2f));
        p.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                new int[]{0xB0FFFFFF, 0x08FFFFFF, 0x08FFFFFF, 0x70FFFFFF}, new float[]{0, .35f, .65f, 1}, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, p);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
    }

    // голосовой помощник: у каждой темы своё лицо
    private boolean assistant(Canvas c, int[] col, long now) {
        float cx = dp(96), cy = dp(STRIP) / 2, s = dp(40);
        assistR.set(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2);
        boolean busy = false;
        if (theme == 2) {
            p.setColor(tile(col));
            path.reset();
            for (int sd = -1; sd <= 1; sd += 2) {
                path.moveTo(cx + sd * s * .46f, cy - s * .3f);
                path.lineTo(cx + sd * s * .4f, cy - s * .72f);
                path.lineTo(cx + sd * s * .1f, cy - s * .48f);
                path.close();
            }
            c.drawPath(path, p);
        }
        glass(c, assistR, dp(13), col);
        if (listening) {
            float t = (now % 1100) / 1100f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(2));
            p.setColor(col[4] | 0xFF000000);
            p.setAlpha((int) (220 * (1 - t)));
            tmp.set(assistR);
            tmp.inset(-dp(10) * t, -dp(10) * t);
            c.drawRoundRect(tmp, dp(13 + 10 * t), dp(13 + 10 * t), p);
            p.setStyle(Paint.Style.FILL);
            busy = true;
        }
        face(c, cx, cy, s * .78f, col, now);
        return busy;
    }

    private void face(Canvas c, float cx, float cy, float s, int[] col, long now) {
        boolean open = now % 2500 >= 260;
        if (theme == 3) {
            // Nothing: лицо из точек 9x9
            float step = s / 9;
            p.setColor(Color.WHITE);
            for (int gx = 0; gx < 9; gx++)
                for (int gy = 0; gy < 9; gy++)
                    if (dot(emo, gx, gy, open)) c.drawCircle(cx + (gx - 4) * step, cy + (gy - 4) * step, step * .36f, p);
            return;
        }
        p.setColor(col[3] | 0xFF000000);
        float ey = cy - s * .1f, ex = s * .21f, er = s * .075f, lid = open ? 1 : .15f;
        for (int sd = -1; sd <= 1; sd += 2) {
            float x = cx + sd * ex;
            if (emo == 1 || (emo == 4 && sd < 0)) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(2));
                p.setStrokeCap(Paint.Cap.ROUND);
                tmp.set(x - er * 1.4f, ey - er * 1.2f, x + er * 1.4f, ey + er * 1.6f);
                c.drawArc(tmp, 200, 140, false, p);
                p.setStyle(Paint.Style.FILL);
            } else if (emo == 5) {
                p.setColor(col[4] | 0xFF000000);
                text(c, "♥", x, ey, 11);
                p.setColor(col[3] | 0xFF000000);
            } else c.drawOval(x - er, ey - er * lid, x + er, ey + er * lid, p);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(2));
        p.setStrokeCap(Paint.Cap.ROUND);
        if (emo == 3) c.drawCircle(cx, cy + s * .22f, s * (.07f + .03f * (float) Math.sin(now / 120.0)), p);
        else if (emo == 2) {
            tmp.set(cx - s * .2f, cy + s * .18f, cx + s * .2f, cy + s * .5f);
            c.drawArc(tmp, 200, 140, false, p);
        } else if (emo == 0) c.drawLine(cx - s * .14f, cy + s * .25f, cx + s * .14f, cy + s * .25f, p);
        else {
            tmp.set(cx - s * .22f, cy - s * .02f, cx + s * .22f, cy + s * .3f);
            c.drawArc(tmp, 20, 140, false, p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    // эмоции: 0 спокойно, 1 радость, 2 грусть, 3 слушает, 4 подмигивает, 5 любовь
    private static boolean dot(int e, int x, int y, boolean open) {
        int[] ex = {2, 6};
        for (int i = 0; i < 2; i++) {
            int d = x - ex[i];
            boolean eye = open && !(e == 4 && i == 0);
            if (e == 1) { if (y == 3 && d == 0 || y == 4 && Math.abs(d) == 1) return true; }
            else if (e == 5) { if (y == 3 && Math.abs(d) == 1 || y == 4 && Math.abs(d) <= 1 || y == 5 && d == 0) return true; }
            else if (d == 0 && (y == 4 || (eye && y == 3))) return true;
        }
        int q = (x - 4) * (x - 4) / 4;
        switch (e) {
            case 1: case 4: case 5: return x >= 2 && x <= 6 && y == 7 - q;
            case 2: return x >= 2 && x <= 6 && y == 6 + q;
            case 3: return (x == 4 && (y == 5 || y == 7)) || (y == 6 && (x == 3 || x == 5));
            default: return y == 6 && x >= 3 && x <= 5;
        }
    }

    private void listen() {
        long now = SystemClock.uptimeMillis();
        if (listening) {
            if (sr != null) sr.stopListening();
            return;
        }
        if (ime.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            emo = 2;
            emoUntil = now + 2500;
            Toast.makeText(ime, "Разреши микрофон в приложении Neon Keyboard", Toast.LENGTH_LONG).show();
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(ime)) {
            emo = 2;
            emoUntil = now + 2500;
            Toast.makeText(ime, "На телефоне нет службы распознавания речи", Toast.LENGTH_LONG).show();
            return;
        }
        if (sr == null) {
            sr = SpeechRecognizer.createSpeechRecognizer(ime);
            sr.setRecognitionListener(new RecognitionListener() {
                @Override public void onResults(Bundle b) {
                    ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    listening = false;
                    emo = r != null && !r.isEmpty() ? 1 : 2;
                    emoUntil = SystemClock.uptimeMillis() + 2000;
                    if (emo == 1) ime.type(r.get(0) + " ");
                    invalidate();
                }
                @Override public void onError(int error) {
                    listening = false;
                    emo = 2;
                    emoUntil = SystemClock.uptimeMillis() + 2000;
                    invalidate();
                }
                @Override public void onReadyForSpeech(Bundle b) {}
                @Override public void onBeginningOfSpeech() {}
                @Override public void onRmsChanged(float v) {}
                @Override public void onBufferReceived(byte[] b) {}
                @Override public void onEndOfSpeech() {}
                @Override public void onPartialResults(Bundle b) {}
                @Override public void onEvent(int t, Bundle b) {}
            });
        }
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang == 0 ? "ru-RU" : "en-US");
        listening = true;
        emo = 3;
        sr.startListening(i);
        invalidate();
    }

    private boolean drawPop(Canvas c, int[] col, long now) {
        if (popKey == null) return false;
        boolean busy = false;
        float d = dp(40), step = dp(46), cy = popKey.r.top - dp(32);
        for (int i = 0; i < popAlts.length(); i++) {
            float t = Math.max(0, Math.min(1, (now - popT - i * 45) / 300f)), u = t - 1;
            float e = 1 + 2.70158f * u * u * u + 1.70158f * u * u;
            if (t < 1) busy = true;
            float tx = Math.max(d / 2 + dp(2), Math.min(getWidth() - d / 2 - dp(2), popBase + popDir * i * step));
            float x = popBase + (tx - popBase) * e, y = popKey.r.centerY() + (cy - popKey.r.centerY()) * e;
            float s = Math.max(0, e) * (i == popSel ? 1.15f : 1), rad = d / 2 * s;
            tmp.set(x - rad, y - rad, x + rad, y + rad);
            glass(c, tmp, rad, col);
            if (i == popSel) {
                p.setColor(col[4] | 0xFF000000);
                p.setAlpha(170);
                c.drawCircle(x, y, rad, p);
            }
            p.setColor(Color.WHITE);
            text(c, cased(popAlts.substring(i, i + 1)), x, y, 20);
        }
        return busy;
    }

    private boolean bubbles(Canvas c, float dt, int[] col, long now) {
        float want = ctl != null ? 1 : 0;
        msp += ((want - mv) * 400 - msp * 24) * dt;
        mv += msp * dt;
        boolean busy = Math.abs(mv - want) > .01f;
        for (Iterator<B> it = bubs.iterator(); it.hasNext(); ) {
            B b = it.next();
            if (b.dying && now - b.died > 320) { it.remove(); continue; }
            if (b == music && mv <= .02f) continue;
            busy |= bubble(c, b, dt, col, now);
        }
        return busy;
    }

    private boolean bubble(Canvas c, B b, float dt, int[] col, long now) {
        float w = b.type == 0 ? dp(46) : b.type == 1 ? Math.min(getWidth() * .62f, dp(250)) : b.w;
        float h = b.type == 0 ? dp(40) : dp(b.type == 1 ? 38 : 34);
        if (!b.drag) {
            b.vy += ((b.hy - b.y) * 500 - b.vy * 26) * dt;
            b.y += b.vy * dt;
        }
        b.rot *= .85f;
        boolean hang = !b.drag && (b.type >= 2 || b.hy < 0);
        float t = now / 1000f;
        float bob = hang ? (float) Math.sin(t * 1.7 + b.phase) * dp(3.5f) : 0;
        float sway = hang ? (float) Math.sin(t * 1.1 + b.phase) * 2.2f : 0;
        b.sv += ((1 - b.sc) * 380 - b.sv * 20) * dt;
        b.sc += b.sv * dt;
        float cx = Math.max(w / 2 + dp(6), Math.min(getWidth() - w / 2 - dp(6), b.f * getWidth()));
        float cy = b.y + bob, k = (b.dying ? 0 : b.sc) * (b.type == 1 ? Math.min(1.1f, mv) : 1);
        b.r.set(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2);
        float pop = b.dying ? Math.min(1, (now - b.died) / 320f) : 0;
        if (b.dying) {
            // старый пузырь лопается: раздувается, тает и разлетается каплями
            k = 1 + .35f * pop;
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 6; i++) {
                double a = Math.toRadians(i * 60 + 20);
                float rr = dp(16) + dp(34) * pop;
                p.setColor(col[3] | 0xFF000000);
                p.setAlpha((int) (220 * (1 - pop)));
                c.drawCircle(cx + (float) Math.cos(a) * (w / 2 + rr * .5f), cy + (float) Math.sin(a) * (h / 2 + rr * .5f), dp(4.5f) * (1 - pop), p);
            }
            c.saveLayerAlpha(b.r.left - dp(30), b.r.top - dp(30), b.r.right + dp(30), b.r.bottom + dp(30), (int) (255 * (1 - pop)));
        } else c.save();
        c.rotate(b.rot + sway, cx, cy);
        c.scale(Math.max(0, k) * (b.drag ? 1.08f : 1), Math.max(0, k) * (b.drag ? 1.08f : 1), cx, cy);
        glass(c, b.r, h / 2, col);
        p.setColor(col[3] | 0xFF000000);
        if (b.type == 0) {
            text(c, hh, cx, cy - dp(8), 14);
            p.setAlpha(170);
            text(c, mm, cx, cy + dp(8), 14);
        } else if (b.type == 1) {
            float bx = b.r.right - dp(22), tw = w - dp(66);
            p.setTextAlign(Paint.Align.LEFT);
            p.setTextSize(dp(13));
            c.drawText(cut(title, tw), b.r.left + dp(16), cy - dp(2), p);
            p.setTextSize(dp(11));
            p.setAlpha(150);
            c.drawText(cut(artist, tw), b.r.left + dp(16), cy + dp(11), p);
            p.setColor(col[4] | 0xFF000000);
            p.setAlpha(190);
            c.drawCircle(bx, cy, dp(14), p);
            p.setColor(Color.WHITE);
            if (playing) {
                c.drawRect(bx - dp(5), cy - dp(6), bx - dp(1.5f), cy + dp(6), p);
                c.drawRect(bx + dp(1.5f), cy - dp(6), bx + dp(5), cy + dp(6), p);
            } else {
                path.reset();
                path.moveTo(bx - dp(4), cy - dp(6));
                path.lineTo(bx + dp(6), cy);
                path.lineTo(bx - dp(4), cy + dp(6));
                path.close();
                c.drawPath(path, p);
            }
        } else {
            if (b.type == 2) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(1.5f));
                p.setColor(col[4] | 0xFF000000);
                p.setAlpha(170);
                c.drawRoundRect(b.r, h / 2, h / 2, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(col[3] | 0xFF000000);
            }
            p.setTextSize(dp(13));
            text(c, cut(b.text, w - dp(24)), cx, cy, 13);
        }
        c.restore();
        return b.drag || b.dying || hang || Math.abs(b.y - b.hy) > .3f || Math.abs(b.vy) > 1 || Math.abs(b.rot) > .2f
                || Math.abs(1 - b.sc) > .01f;
    }

    private String cut(String s, float max) {
        if (s == null) return "";
        int n = p.breakText(s, true, max, null);
        return n < s.length() ? s.substring(0, Math.max(0, n - 1)) + "…" : s;
    }

    private void syncBubbles() {
        if (getWidth() == 0) return;
        sync(3, showBubs ? Arrays.asList(REPLIES[lang]) : new ArrayList<String>(), -dp(78));
        sync(2, clips, -dp(122));
    }

    // если набор изменился: старые пузыри лопаются, новые выплывают снизу
    private void sync(int type, List<String> want, float hy) {
        List<String> have = new ArrayList<>();
        for (B b : bubs) if (b.type == type && !b.dying) have.add(b.text);
        if (have.equals(want)) return;
        long now = SystemClock.uptimeMillis();
        for (B b : bubs) if (b.type == type && !b.dying) { b.dying = true; b.died = now; }
        List<B> fresh = new ArrayList<>();
        float gap = dp(8), total = -gap, W = getWidth();
        p.setTextSize(dp(13));
        for (String s : want) {
            B b = new B(type, s);
            b.w = Math.min(dp(190), p.measureText(s) + dp(30));
            b.hy = hy;
            b.y = hy + dp(40);
            b.phase = rnd.nextFloat() * 6.28f;
            fresh.add(b);
            total += b.w + gap;
        }
        float x = (W - total) / 2;
        for (B b : fresh) {
            b.f = (x + b.w / 2) / W;
            x += b.w + gap;
            bubs.add(b);
        }
    }

    private void readClock() {
        Calendar cal = Calendar.getInstance();
        hh = String.format(Locale.US, "%02d", cal.get(Calendar.HOUR_OF_DAY));
        mm = String.format(Locale.US, "%02d", cal.get(Calendar.MINUTE));
    }

    private void readMusic() {
        try {
            MediaSessionManager m = (MediaSessionManager) ime.getSystemService(Context.MEDIA_SESSION_SERVICE);
            MediaController best = null;
            for (MediaController mc : m.getActiveSessions(new ComponentName(ime, MediaListener.class))) {
                PlaybackState st = mc.getPlaybackState();
                if (mc.getMetadata() == null || st == null) continue;
                if (best == null || st.getState() == PlaybackState.STATE_PLAYING) best = mc;
            }
            ctl = best;
            if (best != null) {
                MediaMetadata md = best.getMetadata();
                title = md.getString(MediaMetadata.METADATA_KEY_TITLE);
                artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST);
                playing = best.getPlaybackState().getState() == PlaybackState.STATE_PLAYING;
            }
        } catch (RuntimeException e) {
            ctl = null;
        }
    }

    private Key find(float x, float y) {
        if (panel == 1 && !folded && y >= gridTop && y <= gridBot) {
            for (Key k : cells) {
                float t = k.r.top - scroll;
                if (x >= k.r.left && x <= k.r.right && y >= t && y <= t + k.r.height()) return k;
            }
            return null;
        }
        Key best = null;
        float min = Float.MAX_VALUE;
        for (Key k : keys) {
            float dx = Math.max(0, Math.max(k.r.left - x, x - k.r.right));
            float dy = Math.max(0, Math.max(k.r.top - y, y - k.r.bottom));
            if (dx * dx + dy * dy < min) { min = dx * dx + dy * dy; best = k; }
        }
        return best;
    }

    @Override public boolean onTouchEvent(MotionEvent ev) {
        ev.offsetLocation(0, -dp(TOP));
        int a = ev.getActionMasked(), i = ev.getActionIndex(), id = ev.getPointerId(i);
        float tx = ev.getX(i), ty = ev.getY(i);
        long now = SystemClock.uptimeMillis();
        if ((a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) && dragB == null) {
            for (int n = bubs.size() - 1; n >= 0; n--) {
                B b = bubs.get(n);
                if (b.dying || (b == music && mv <= .5f) || !b.r.contains(tx, ty)) continue;
                dragB = b;
                dragId = id;
                b.drag = true;
                moved = false;
                downX = tx;
                downY = ty;
                dragDx = b.r.centerX() - tx;
                dragDy = b.y - ty;
                invalidate();
                return true;
            }
            if (assist && assistR.contains(tx, ty)) {
                listen();
                return true;
            }
            if (ty < 0) return false;
        }
        if (dragB != null) {
            int j = ev.findPointerIndex(dragId);
            if (a == MotionEvent.ACTION_MOVE && j >= 0) {
                float nx = ev.getX(j) + dragDx;
                dragB.rot = Math.max(-14, Math.min(14, dragB.rot + (nx - dragB.f * getWidth()) * .4f));
                dragB.f = Math.max(0, Math.min(1, nx / getWidth()));
                dragB.y = Math.max(dp(22 - TOP), Math.min(dp(STRIP + 60), ev.getY(j) + dragDy));
                if (Math.abs(ev.getX(j) - downX) + Math.abs(ev.getY(j) - downY) > dp(8)) moved = true;
                invalidate();
                return true;
            }
            if ((a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_POINTER_UP) && id == dragId) {
                B b = dragB;
                dragB = null;
                b.drag = false;
                if (!moved) {
                    if (b == music && ctl != null && tx > music.r.right - dp(52)) {
                        if (playing) ctl.getTransportControls().pause();
                        else ctl.getTransportControls().play();
                        playing = !playing;
                    } else if (b.type >= 2) {
                        ime.type(b.text);
                        b.sv = 7;
                        if (b.type == 2) { clips.remove(b.text); b.dying = true; b.died = now; }
                    }
                } else {
                    // отпущенный пузырь остаётся там, где его бросили, даже над клавиатурой
                    b.hy = Math.min(b.y, dp(STRIP / 2f));
                    sp.edit().putFloat("cf", clock.f).putFloat("cy", clock.hy / dp(1))
                            .putFloat("mf", music.f).putFloat("my", music.hy / dp(1)).apply();
                }
                invalidate();
                return true;
            }
        }
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
            // быстрый набор: прошлая буква печатается сразу
            for (Key o : held.values())
                if (o.text() && !o.used) { removeCallbacks(o.task); o.used = true; act(o); }
            Key k = find(tx, ty);
            if (k != null) {
                held.put(id, k);
                if (k.code.equals(" ")) spaceX = tx;
                if (k.cell) { lastY = ty; downY = ty; vel = 0; }
                press(k);
            }
        } else if (a == MotionEvent.ACTION_MOVE) {
            for (int j = 0; j < ev.getPointerCount(); j++) {
                Key k = held.get(ev.getPointerId(j));
                if (k == null) continue;
                float y = ev.getY(j), x = ev.getX(j);
                if (k == popKey) {
                    popSel = Math.max(0, Math.min(popAlts.length() - 1,
                            Math.round((x - popBase) * popDir / dp(46))));
                } else if (k.cell) {
                    if (k.used || Math.abs(y - downY) > dp(8)) {
                        k.used = true;
                        k.down = false;
                        scroll = Math.max(0, Math.min(scrollMax, scroll - (y - lastY)));
                        vel = -(y - lastY) * 60;
                    }
                    lastY = y;
                } else if (k.code.equals(" ") && Math.abs(x - spaceX) > dp(12)) {
                    ime.move(x < spaceX ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT);
                    spaceX = x;
                    k.used = true;
                }
            }
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_POINTER_UP) {
            Key k = held.remove(id);
            if (k != null) {
                k.down = false;
                removeCallbacks(k.task);
                if (k == popKey) {
                    ime.type(cased(popAlts.substring(popSel, popSel + 1)));
                    popKey = null;
                } else if (!k.used) act(k);
            }
        } else if (a == MotionEvent.ACTION_CANCEL) release();
        invalidate();
        return true;
    }

    private void press(Key k) {
        k.down = true;
        k.used = false;
        k.task = null;
        k.v = Math.max(k.v, .6f);
        if (vib) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        if (snd) ((AudioManager) ime.getSystemService(Context.AUDIO_SERVICE))
                .playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD);
        if (sparks) fx.add(new float[]{k.r.centerX(), k.r.centerY(), 0});
        if (k.code.equals("del")) {
            k.used = true;
            ime.delete();
            k.task = new Runnable() {
                long delay = 90;
                @Override public void run() {
                    ime.delete();
                    delay = Math.max(30, delay - 5);
                    postDelayed(this, delay);
                }
            };
        } else if (k.code.equals("lang")) {
            k.task = () -> {
                k.used = true;
                setTheme((theme + 1) % COLORS.length);
            };
        } else if (k.alt != null) {
            k.task = () -> {
                k.used = true;
                popKey = k;
                popAlts = k.alt;
                popSel = 0;
                popT = SystemClock.uptimeMillis();
                popBase = k.r.centerX();
                popDir = popBase < getWidth() / 2f ? 1 : -1;
                if (vib) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                invalidate();
            };
        }
        if (k.task != null) postDelayed(k.task, 350);
    }

    private void act(Key k) {
        switch (k.code) {
            case "shift":
                long now = SystemClock.uptimeMillis();
                shift = shift == 1 && now - lastShift < 350 ? 2 : shift == 0 ? 1 : 0;
                lastShift = now;
                break;
            case "sym":
                sym = !sym;
                build(true);
                break;
            case "lang":
                lang = 1 - lang;
                sym = false;
                sp.edit().putInt("lang", lang).apply();
                build(true);
                break;
            case "emoji":
                panel = 1;
                cat = 0;
                scroll = 0;
                build(true);
                break;
            case "abc":
                panel = 0;
                build(true);
                break;
            case "gear":
                panel = panel == 2 ? 0 : 2;
                build(true);
                break;
            case "bub":
                showBubs = !showBubs;
                flag("bubs", showBubs);
                syncBubbles();
                break;
            case "fold":
                folded = !folded;
                requestLayout();
                build(true);
                break;
            case "enter":
                ime.enter();
                break;
            default:
                if (k.code.startsWith("set:")) setting(k.code.substring(4));
                else if (k.code.startsWith("tab")) {
                    cat = k.code.charAt(3) - '0';
                    scroll = 0;
                    vel = 0;
                    build(false);
                } else ime.type(cased(k.code));
        }
    }

    private void setTheme(int t) {
        theme = t;
        sp.edit().putInt("theme", t).apply();
        themeT = 0;
        build(true);
    }

    private void flag(String key, boolean v) { sp.edit().putBoolean(key, v).apply(); }

    private void setting(String id) {
        switch (id) {
            case "theme": setTheme((theme + 1) % COLORS.length); return;
            case "press": press = (press + 1) % 3; sp.edit().putInt("press", press).apply(); break;
            case "vib": vib = !vib; flag("vib", vib); break;
            case "snd": snd = !snd; flag("snd", snd); break;
            case "nums": nums = !nums; flag("nums", nums); requestLayout(); break;
            case "parts": sparks = !sparks; flag("parts", sparks); break;
            case "assist": assist = !assist; flag("assist", assist); break;
            case "bubs": showBubs = !showBubs; flag("bubs", showBubs); break;
            case "h-": case "h+":
                height = Math.max(40, Math.min(62, height + (id.equals("h+") ? 2 : -2)));
                sp.edit().putInt("h", height).apply();
                requestLayout();
                break;
            default: panel = 0; build(true); return;
        }
        build(false);
    }

    private String chipLabel(String id) {
        switch (id) {
            case "theme": return "Тема: " + KeyboardService.THEMES[theme];
            case "press": return "Нажатие: " + KeyboardService.PRESS[press];
            case "vib": return "Вибрация";
            case "snd": return "Звук";
            case "nums": return "Ряд цифр";
            case "parts": return "Эффекты";
            case "assist": return "Помощник";
            case "bubs": return "Быстрые ответы";
            case "h-": return "Ниже";
            case "h+": return "Выше";
            default: return "Готово";
        }
    }

    private boolean chipOn(String id) {
        switch (id) {
            case "vib": return vib;
            case "snd": return snd;
            case "nums": return nums;
            case "parts": return sparks;
            case "assist": return assist;
            case "bubs": return showBubs;
            default: return false;
        }
    }
}
