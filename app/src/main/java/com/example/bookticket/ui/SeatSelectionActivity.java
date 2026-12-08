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
import com.example.bookticket.data.SectionAvailability;
import com.example.bookticket.data.online.OnlineBooking;
import com.example.bookticket.data.online.SeatUpdates;
import com.example.bookticket.databinding.ActivitySeatsBinding;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class SeatSelectionActivity extends AppCompatActivity {
    private final Set<Long> selected = new HashSet<>();
    private ActivitySeatsBinding binding;
    private SeatAdapter adapter;
    private int eventId, sectionId;
    private boolean loading;
    private boolean inventoryReady;
    private int seatPrice;
    private SeatUpdates updates;
    private String requestId;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivitySeatsBinding.inflate(getLayoutInflater()); setContentView(binding.getRoot());
        eventId = getIntent().getIntExtra("eventId", -1); sectionId = getIntent().getIntExtra("sectionId", -1);
        if (state != null) {
            long[] ids = state.getLongArray("selected");
            if (ids != null) for (long id : ids) selected.add(id);
            requestId = state.getString("requestId");
        }
        updates = new SeatUpdates(eventId, this::refresh);
        binding.toolbar.setNavigationIcon(R.drawable.ic_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        adapter = new SeatAdapter(selected, id -> {
            if (!selected.add(id)) selected.remove(id);
            requestId = null;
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
    @Override protected void onResume() {
        super.onResume();
        refresh();
        updates.start();
    }

    @Override protected void onPause() {
        updates.stop();
        super.onPause();
    }

    private void refresh() {
        if (loading || isFinishing() || isDestroyed()) return;
        loading = true; update();
        BookingStore.IO.execute(() -> {
            try {
                BookingStore store = BookingStore.get(this);
                List<Seat> seats = store.availableGrid(eventId, sectionId);
                int price = loadSeatPrice(store);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    seatPrice = price;
                    Set<Long> available = new HashSet<>();
                    for (Seat seat : seats) if (seat.bookingCode == null) available.add(seat.id);
                    if (requestId == null) selected.retainAll(available);
                    adapter.setSeats(seats);
                    inventoryReady = true;
                    loading = false;
                    update();
                });
            } catch (RuntimeException failure) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    loading = false;
                    inventoryReady = false;
                    Toast.makeText(this, R.string.online_error, Toast.LENGTH_SHORT).show();
                    update();
                });
            }
        });
    }
    private int loadSeatPrice(BookingStore store) {
        if (OnlineBooking.configured()) {
            for (SectionAvailability section : store.sectionAvailability(eventId)) {
                if (section.sectionId == sectionId) return section.price;
            }
            throw new IllegalStateException("Unknown section");
        }
        Event event = store.event(eventId);
        Section section = store.section(sectionId);
        return event != null && section != null ? event.basePrice + section.surcharge : 0;
    }
    private void update() {
        binding.summary.setText(getString(R.string.selection_summary, UiText.section(this, sectionId), selected.size()));
        binding.total.setText(getString(R.string.total_label, EventText.price(this, seatPrice * selected.size())));
        binding.checkout.setEnabled(!loading && inventoryReady && !selected.isEmpty());
    }
    private void reserve() {
        if (AccountActivity.requireLogin(this)) return;
        loading = true; update();
        List<Long> ids = new ArrayList<>(selected);
        if (requestId == null) requestId = UUID.randomUUID().toString();
        String attempt = requestId;
        BookingStore.IO.execute(() -> {
            Reservation reservation;
            try {
                reservation = BookingStore.get(this).hold(eventId, sectionId, ids, attempt);
            } catch (RuntimeException failure) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    loading = false;
                    update();
                    Toast.makeText(this, R.string.online_action_failed, Toast.LENGTH_LONG).show();
                });
                return;
            }
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    if (reservation != null && isFinishing()) BookingStore.IO.execute(() -> {
                        try {
                            BookingStore.get(getApplicationContext()).abandon(reservation.code);
                        } catch (RuntimeException ignored) {
                            // The reservation expires automatically if cancellation fails.
                        }
                    });
                    return;
                }
                loading = false;
                requestId = null;
                if (reservation == null || !Reservation.HELD.equals(reservation.status)) {
                    Toast.makeText(this, R.string.seats_changed, Toast.LENGTH_LONG).show();
                    refresh();
                    return;
                }
                selected.clear();
                update();
                startActivity(new Intent(this, CheckoutActivity.class).putExtra("bookingCode", reservation.code));
            });
        });
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        long[] ids = new long[selected.size()]; int i = 0; for (long id : selected) ids[i++] = id;
        out.putLongArray("selected", ids);
        out.putString("requestId", requestId);
        super.onSaveInstanceState(out);
    }
}
