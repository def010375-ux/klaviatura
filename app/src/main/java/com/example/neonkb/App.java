package com.example.neonkb;

import android.app.Application;
import android.util.Log;

public class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        Thread.UncaughtExceptionHandler old = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            getSharedPreferences("crash", MODE_PRIVATE).edit()
                .putString("log", Log.getStackTraceString(e)).commit();
            old.uncaughtException(t, e);
        });
    }
}
