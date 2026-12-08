package com.example.bookticket;

import android.app.Application;
import android.content.Context;
import androidx.appcompat.app.AppCompatDelegate;

public class BookTicketApp extends Application {
    public static final String PREFS = "settings";
    public static final String THEME = "theme";

    @Override public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(themeMode(this));
    }

    public static int themeMode(Context context) {
        int saved = context.getSharedPreferences(PREFS, MODE_PRIVATE)
                .getInt(THEME, AppCompatDelegate.MODE_NIGHT_NO);
        return saved == AppCompatDelegate.MODE_NIGHT_YES
                ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
    }
}
