package com.example.neonkb;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.inputmethodservice.InputMethodService;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;

public class KeyboardService extends InputMethodService {
    static final String[] THEMES = {"Как на фото", "Стекло", "Котики", "Nothing", "Закат", "Матрица", "Океан", "Сакура"};
    static final String[] PRESS = {"Пружина", "Пузырь", "Выкл"};
    private KeyboardView view;

    @Override public void onCreate() {
        super.onCreate();
        // прозрачное окно: сверху клавиатуры плавают пузыри поверх приложения
        getWindow().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).addPrimaryClipChangedListener(this::readClip);
    }

    @Override public View onCreateInputView() {
        view = new KeyboardView(this);
        return view;
    }

    @Override public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        view.load();
        readClip();
        autoCaps();
    }

    @Override public void onFinishInputView(boolean finishing) {
        if (view != null) view.release();
        super.onFinishInputView(finishing);
    }

    @Override public void onComputeInsets(Insets outInsets) {
        super.onComputeInsets(outInsets);
        if (view == null) return;
        // приложение подстраивается только под саму клавиатуру, а нажатия вне пузырей проходят сквозь
        outInsets.contentTopInsets = view.bodyTop();
        outInsets.visibleTopInsets = view.bodyTop();
        outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION;
        view.touchRegion(outInsets.touchableRegion);
    }

    @Override public boolean onEvaluateFullscreenMode() { return false; }

    @Override public void onUpdateSelection(int os, int oe, int ns, int ne, int cs, int ce) {
        super.onUpdateSelection(os, oe, ns, ne, cs, ce);
        autoCaps();
    }

    private void readClip() {
        try {
            ClipData d = ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).getPrimaryClip();
            if (view == null || d == null || d.getItemCount() == 0) return;
            CharSequence t = d.getItemAt(0).coerceToText(this);
            if (t != null) view.onClip(t.toString());
        } catch (RuntimeException ignored) {
        }
    }

    void type(String s) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (s.equals(" ")) {
            // двойной пробел ставит точку
            CharSequence b = ic.getTextBeforeCursor(2, 0);
            if (b != null && b.length() == 2 && b.charAt(1) == ' ' && Character.isLetterOrDigit(b.charAt(0))) {
                ic.deleteSurroundingText(1, 0);
                s = ". ";
            }
        }
        ic.commitText(s, 1);
        autoCaps();
    }

    void delete() { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL); }
    void move(int code) { sendDownUpKeyEvents(code); }
    void enter() { sendKeyChar('\n'); }

    private void autoCaps() {
        InputConnection ic = getCurrentInputConnection();
        EditorInfo info = getCurrentInputEditorInfo();
        if (view != null && ic != null && info != null)
            view.setAutoShift(ic.getCursorCapsMode(info.inputType) != 0);
    }
}
