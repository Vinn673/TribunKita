package com.example.bookticket.ui;

import android.app.Activity;
import android.content.Intent;
import android.widget.Button;

import com.example.bookticket.MainActivity;
import com.example.bookticket.databinding.BottomNavigationBinding;

/** The app's four destinations share the event list as their back-stack entry. */
public final class NativeNavigation {
    private NativeNavigation() {}

    public static void bind(Activity activity, BottomNavigationBinding bar, int selectedId) {
        bindButton(activity, bar.navTickets, selectedId, MyTicketsActivity.class);
        bindButton(activity, bar.navLocation, selectedId, VenueActivity.class);
        bindButton(activity, bar.navAccount, selectedId, AccountActivity.class);
        bindButton(activity, bar.navSettings, selectedId, SettingsActivity.class);
    }

    private static void bindButton(Activity activity, Button button, int selectedId,
                                   Class<? extends Activity> destination) {
        boolean selected = button.getId() == selectedId;
        button.setSelected(selected);
        button.setOnClickListener(view -> {
            if (selected || AccountActivity.requireLogin(activity)) return;
            if (destination == AccountActivity.class) {
                AccountActivity.openProfile(activity);
            } else {
                activity.startActivity(new Intent(activity, destination));
            }
            if (!(activity instanceof MainActivity)) activity.finish();
        });
    }
}
