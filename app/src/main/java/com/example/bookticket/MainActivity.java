package com.example.bookticket;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.bookticket.data.BookingStore;
import com.example.bookticket.databinding.ActivityMainBinding;
import com.example.bookticket.ui.EventAdapter;
import com.example.bookticket.ui.AccountActivity;
import com.example.bookticket.ui.EventDetailActivity;
import com.example.bookticket.ui.NativeNavigation;

public class MainActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (AccountActivity.requireLogin(this)) return;
        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        NativeNavigation.bind(this, binding.bottomNavigation, android.view.View.NO_ID);
        EventAdapter adapter = new EventAdapter(id -> startActivity(new Intent(this, EventDetailActivity.class).putExtra("eventId", id)));
        binding.eventList.setLayoutManager(new LinearLayoutManager(this));
        binding.eventList.setAdapter(adapter);
        BookingStore.IO.execute(() -> {
            BookingStore store = BookingStore.get(this);
            store.seed();
            java.util.List<com.example.bookticket.data.Event> events = store.events();
            runOnUiThread(() -> { if (!isFinishing() && !isDestroyed()) adapter.setEvents(events); });
        });
    }

    @Override protected void onStart() {
        super.onStart();
        if (!isFinishing()) AccountActivity.requireLogin(this);
    }
}
