package com.example.bookticket.ui;
import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.example.bookticket.R;
import com.example.bookticket.data.BookingStore;
import com.example.bookticket.data.Event;
import com.example.bookticket.databinding.ActivityDetailBinding;

public class EventDetailActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ActivityDetailBinding binding = ActivityDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.toolbar.setNavigationIcon(R.drawable.ic_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        int id = getIntent().getIntExtra("eventId", -1);
        binding.book.setEnabled(false);
        binding.book.setOnClickListener(v -> startActivity(new Intent(this, StadiumActivity.class).putExtra("eventId", id)));
        binding.venue.setOnClickListener(v -> startActivity(new Intent(this, VenueActivity.class)));
        BookingStore.IO.execute(() -> {
            Event event = BookingStore.get(this).event(id);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (event == null) { finish(); return; }
                binding.title.setText(EventText.title(this, event.id));
                binding.poster.setImageResource(EventText.poster(event.id));
                binding.schedule.setText(EventText.date(event));
                binding.price.setText(getString(R.string.price_from, EventText.price(this, event.basePrice)));
                binding.book.setEnabled(true);
            });
        });
    }
}
