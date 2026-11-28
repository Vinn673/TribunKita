package com.example.bookticket;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.bookticket.data.BookingStore;
import com.example.bookticket.databinding.ActivityMainBinding;
import com.example.bookticket.ui.EventAdapter;
import com.example.bookticket.ui.EventDetailActivity;
import com.example.bookticket.ui.MyTicketsActivity;
import com.example.bookticket.ui.SettingsActivity;
import com.example.bookticket.ui.VenueActivity;

public class MainActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.toolbar.inflateMenu(R.menu.main_menu);
        binding.toolbar.setOnMenuItemClickListener(item -> {
            Class<?> destination;
            if (item.getItemId() == R.id.menu_tickets) destination = MyTicketsActivity.class;
            else if (item.getItemId() == R.id.menu_venue) destination = VenueActivity.class;
            else destination = SettingsActivity.class;
            startActivity(new Intent(this, destination));
            return true;
        });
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
}
