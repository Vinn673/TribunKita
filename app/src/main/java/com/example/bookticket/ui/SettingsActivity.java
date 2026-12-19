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
        NativeNavigation.bind(this, binding.bottomNavigation, R.id.navSettings);
        binding.antiScalping.setOnClickListener(v ->
                startActivity(new android.content.Intent(this, AntiScalpingActivity.class)));
        binding.gateSimulation.setOnClickListener(v ->
                startActivity(new android.content.Intent(this, GateSimulationActivity.class)));
        binding.toolbar.setNavigationIcon(R.drawable.ic_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        binding.themeGroup.check(BookTicketApp.themeMode(this) == AppCompatDelegate.MODE_NIGHT_YES
                ? R.id.darkTheme : R.id.lightTheme);
        binding.themeGroup.setOnCheckedChangeListener((group, id) -> {
            int choice = id == R.id.darkTheme ? AppCompatDelegate.MODE_NIGHT_YES
                    : AppCompatDelegate.MODE_NIGHT_NO;
            getSharedPreferences(BookTicketApp.PREFS, MODE_PRIVATE).edit()
                    .putInt(BookTicketApp.THEME, choice).apply();
            AppCompatDelegate.setDefaultNightMode(choice);
        });
    }
}
