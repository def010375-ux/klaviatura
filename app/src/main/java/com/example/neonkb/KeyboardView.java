package com.example.neonkb;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.*;
import android.os.SystemClock;
import android.view.*;
import java.util.*;

class KeyboardView extends View {
    // фон, клавиша, служебная, текст, акцент
    private static final int[][] COLORS = {
        {0xFF1B1B1D, 0xFF4B4B4D, 0xFF343436, 0xFFFFFFFF, 0xFF0A84FF},
        {0xFF141A26, 0x2CFFFFFF, 0x14FFFFFF, 0xFFFFFFFF, 0xCC0A84FF},
        {0xFFF5E6E1, 0xFFFFFCFA, 0xFFE9D0C9, 0xFF5A3D3A, 0xFFE57C8A},
        {0xFF000000, 0xFF1C1C1E, 0xFF101011, 0xFFF5F5F5, 0xFFD71921},
    };

    private static class Key {
        final String code;
        final RectF r = new RectF();
        String alt, hint;
        Runnable task;
        float v, speed;
        boolean down, used, longed;
        Key(String code) { this.code = code; }
        boolean text() { return code.length() == 1; }
    }

    private final KeyboardService ime;
    private final SharedPreferences sp;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final List<Key> keys = new ArrayList<>();
    private final List<float[]> fx = new ArrayList<>();
    private final Map<Integer, Key> held = new HashMap<>();
    private final Map<String, Bitmap> dotCache = new HashMap<>();
    private Shader rim, light1, light2;
    private int theme, press, height, lang, shift;
    private boolean sym, trans, sparks, vib, snd, nums, emojiPanel;
    private long easterStart;
    private boolean easterEgg;
    private float appear, spaceX;
    private long frame, lastShift, collapseStart;
    private boolean collapsePending, collapseRequested;
    private boolean clipPanel, menuPopup, menuWheel, menuLongTriggered, toolbarTouch;
    private float menuDownX, menuDownY, menuTouchX, menuTouchY;
    private int wheelSelection = -1;
    private final Runnable menuHoldTask = () -> { menuLongTriggered = true; menuWheel = true; menuPopup = false; wheelSelection = -1; invalidate(); };
    private final ArrayList<String> clips = new ArrayList<>();
    private android.content.ClipboardManager clipboard;
    private final android.content.ClipboardManager.OnPrimaryClipChangedListener clipListener = this::captureClipboard;

