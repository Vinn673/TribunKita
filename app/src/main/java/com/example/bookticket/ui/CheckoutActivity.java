package com.example.bookticket.ui;
import android.animation.ObjectAnimator;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.IBinder;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.example.bookticket.R;
import com.example.bookticket.MainActivity;
import com.example.bookticket.data.BookingStore;
import com.example.bookticket.data.BookingTime;
import com.example.bookticket.data.Event;
import com.example.bookticket.data.Reservation;
import com.example.bookticket.data.Seat;
import com.example.bookticket.data.Ticket;
import com.example.bookticket.data.online.OnlineBooking;
import com.example.bookticket.databinding.ActivityCheckoutBinding;
import com.example.bookticket.service.BookingTimerService;
import java.util.List;
import java.util.Locale;

public class CheckoutActivity extends AppCompatActivity {
    private ActivityCheckoutBinding binding;
    private String code;
    private Reservation reservation;
    private boolean bound, confirming;
    private Boolean urgentCountdown;
    private BookingTimerService.LocalBinder timer;
    private final ServiceConnection connection = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder service) { timer = (BookingTimerService.LocalBinder) service; startTimer(); }
        @Override public void onServiceDisconnected(ComponentName name) { timer = null; }
    };
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); binding = ActivityCheckoutBinding.inflate(getLayoutInflater()); setContentView(binding.getRoot());
        code = getIntent().getStringExtra("bookingCode");
        if (code == null) { finish(); return; }
        binding.toolbar.setNavigationIcon(R.drawable.ic_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        binding.confirm.setOnClickListener(v -> confirm());
    }
    @Override protected void onStart() {
        super.onStart();
        if (code == null) return;
        bound = bindService(new Intent(this, BookingTimerService.class), connection, Context.BIND_AUTO_CREATE);
        BookingStore.IO.execute(this::loadOrder);
    }

    private void loadOrder() {
        try {
            BookingStore store = BookingStore.get(this);
            Reservation data = store.reservation(code);
            Ticket existing = store.ticket(code);
            Event event = data == null ? null : store.event(data.eventId);
            List<Seat> seats = data == null ? java.util.Collections.emptyList() : store.bookedSeats(code);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (existing != null) { openTicket(); return; }
                if (data == null || event == null) { finish(); return; }
                reservation = data;
                binding.orderTitle.setText(EventText.title(this, event.id));
                binding.section.setText(UiText.section(this, data.sectionId));
                binding.seatList.setText(UiText.seats(this, seats));
                binding.total.setText(getString(R.string.total_label, EventText.price(this, data.total)));
                startTimer();
            });
        } catch (RuntimeException failure) {
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(this, R.string.online_error, Toast.LENGTH_LONG).show();
                finish();
            });
        }
    }
    private void startTimer() {
        if (timer == null || reservation == null) return;
        if (!Reservation.HELD.equals(reservation.status)) { tick(0); return; }
        timer.start(reservation.expiresAt, this::tick);
    }
    private void tick(long remaining) {
        long seconds = BookingTime.displaySeconds(remaining);
        binding.countdown.setText(remaining == 0 ? getString(R.string.expired) : getString(R.string.time_remaining, String.format(Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60)));
        boolean urgent = remaining < 60000;
        if (urgentCountdown == null || urgentCountdown != urgent) {
            int color = ContextCompat.getColor(this, urgent ? R.color.urgent : R.color.on_surface);
            if (urgentCountdown == null) {
                binding.countdown.setTextColor(color);
            } else {
                ObjectAnimator.ofArgb(binding.countdown, "textColor",
                        binding.countdown.getCurrentTextColor(), color).setDuration(180).start();
            }
            urgentCountdown = urgent;
        }
        binding.confirm.setEnabled(remaining > 0 && !confirming);
        if (remaining == 0 && !OnlineBooking.configured()) {
            BookingStore.IO.execute(() -> BookingStore.get(this).reservation(code));
        }
    }
    private void confirm() {
        if (confirming) return;
        confirming = true; binding.confirm.setEnabled(false);
        BookingStore.IO.execute(() -> {
            Ticket ticket;
            try {
                ticket = BookingStore.get(this).confirm(code);
            } catch (RuntimeException failure) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    confirming = false;
                    startTimer();
                    Toast.makeText(this, R.string.online_action_failed, Toast.LENGTH_LONG).show();
                });
                return;
            }
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (ticket == null) { tick(0); return; }
                openTicket();
            });
        });
    }
    private void openTicket() {
        Intent events = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        Intent ticket = new Intent(this, TicketActivity.class).putExtra("bookingCode", code);
        startActivities(new Intent[]{events, ticket});
        finish();
    }
    @Override protected void onStop() {
        if (timer != null) timer.stop(); timer = null;
        if (bound) { unbindService(connection); bound = false; }
        super.onStop();
    }
}
