package com.example.bookticket;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;

public class BookTicketApp extends Application {
    public static final String PREFS = "settings";
    public static final String THEME = "theme";

    @Override public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(getSharedPreferences(PREFS, MODE_PRIVATE)
                .getInt(THEME, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));
    }
}