    KeyboardView(KeyboardService ime) {
        super(ime);
        this.ime = ime;
        sp = ime.getSharedPreferences("kb", Context.MODE_PRIVATE);
        clipboard = (android.content.ClipboardManager) ime.getSystemService(Context.CLIPBOARD_SERVICE);
        load();
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    void load() {
        theme = sp.getInt("theme", 0);
        press = sp.getInt("press", 0);
        height = sp.getInt("h", 48);
        lang = sp.getInt("lang", 0);
        trans = sp.getBoolean("trans", true);
        sparks = sp.getBoolean("parts", false);
        vib = sp.getBoolean("vib", true);
        snd = sp.getBoolean("snd", false);
        nums = sp.getBoolean("nums", false);
        loadClips();
        clipPanel = false;
        collapsePending = false;
        collapseRequested = false;
        setAlpha(1f); setScaleX(1f); setScaleY(1f);
        clock.f = sp.getFloat("cf", .12f);
        music.f = sp.getFloat("mf", .66f);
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
    }

    void setAutoShift(boolean on) {
        if (shift == 2) return;
        shift = on ? 1 : 0;
        invalidate();
    }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), (int) ((nums ? 5 : 4) * dp(height + 10) + dp(STRIP + 8)));
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) { build(false); }

    private void build(boolean animate) {
        float w = getWidth();
        if (w == 0) return;
        keys.clear();
        String[] rows = sym ? new String[]{"1234567890", "@#№_&-+()/", "\"':;!?%"}
                : lang == 0 ? new String[]{"йцукенгшщзх", "фывапролджэ", "ячсмитьбю"}
                : new String[]{"qwertyuiop", "asdfghjkl", "zxcvbnm"};
        float side = dp(3), full = w - side * 2, unit = full / rows[0].length();
        float y = dp(STRIP + 2), pitch = dp(height + 10);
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
        String[] bottom = {"collapse", "sym", "lang", "emoji", " ", ".", "enter"};
        float[] widths = {.09f, .11f, .10f, .10f, .35f, .10f, .15f};
        float x = side;
        for (int i = 0; i < bottom.length; i++) {
            add(bottom[i], x, y, full * widths[i]);
            x += full * widths[i];
        }
        rim = new LinearGradient(0, dp(STRIP + 2), 0, dp(STRIP + 2) + pitch,
                new int[]{0xB0FFFFFF, 0x10FFFFFF, 0x50FFFFFF}, null, Shader.TileMode.REPEAT);
        light1 = new RadialGradient(w * .15f, dp(40), w * .6f, 0x905E5CE6, 0, Shader.TileMode.CLAMP);
        light2 = new RadialGradient(w * .9f, dp(220), w * .6f, 0x8030B0C7, 0, Shader.TileMode.CLAMP);
        appear = animate && trans ? 0 : 1;
        invalidate();
    }

    private Key add(String code, float x, float y, float width) {
        Key k = new Key(code);
        k.r.set(x + dp(2.5f), y, x + width - dp(2.5f), y + dp(height));
        keys.add(k);
        return k;
    }

    private String cased(String s) { return shift > 0 && !sym ? s.toUpperCase() : s; }

    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float dt = Math.min(.032f, (now - frame) / 1000f);
        frame = now;
        boolean busy = false;
        if (collapsePending) {
            float t = Math.min(1f, (now - collapseStart) / 360f);
            setAlpha(1f - t);
            setScaleX(1f - .04f * t);
            setScaleY(1f - .28f * t);
            busy = true;
            if (t >= 1f && !collapseRequested) {
                collapseRequested = true;
                ime.requestHideSelf(0);
            }
        }
        int[] col = COLORS[theme];
        c.save();
        Path rounded = new Path();
        rounded.addRoundRect(new RectF(0, 0, getWidth(), getHeight() + dp(16)), new float[]{dp(20),dp(20),dp(20),dp(20),0,0,0,0}, Path.Direction.CW);
        c.clipPath(rounded);
        c.drawColor(col[0]);
        if (theme == 1) {
            p.setColor(Color.BLACK);
            p.setShader(light1);
            c.drawPaint(p);
            p.setShader(light2);
            c.drawPaint(p);
            p.setShader(null);
        }
        if (!easterEgg) drawTopStrip(c);
        appear = Math.min(1, appear + dt / .18f);
        float e = 1 - (float) Math.pow(1 - appear, 3);
        if (appear < 1) {
            busy = true;
            c.saveLayerAlpha(0, 0, getWidth(), getHeight(), (int) (255 * e));
            c.scale(.96f + .04f * e, .96f + .04f * e, getWidth() / 2f, getHeight() / 2f);
        } else c.save();
        if (easterEgg) {
            float et = (now - easterStart) / 2800f;
            drawBlackHole(c, et);
            if (et < .70f) {
                float cx = getWidth() / 2f, cy = getHeight() * .49f;
                for (int ki = 0; ki < keys.size(); ki++) {
                    Key k = keys.get(ki);
                    float delay = ((ki * 37) % 19) / 19f * .34f;
                    float q = Math.max(0f, Math.min(1f, (et - delay) / (.70f - delay)));
                    float ease = q * q * (3f - 2f * q);
                    float x = k.r.centerX() + (cx - k.r.centerX()) * ease;
                    float y = k.r.centerY() + (cy - k.r.centerY()) * ease;
                    float scale = Math.max(.015f, 1f - ease * .985f);
                    c.save(); c.translate(x, y); c.rotate((ki % 2 == 0 ? 1 : -1) * ease * (90 + ki * 13));
                    c.scale(scale, scale); c.translate(-k.r.centerX(), -k.r.centerY());
                    drawKey(c, k, col); c.restore();
                }
            } else if (et < 1f) {
                float alpha = Math.min(1f, (et - .70f) / .10f);
                p.setColor(Color.WHITE); p.setAlpha((int)(255 * alpha));
                p.setTextSize(dp(22)); p.setTextAlign(Paint.Align.CENTER);
                c.drawText("Фу, не вкусно", getWidth()/2f, getHeight()*.52f, p);
            } else {
                easterEgg = false;
                build(false);
            }
            busy = true;
        } else if (emojiPanel) {
            drawEmojiPanel(c, col);
        } else if (clipPanel) {
            drawClipPanel(c, col);
        } else for (Key k : keys) {
            float target = k.down ? 1 : 0;
            k.speed += ((target - k.v) * 600 - k.speed * 28) * dt;
            k.v += k.speed * dt;
            if (Math.abs(target - k.v) > .005f || Math.abs(k.speed) > .05f) busy = true;
            else { k.v = target; k.speed = 0; }
            float s = press == 2 ? 1 : 1 + (press == 0 ? -.08f : .1f) * k.v;
            c.save();
            c.scale(s, s, k.r.centerX(), k.r.centerY());
            drawKey(c, k, col);
            c.restore();
        }
        // Draw menu after keys so it stays visually above the keyboard rows.
        if (menuPopup) drawQuickMenu(c);
        if (menuWheel) drawRadialMenu(c);
        c.restore();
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
                if (k.text() && !k.code.equals(" ") && k != popKey) preview(c, k, col);
        busy |= drawPop(c, col, now);
        // Floating clock and music bubbles live in the system overlay, not inside the keyboard.
        c.restore();
        if (busy) postInvalidateOnAnimation();
    }

    private void drawKey(Canvas c, Key k, int[] col) {
        RectF r = k.r;
        boolean accent = k.code.equals("enter") || (k.code.equals("shift") && shift > 0);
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
            p.setColor(theme == 2 ? 0xFF7A3040 : Color.WHITE);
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
        if (k.code.equals(" ")) {
            p.setAlpha(140);
            if (theme == 3) dots(c, lang == 0 ? "РУ" : "EN", x, y, dp(1.6f));
            else text(c, lang == 0 ? "Русский" : "English", x, y, 13);
        } else if (k.code.equals("emoji")) {
            text(c, "☺", x, y, 22);
        } else if (k.text()) {
            dots(c, cased(k.code), x, y, dp(2.0f));
            if (k.hint != null) {
                p.setAlpha(110);
                text(c, k.hint, r.right - dp(7), r.top + dp(9), 10);
            }
        } else if (k.code.equals("sym")) text(c, sym ? "АБВ" : "?123", x, y, 14);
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
            case "collapse":
                path.moveTo(0, -8); path.lineTo(0, 7);
                path.moveTo(-6, 1); path.lineTo(0, 7); path.lineTo(6, 1);
                break;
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
            default:
                path.addCircle(0, 0, 8, Path.Direction.CW);
                path.addOval(-3.5f, -8, 3.5f, 8, Path.Direction.CW);
                path.moveTo(-8, 0); path.lineTo(8, 0);
        }
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
        c.restore();
    }

    private static final String[][] EMOJI_SETS = {
        {"😀","😃","😄","😁","😆","😅","🤣","😂","🙂","🙃","😉","😊","😇","🥰","😍","🤩","😘","😗","☺️","😚","😙","🥲","😋","😛","😜","🤪","😝","🤑","🤗","🤭","🫢","🫣","🤫","🤔","🫡","🤐"},
        {"😐","😑","😶","🫥","😏","😒","🙄","😬","😮‍💨","🤥","😌","😔","😪","🤤","😴","😷","🤒","🤕","🤢","🤮","🥵","🥶","🥴","😵","🤯","🥳","🥸","😎","🤓","🧐","😭","😢","😥","😰","😱","😡"},
        {"👍","👎","👌","🤌","🤏","✌️","🤞","🫰","🤟","🤘","🤙","👈","👉","👆","👇","☝️","✋","🤚","🖐️","🖖","👋","🤝","🙏","👏","🙌","👐","💪","🦾","🫶","✍️","💅","🤳","💃","🕺","🫂","👀"},
        {"❤️","🧡","💛","💚","💙","💜","🖤","🩶","🤍","🤎","🩷","🩵","💔","❣️","💕","💞","💓","💗","💖","💘","💝","💟","♥️","💌","💋","💯","💢","💥","💫","💦","💨","🫧","✨","⭐","🌟","🔥"},
        {"🐱","🐈","🐈‍⬛","🐶","🐻","🐼","🐨","🦊","🐸","🐵","🐰","🐹","🐭","🐷","🐮","🐯","🦁","🐣","🐥","🐧","🦄","🐝","🦋","🐢","🐬","🐳","🦖","🐙","🦉","🦇","🌸","🌷","🌹","🍀","🌈","🌙"},
        {"🍓","🍒","🍉","🍇","🍑","🍍","🥑","🍕","🍔","🍟","🌮","🍣","🍩","🍪","🍫","🍿","🧋","☕","🥤","🎂","🎉","🎊","🎁","🎮","🎧","🎵","🎶","📱","💎","🚀","🌍","⚡","☀️","🌧️","❄️","🎀"}
    };
    private static final String[] EMOJI_TABS = {"Лица","Эмоции","Жесты","Сердца","Животные","Разное"};
    private int emojiCategory;

    private void drawEmojiPanel(Canvas c, int[] col) {
        float tabY=dp(STRIP+2), tabH=dp(30), gap=dp(3), tabW=(getWidth()-dp(12))/6f;
        p.setColor(col[0]); c.drawRoundRect(dp(3),tabY,getWidth()-dp(3),getHeight()-dp(3),dp(15),dp(15),p);
        for(int i=0;i<EMOJI_TABS.length;i++){
            RectF tab=new RectF(dp(5)+i*tabW,tabY+dp(2),dp(5)+(i+1)*tabW-gap,tabY+tabH);
            p.setColor(i==emojiCategory?col[4]:col[2]); c.drawRoundRect(tab,dp(8),dp(8),p);
            p.setColor(i==emojiCategory?Color.WHITE:col[3]); text(c,EMOJI_TABS[i],tab.centerX(),tab.centerY(),8.5f);
        }
        String[] em=EMOJI_SETS[emojiCategory];
        float top=dp(STRIP+36), cw=getWidth()/6f, ch=dp(32);
        for(int i=0;i<em.length;i++){
            int row=i/6, column=i%6;
            RectF r=new RectF(column*cw+dp(2),top+row*ch,(column+1)*cw-dp(2),top+(row+1)*ch-dp(2));
            if(r.bottom>getHeight()-dp(2)) break;
            p.setColor(col[2]); c.drawRoundRect(r,dp(8),dp(8),p);
            p.setColor(col[3]); text(c,em[i],r.centerX(),r.centerY(),21);
        }
    }

    void triggerEasterEgg() { easterEgg = true; easterStart = SystemClock.uptimeMillis(); invalidate(); }

    private void drawBlackHole(Canvas c, float t) {
        float cx = getWidth()/2f, cy = getHeight()*.49f;
        float radius = dp(12) + dp(92)*Math.min(1f, t/.70f);
        p.setShader(new RadialGradient(cx, cy, radius*1.45f,
                new int[]{0xFF000000,0xFF05040C,0xAA25104D,0x0025104D},
                new float[]{0f,.55f,.82f,1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, radius*1.45f, p); p.setShader(null);
        p.setColor(0xFF000000); c.drawCircle(cx, cy, radius*.72f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(3));
        for (int i=0;i<3;i++) {
            p.setColor(i==0?0xFF9A5CFF:i==1?0xFF4CC9F0:0xAAFFFFFF);
            p.setAlpha((int)(190*(1f-Math.min(1f,t))));
            c.save(); c.rotate((t*520f)+(i*120f),cx,cy);
            c.drawOval(cx-radius*(.88f+i*.12f),cy-radius*(.25f+i*.07f),
                    cx+radius*(.88f+i*.12f),cy+radius*(.25f+i*.07f),p);
            c.restore();
        }
        p.setStyle(Paint.Style.FILL);
    }

    private void drawTopStrip(Canvas c) {
        float cx=getWidth()/2f, y=dp(5), w=dp(29), h=dp(25);
        RectF b=new RectF(cx-w/2,y,cx+w/2,y+h);
        p.setColor(theme==2?0xCCF7DCE4:theme==3?0xCC282828:0x665A626D);
        c.drawRoundRect(b,dp(9),dp(9),p);
        p.setColor(theme==2?0xFF754454:theme==3?Color.WHITE:0xFFECEFF4);
        p.setStrokeWidth(dp(1.7f)); p.setStrokeCap(Paint.Cap.ROUND); p.setStyle(Paint.Style.STROKE);
        for(int j=0;j<3;j++){float yy=b.centerY()+dp((j-1)*5);c.drawLine(cx-dp(6),yy,cx+dp(6),yy,p);}
        p.setStyle(Paint.Style.FILL);
    }

    private void drawQuickMenu(Canvas c) {
        float cx=getWidth()/2f, top=dp(STRIP+2), w=dp(150), h=dp(38);
        RectF panel=new RectF(cx-w/2,top,cx+w/2,top+h);
        p.setColor(0xF0222228); c.drawRoundRect(panel,dp(13),dp(13),p);
        p.setColor(Color.WHITE); text(c,"🎙 Голос",cx-dp(38),panel.centerY(),12);
        text(c,"▤ Буфер",cx+dp(39),panel.centerY(),12);
    }

    private void drawRadialMenu(Canvas c) {
        float cx=getWidth()/2f, cy=dp(STRIP+83), r=dp(76);
        p.setColor(0xE91A1A20); c.drawCircle(cx,cy,r+dp(7),p);
        String[] labels={"ГОЛОС","","БУФЕР",""};
        String[] icons={"●","","▤",""};
        for(int n=0;n<4;n++){
            float start=-135+n*90;
            p.setColor(wheelSelection==n?(theme==2?0xFFFF9DB8:0xFF777777):0xFF34343A);
            c.drawArc(cx-r,cy-r,cx+r,cy+r,start,86,true,p);
            if(!labels[n].isEmpty()){
                double a=Math.toRadians(start+43);
                float tx=cx+(float)Math.cos(a)*r*.62f, ty=cy+(float)Math.sin(a)*r*.62f;
                p.setColor(Color.WHITE); text(c,icons[n]+" "+labels[n],tx,ty,10);
            }
        }
        p.setColor(0xFF202027); c.drawCircle(cx,cy,dp(22),p);
        p.setColor(Color.WHITE); text(c,"×",cx,cy,18);
    }

    private int radialIndex(float x,float y) {
        float dx=x-getWidth()/2f, dy=y-dp(STRIP+83);
        if(Math.hypot(dx,dy)<dp(25)) return -1;
        double a=Math.toDegrees(Math.atan2(dy,dx));
        return ((int)Math.floor((a+135)/90)+4)%4;
    }

    private void loadClips() {
        clips.clear();
        int count=Math.min(8,sp.getInt("clipCount",0));
        for(int i=0;i<count;i++) {
            String value=sp.getString("clip"+i,"");
            if(value!=null && !value.isEmpty()) clips.add(value);
        }
    }

    private void captureClipboard() {
        if(clipboard==null) return;
        try {
            if(!clipboard.hasPrimaryClip()) return;
            android.content.ClipData data=clipboard.getPrimaryClip();
            if(data==null || data.getItemCount()==0) return;
            CharSequence text=data.getItemAt(0).coerceToText(ime);
            if(text==null || text.toString().trim().isEmpty()) return;
            String value=text.toString().trim();
            if(value.length()>600) value=value.substring(0,600);
            if(!clips.isEmpty() && clips.get(0).equals(value)) return;
            clips.remove(value); clips.add(0,value);
            while(clips.size()>8) clips.remove(clips.size()-1);
            SharedPreferences.Editor edit=sp.edit().putInt("clipCount",clips.size());
            for(int i=0;i<8;i++) edit.remove("clip"+i);
            for(int i=0;i<clips.size();i++) edit.putString("clip"+i,clips.get(i));
            edit.apply();
            postInvalidate();
        } catch(RuntimeException ignored) {}
    }

    private void drawClipPanel(Canvas c, int[] col) {
        p.setColor(0xF0161B29); c.drawRoundRect(dp(5),dp(STRIP+3),getWidth()-dp(5),getHeight()-dp(4),dp(16),dp(16),p);
        p.setColor(0xFFEAF3FF); text(c,"БЫСТРЫЙ БУФЕР  ·  нажми, чтобы вставить",getWidth()/2f,dp(STRIP+22),12);
        if(clips.isEmpty()) {
            p.setColor(0xFFB9C5D8); text(c,"Скопированный текст появится здесь",getWidth()/2f,dp(STRIP+66),12);
            return;
        }
        float rowH=dp(35);
        for(int i=0;i<clips.size();i++) {
            float top=dp(STRIP+34)+i*rowH;
            if(top+rowH>getHeight()-dp(4)) break;
            p.setColor(0x334D6688);
            c.drawRoundRect(dp(10),top,getWidth()-dp(10),top+rowH-dp(3),dp(9),dp(9),p);
            p.setColor(0xFFF2F5FA); p.setTextAlign(Paint.Align.LEFT); p.setTextSize(dp(11));
            String value=clips.get(i).replace('\n',' ');
            int n=p.breakText(value,true,getWidth()-dp(30),null);
            c.drawText(value.substring(0,n),dp(18),top+dp(21),p);
        }
    }

    private void preview(Canvas c, Key k, int[] col) {
        float w = k.r.width() * 1.5f, h = dp(height) * 1.15f;
        float x = Math.max(w / 2, Math.min(getWidth() - w / 2, k.r.centerX()));
        float top = Math.max(dp(2), k.r.top - h - dp(6));
        float s = .7f + .3f * Math.min(1.08f, k.v);
        c.save();
        c.scale(s, s, x, top + h);
        p.setColor(0x55000000);
        c.drawRoundRect(x - w / 2, top + dp(3), x + w / 2, top + h + dp(3), dp(14), dp(14), p);
        p.setColor(theme == 1 ? 0xF0404A5E : col[1]);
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

    private Key find(float x, float y) {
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
        int a = ev.getActionMasked(), i = ev.getActionIndex(), id = ev.getPointerId(i);
        float tx = ev.getX(i), ty = ev.getY(i);
        if (easterEgg) return true;
        if (menuWheel) {
            if(a==MotionEvent.ACTION_MOVE){wheelSelection=radialIndex(tx,ty);invalidate();return true;}
            if(a==MotionEvent.ACTION_UP){
                removeCallbacks(menuHoldTask);
                int chosen=wheelSelection;
                menuWheel=false; menuLongTriggered=false; wheelSelection=-1;
                if(chosen==0) ime.startVoiceInput();
                else if(chosen==2){captureClipboard();clipPanel=true;}
                invalidate();return true;
            }
            if(a==MotionEvent.ACTION_CANCEL){removeCallbacks(menuHoldTask);menuWheel=false;invalidate();return true;}
            return true;
        }
        if (toolbarTouch) {
            if(a==MotionEvent.ACTION_UP){
                removeCallbacks(menuHoldTask);
                if(!menuLongTriggered){
                    if(menuPopup){
                        if(ty>=dp(32)&&ty<=dp(75)){
                            if(tx<getWidth()/2f) ime.startVoiceInput();
                            else {captureClipboard();clipPanel=true;}
                        }
                        menuPopup=false;
                    } else menuPopup=true;
                }
                toolbarTouch=false; invalidate();
            } else if(a==MotionEvent.ACTION_MOVE){
                menuTouchX=tx; menuTouchY=ty;
                if(menuWheel) wheelSelection=radialIndex(tx,ty);
            } else if(a==MotionEvent.ACTION_CANCEL){
                removeCallbacks(menuHoldTask);toolbarTouch=false;menuPopup=false;invalidate();
            }
            return true;
        }
        if (a == MotionEvent.ACTION_DOWN && ty < dp(STRIP)) {
            if(Math.abs(tx-getWidth()/2f)<dp(34)){
                toolbarTouch=true;menuLongTriggered=false;menuDownX=tx;menuDownY=ty;
                postDelayed(menuHoldTask,420);
                return true;
            }
        }
        if(menuPopup && a==MotionEvent.ACTION_DOWN && ty>=dp(STRIP+2) && ty<=dp(STRIP+42)){
            if(tx<getWidth()/2f) ime.startVoiceInput();
            else {captureClipboard();clipPanel=true;}
            menuPopup=false;invalidate();return true;
        }
        if(menuPopup && a==MotionEvent.ACTION_DOWN && ty>dp(STRIP)){menuPopup=false;invalidate();}
        if (clipPanel && a == MotionEvent.ACTION_DOWN) {
            int index=(int)((ty-dp(STRIP+34))/dp(35));
            if(index>=0 && index<clips.size()) ime.type(clips.get(index));
            clipPanel=false; invalidate(); return true;
        }
        if ((a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) && dragB == null) {
            B hb = mv > .5f && music.r.contains(tx, ty) ? music : clock.r.contains(tx, ty) ? clock : null;
            if (hb != null) {
                dragB = hb;
                dragId = id;
                hb.drag = true;
                moved = false;
                downX = tx;
                downY = ty;
                dragDx = hb.r.centerX() - tx;
                dragDy = hb.y - (ty - dp(24));
                invalidate();
                return true;
            }
        }
        if (dragB != null) {
            int j = ev.findPointerIndex(dragId);
            if (a == MotionEvent.ACTION_MOVE && j >= 0) {
                float nx = ev.getX(j) + dragDx;
                dragB.rot = Math.max(-14, Math.min(14, dragB.rot + (nx - dragB.f * getWidth()) * .4f));
                dragB.f = Math.max(0, Math.min(1, nx / getWidth()));
                float centerY = Math.max(dp(24), Math.min(getHeight() - dp(24), ev.getY(j) + dragDy));
                dragB.y = centerY - dp(24);
                if (Math.abs(ev.getX(j) - downX) + Math.abs(ev.getY(j) - downY) > dp(8)) moved = true;
                invalidate();
                return true;
            }
            if ((a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_POINTER_UP) && id == dragId) {
                if (!moved && dragB == music && ctl != null && tx > music.r.right - dp(52)) {
                    if (playing) ctl.getTransportControls().pause();
                    else ctl.getTransportControls().play();
                    playing = !playing;
                }
                dragB.drag = false;
                sp.edit().putFloat("cf", clock.f).putFloat("mf", music.f).apply();
                dragB = null;
                invalidate();
                return true;
            }
        }
        if ((a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) && emojiPanel) {
            if(ty<dp(STRIP+34)){
                float tabW=getWidth()/6f;
                emojiCategory=Math.max(0,Math.min(5,(int)(tx/tabW)));
            } else {
                float cw=getWidth()/6f, ch=dp(32);
                int row=(int)((ty-dp(STRIP+36))/ch), column=Math.max(0,Math.min(5,(int)(tx/cw)));
                int idx=row*6+column;
                if(idx>=0 && idx<EMOJI_SETS[emojiCategory].length) ime.type(EMOJI_SETS[emojiCategory][idx]);
                emojiPanel=false;
            }
            invalidate(); return true;
        }
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
            // быстрый набор: прошлая буква печатается сразу
            for (Key o : held.values())
                if (o.text() && !o.used) { removeCallbacks(o.task); o.used = true; act(o); }
            Key k = find(ev.getX(i), ev.getY(i));
            if (k != null) {
                held.put(id, k);
                spaceX = k.code.equals(" ") ? ev.getX(i) : spaceX;
                press(k);
            }
        } else if (a == MotionEvent.ACTION_MOVE) {
            for (int j = 0; j < ev.getPointerCount(); j++) {
                Key k = held.get(ev.getPointerId(j));
                if (k != null && k == popKey) {
                    popSel = Math.max(0, Math.min(popAlts.length() - 1,
                            Math.round((ev.getX(j) - popBase) * popDir / dp(46))));
                    continue;
                }
                if (k == null || !k.code.equals(" ")) continue;
                float dx = ev.getX(j) - spaceX;
                if (Math.abs(dx) > dp(12)) {
                    ime.move(dx < 0 ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT);
                    spaceX = ev.getX(j);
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
        k.longed = false;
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
                theme = (theme + 1) % COLORS.length;
                sp.edit().putInt("theme", theme).apply();
                build(true);
            };
        } else if (k.alt != null) {
            k.task = () -> {
                k.used = true;
                openPop(k);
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
                emojiPanel = !emojiPanel;
                break;
            case "collapse":
                if (!collapsePending) {
                    collapsePending = true;
                    collapseStart = SystemClock.uptimeMillis();
                    collapseRequested = false;
                }
                break;
            case ".":
                ime.type(".");
                break;
            case "enter":
                ime.enter();
                break;
            default:
                ime.type(cased(k.code));
        }
    }

    private static final int STRIP = 46;
    private static final String[] TABLE = {"её", "ьъ", "aàáâäãå", "eèéêë", "iìíîï", "oòóôöõ", "uùúûü", "cç", "nñ", "sß", "yý"};

    private static class B {
        final RectF r = new RectF();
        float f, y, vy, rot;
        boolean drag;
    }

    private final B clock = new B(), music = new B();
    private final RectF tmp = new RectF();
    private B dragB;
    private int dragId, popSel;
    private float dragDx, dragDy, downX, downY, popBase, popDir, mv, msp;
    private boolean moved, playing;
    private Key popKey;
    private String popAlts = "", hh = "--", mm = "--", title = "", artist = "";
    private long popT;
    private MediaController ctl;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            readClock();
            readMusic();
            invalidate();
            postDelayed(this, 1000);
        }
    };

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (clipboard != null) { try { clipboard.addPrimaryClipChangedListener(clipListener); captureClipboard(); } catch (RuntimeException ignored) {} }
        tick.run();
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        if (clipboard != null) { try { clipboard.removePrimaryClipChangedListener(clipListener); } catch (RuntimeException ignored) {} }
        super.onDetachedFromWindow();
    }

    private static String alts(String c, String digit) {
        String s = digit;
        for (String t : TABLE) if (t.startsWith(c)) { s = t.substring(1) + digit; break; }
        return s.isEmpty() ? null : s;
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

    private void openPop(Key k) {
        popKey = k;
        popAlts = k.alt;
        popSel = 0;
        popT = SystemClock.uptimeMillis();
        popBase = k.r.centerX();
        popDir = popBase < getWidth() / 2f ? 1 : -1;
        if (vib) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        invalidate();
    }

    private void glass(Canvas c, RectF r, float rad, int[] col) {
        p.setColor(0x55000000);
        c.drawRoundRect(r.left, r.top + dp(2), r.right, r.bottom + dp(3), rad, rad, p);
        p.setColor(theme == 1 ? 0xE0222C48 : col[2] | 0xFF000000);
        c.drawRoundRect(r, rad, rad, p);
        p.setColor(0x2EFFFFFF);
        c.drawRoundRect(r, rad, rad, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1));
        p.setColor(0x66FFFFFF);
        c.drawRoundRect(r, rad, rad, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x33FFFFFF);
        c.drawRoundRect(r.left + dp(5), r.top + dp(3), r.right - dp(5), r.top + r.height() * .42f, rad, rad, p);
    }

    private boolean drawPop(Canvas c, int[] col, long now) {
        if (popKey == null) return false;
        boolean busy = false;
        float d = dp(40), step = dp(46), cy = Math.max(d / 2 + dp(2), popKey.r.top - dp(32));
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
                p.setColor(col[4]);
                p.setAlpha(170);
                c.drawCircle(x, y, rad, p);
            }
            p.setColor(Color.WHITE);
            text(c, cased(popAlts.substring(i, i + 1)), x, y, 20);
        }
        return busy;
    }

    private void drawBubbleBurst(Canvas c, RectF r, float t, int color) {
        if (t <= 0f || r.isEmpty()) return;
        float cx = r.centerX(), cy = r.centerY();
        float radius = dp(8) + dp(34) * t;
        p.setColor(color);
        p.setAlpha((int)(210 * (1f - t)));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(2));
        c.drawCircle(cx, cy, radius, p);
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8.0;
            float d = dp(10) + dp(28) * t;
            float x = cx + (float)Math.cos(a) * d;
            float y = cy + (float)Math.sin(a) * d;
            c.drawCircle(x, y, dp(2.2f) * (1f - t), p);
        }
    }

    private boolean bubbles(Canvas c, float dt, int[] col) {
        float want = ctl != null ? 1 : 0;
        msp += ((want - mv) * 400 - msp * 24) * dt;
        mv += msp * dt;
        boolean busy = Math.abs(mv - want) > .01f;
        busy |= bubble(c, clock, dp(46), dp(40), 1, dt, col);
        if (mv > .02f)
            busy |= bubble(c, music, Math.min(getWidth() * .62f, dp(250)), dp(38), Math.min(1.1f, mv), dt, col);
        return busy;
    }

    private boolean bubble(Canvas c, B b, float w, float h, float appear, float dt, int[] col) {
        if (!b.drag) {
            b.vy += (-b.y * 500 - b.vy * 26) * dt;
            b.y += b.vy * dt;
        }
        b.rot = b.drag ? b.rot : (float)Math.sin(SystemClock.uptimeMillis()/650f + b.f*8f)*1.8f;
        float cx = Math.max(w / 2 + dp(6), Math.min(getWidth() - w / 2 - dp(6), b.f * getWidth()));
        float cy = dp(24) + b.y, s = appear * (b.drag ? 1.08f : 1);
        b.r.set(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2);
        c.save();
        c.rotate(b.rot, cx, cy);
        c.scale(s, s, cx, cy);
        glass(c, b.r, h / 2, col);
        p.setColor(Color.WHITE);
        if (b == clock) {
            text(c, hh, cx, cy - dp(8), 14);
            p.setAlpha(170);
            text(c, mm, cx, cy + dp(8), 14);
        } else {
            float bx = b.r.right - dp(22), tw = w - dp(66);
            p.setTextAlign(Paint.Align.LEFT);
            p.setTextSize(dp(13));
            c.drawText(cut(title, tw), b.r.left + dp(16), cy - dp(2), p);
            p.setTextSize(dp(11));
            p.setAlpha(150);
            c.drawText(cut(artist, tw), b.r.left + dp(16), cy + dp(11), p);
            p.setColor(col[4]);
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
        }
        c.restore();
        return b.drag || Math.abs(b.y) > .3f || Math.abs(b.vy) > 1 || Math.abs(b.rot) > .2f;
    }

    private String cut(String s, float max) {
        if (s == null) return "";
        int n = p.breakText(s, true, max, null);
        return n < s.length() ? s.substring(0, Math.max(0, n - 1)) + "…" : s;
    }
}
