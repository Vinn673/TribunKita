package com.example.bookticket.ui;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import com.example.bookticket.R;
import com.example.bookticket.data.BookingStore;
import com.example.bookticket.data.Reservation;
import com.example.bookticket.data.Seat;
import com.example.bookticket.data.Event;
import com.example.bookticket.data.Section;
import com.example.bookticket.databinding.ActivitySeatsBinding;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SeatSelectionActivity extends AppCompatActivity {
    private final Set<Long> selected = new HashSet<>();
    private ActivitySeatsBinding binding;
    private SeatAdapter adapter;
    private int eventId, sectionId;
    private boolean loading;
    private int seatPrice;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivitySeatsBinding.inflate(getLayoutInflater()); setContentView(binding.getRoot());
        eventId = getIntent().getIntExtra("eventId", -1); sectionId = getIntent().getIntExtra("sectionId", -1);
        if (state != null) { long[] ids = state.getLongArray("selected"); if (ids != null) for (long id : ids) selected.add(id); }
        binding.toolbar.setNavigationIcon(R.drawable.ic_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        adapter = new SeatAdapter(selected, id -> {
            if (!selected.add(id)) selected.remove(id);
            adapter.refreshSeat(id);
            update();
        },
                eventId % 2 == 0 ? R.string.stage_indicator : R.string.pitch_indicator);
        android.content.res.Configuration configuration = getResources().getConfiguration();
        int columns = configuration.screenWidthDp >= 352 && configuration.fontScale <= 1.3f ? 6 : 3;
        GridLayoutManager grid = new GridLayoutManager(this, columns);
        grid.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override public int getSpanSize(int position) { return position == 0 ? columns : 1; }
        });
        binding.seats.setLayoutManager(grid);
        binding.seats.setAdapter(adapter);
        binding.checkout.setOnClickListener(v -> reserve());
        update();
    }
    @Override protected void onResume() { super.onResume(); refresh(); }
    private void refresh() {
        loading = true; update();
        BookingStore.IO.execute(() -> {
            BookingStore store = BookingStore.get(this);
            List<Seat> seats = store.availableGrid(eventId, sectionId);
            Event event = store.event(eventId);
            Section section = store.section(sectionId);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                seatPrice = event != null && section != null ? event.basePrice + section.surcharge : 0;
                Set<Long> available = new HashSet<>();
                for (Seat seat : seats) if (seat.bookingCode == null) available.add(seat.id);
                selected.retainAll(available);
                adapter.setSeats(seats); loading = false; update();
            });
        });
    }
    private void update() {
        binding.summary.setText(getString(R.string.selection_summary, UiText.section(this, sectionId), selected.size()));
        binding.total.setText(getString(R.string.total_label, EventText.price(this, seatPrice * selected.size())));
        binding.checkout.setEnabled(!loading && !selected.isEmpty());
    }
    private void reserve() {
        loading = true; update();
        List<Long> ids = new ArrayList<>(selected);
        BookingStore.IO.execute(() -> {
            Reservation reservation = BookingStore.get(this).hold(eventId, sectionId, ids);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    if (reservation != null) BookingStore.IO.execute(() -> BookingStore.get(getApplicationContext()).abandon(reservation.code));
                    return;
                }
                if (reservation == null) { Toast.makeText(this, R.string.seats_changed, Toast.LENGTH_LONG).show(); refresh(); return; }
                selected.clear();
                startActivity(new Intent(this, CheckoutActivity.class).putExtra("bookingCode", reservation.code));
            });
        });
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        long[] ids = new long[selected.size()]; int i = 0; for (long id : selected) ids[i++] = id;
        out.putLongArray("selected", ids); super.onSaveInstanceState(out);
    }
}
