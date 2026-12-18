package com.example.neonkb;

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
        button("Разрешить плавающие пузырьки поверх приложений").setOnClickListener(v -> {
            if (android.os.Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
                Intent overlay = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:" + getPackageName()));
                startActivity(overlay);
            } else Toast.makeText(this, "Разрешение уже включено. Открой клавиатуру, чтобы увидеть пузырьки.", Toast.LENGTH_LONG).show();
        });
        button("Доступ к музыке (для пузыря с песней)").setOnClickListener(v ->
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        EditText test = new EditText(this);
        test.setHint("3. Попробуй здесь (настройки применятся при новом открытии)");
        root.addView(test);
        cycle("Тема", "theme", KeyboardService.THEMES);
        cycle("Анимация нажатия", "press", KeyboardService.PRESS);
        toggle("Анимация переключения", "trans", true);
        toggle("Эффекты нажатия (волна, лапки)", "parts", false);
        toggle("Вибрация", "vib", true);
        toggle("Звук клавиш", "snd", false);
        toggle("Ряд с цифрами", "nums", false);
        TextView label = new TextView(this);
        label.setText("Высота клавиш");
        root.addView(label);
        SeekBar bar = new SeekBar(this);
        bar.setMax(22);
        bar.setProgress(sp.getInt("h", 48) - 40);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) { sp.edit().putInt("h", v + 40).apply(); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        root.addView(bar);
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

    private void cycle(String title, String key, String[] values) {
        Button btn = button(title + ": " + values[sp.getInt(key, 0)]);
        btn.setOnClickListener(v -> {
            int next = (sp.getInt(key, 0) + 1) % values.length;
            sp.edit().putInt(key, next).apply();
            btn.setText(title + ": " + values[next]);
        });
    }

    private void toggle(String title, String key, boolean def) {
        Switch s = new Switch(this);
        s.setText(title);
        s.setChecked(sp.getBoolean(key, def));
        s.setOnCheckedChangeListener((v, on) -> sp.edit().putBoolean(key, on).apply());
        root.addView(s);
    }
}
