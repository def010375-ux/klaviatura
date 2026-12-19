package com.example.neonkb;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

public class MainActivity extends Activity {
    private SharedPreferences sp;
    private LinearLayout root;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String log = getSharedPreferences("crash", MODE_PRIVATE).getString("log", null);
        if (log != null) { showCrash(log); return; }
        sp = getSharedPreferences("kb", MODE_PRIVATE);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 48, 48, 48);
        button("1. Включить клавиатуру").setOnClickListener(v ->
            startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        button("2. Выбрать Neon Keyboard").setOnClickListener(v ->
            ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
        button("Доступ к музыке (пузырь с песней)").setOnClickListener(v ->
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        button("Разрешить микрофон (голосовой помощник)").setOnClickListener(v ->
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1));
        TextView hint = new TextView(this);
        hint.setText("Остальные настройки теперь внутри самой клавиатуры: значок шестерёнки.");
        root.addView(hint);
        EditText test = new EditText(this);
        test.setHint("3. Попробуй здесь");
        root.addView(test);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }

    private void showCrash(String log) {
        String text = "Android " + android.os.Build.VERSION.RELEASE + ", " + android.os.Build.MODEL + "\n" + log;
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 48, 48, 48);
        button("Скопировать ошибку").setOnClickListener(v ->
            ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                .setPrimaryClip(android.content.ClipData.newPlainText("crash", text)));
        button("Продолжить").setOnClickListener(v -> {
            getSharedPreferences("crash", MODE_PRIVATE).edit().clear().commit();
            recreate();
        });
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextIsSelectable(true);
        root.addView(view);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }

    private Button button(String text) {
        Button btn = new Button(this);
        btn.setText(text);
        root.addView(btn);
        return btn;
    }
}
