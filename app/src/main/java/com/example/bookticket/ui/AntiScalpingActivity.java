package com.example.bookticket.ui;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.bookticket.R;
import com.example.bookticket.databinding.ActivityAntiScalpingBinding;

/** Hosts the simulated anti-scalping scenarios. */
public class AntiScalpingActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ActivityAntiScalpingBinding binding = ActivityAntiScalpingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.toolbar.setNavigationIcon(R.drawable.ic_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        AntiScalpingPanel.bind(this, binding.antiScalping);
    }
}
