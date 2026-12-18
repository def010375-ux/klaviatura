package com.example.neonkb;

import android.inputmethodservice.InputMethodService;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.content.Intent;

public class KeyboardService extends InputMethodService {
    static final String[] THEMES = {"Как на фото", "Стекло", "Котики", "Nothing"};
    static final String[] PRESS = {"Пружина", "Пузырь", "Выкл"};
    private KeyboardView view;
    private String typedTrail = "";
    private InputConnection voiceConnection;
    static KeyboardService activeIme;

    @Override public View onCreateInputView() {
        activeIme = this;
        view = new KeyboardView(this);
        return view;
    }

    @Override public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        activeIme = this;
        view.load();
        try { startService(new Intent(this, OverlayService.class).setAction(OverlayService.SHOW)); } catch (RuntimeException ignored) {}
        autoCaps();
    }

    @Override public void onFinishInputView(boolean finishing) {
        if (view != null) view.release();
        try { startService(new Intent(this, OverlayService.class).setAction(OverlayService.HIDE)); } catch (RuntimeException ignored) {}
        super.onFinishInputView(finishing);
    }

    @Override public void onDestroy() {
        if (activeIme == this) activeIme = null;
        super.onDestroy();
    }

    @Override public void onUpdateSelection(int os, int oe, int ns, int ne, int cs, int ce) {
        super.onUpdateSelection(os, oe, ns, ne, cs, ce);
        autoCaps();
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
        if (s.length() == 1) {
            typedTrail = (typedTrail + s).toLowerCase();
            if (typedTrail.length() > 16) typedTrail = typedTrail.substring(typedTrail.length() - 16);
            if (typedTrail.endsWith("darknes1") && view != null) {
                view.triggerEasterEgg();
                typedTrail = "";
            }
        } else if (s.contains(" ")) typedTrail = "";
        autoCaps();
    }

    void startVoiceInput() {
        voiceConnection = getCurrentInputConnection();
        if (voiceConnection == null) return;
        try {
            Intent intent = new Intent(this, VoiceInputActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        } catch (RuntimeException error) {
            voiceConnection = null;
            android.widget.Toast.makeText(this, "Не удалось открыть голосовой ввод", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    static void deliverVoiceText(String text) {
        if (activeIme == null || text == null || text.trim().isEmpty()) return;
        String value=text.trim();
        InputConnection target=activeIme.voiceConnection;
        activeIme.voiceConnection=null;
        if(target!=null) target.commitText(value,1);
        else activeIme.type(value);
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
