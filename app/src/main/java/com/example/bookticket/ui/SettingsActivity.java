package com.example.bookticket.ui;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import com.example.bookticket.BookTicketApp;
import com.example.bookticket.R;
import com.example.bookticket.databinding.ActivitySettingsBinding;

public class SettingsActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ActivitySettingsBinding binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.toolbar.setNavigationIcon(R.drawable.ic_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        int mode = getSharedPreferences(BookTicketApp.PREFS, MODE_PRIVATE)
                .getInt(BookTicketApp.THEME, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        binding.themeGroup.check(mode == AppCompatDelegate.MODE_NIGHT_YES ? R.id.darkTheme
                : mode == AppCompatDelegate.MODE_NIGHT_NO ? R.id.lightTheme : R.id.systemTheme);
        binding.themeGroup.setOnCheckedChangeListener((group, id) -> {
            int choice = id == R.id.darkTheme ? AppCompatDelegate.MODE_NIGHT_YES
                    : id == R.id.lightTheme ? AppCompatDelegate.MODE_NIGHT_NO
                    : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            getSharedPreferences(BookTicketApp.PREFS, MODE_PRIVATE).edit()
                    .putInt(BookTicketApp.THEME, choice).apply();
            AppCompatDelegate.setDefaultNightMode(choice);
        });
    }
}
