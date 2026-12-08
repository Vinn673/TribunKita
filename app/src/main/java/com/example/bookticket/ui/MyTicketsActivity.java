package com.example.bookticket.ui;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.bookticket.R;
import com.example.bookticket.data.BookingStore;
import com.example.bookticket.data.Ticket;
import com.example.bookticket.databinding.ActivityTicketsBinding;
import java.util.List;

public class MyTicketsActivity extends AppCompatActivity {
    private ActivityTicketsBinding binding;
    private TicketAdapter adapter;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); binding = ActivityTicketsBinding.inflate(getLayoutInflater()); setContentView(binding.getRoot());
        NativeNavigation.bind(this, binding.bottomNavigation, R.id.navTickets);
        binding.toolbar.setNavigationIcon(R.drawable.ic_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        adapter = new TicketAdapter(code -> startActivity(new Intent(this, TicketActivity.class).putExtra("bookingCode", code)));
        binding.list.setLayoutManager(new LinearLayoutManager(this)); binding.list.setAdapter(adapter);
    }
    @Override protected void onResume() {
        super.onResume();
        BookingStore.IO.execute(() -> {
            List<Ticket> tickets;
            try {
                tickets = BookingStore.get(this).tickets();
            } catch (RuntimeException failure) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    adapter.setTickets(java.util.Collections.emptyList());
                    binding.empty.setVisibility(View.GONE);
                    Toast.makeText(this, R.string.online_error, Toast.LENGTH_LONG).show();
                });
                return;
            }
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                adapter.setTickets(tickets); binding.empty.setVisibility(tickets.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }
}
