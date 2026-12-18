package com.example.bookticket.ui;
import android.graphics.Bitmap;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.bookticket.R;
import com.example.bookticket.data.BookingStore;
import com.example.bookticket.data.Event;
import com.example.bookticket.data.Seat;
import com.example.bookticket.data.Ticket;
import com.example.bookticket.data.online.OnlineBooking;
import com.example.bookticket.databinding.ActivityTicketBinding;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;
import java.util.List;

public class TicketActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); ActivityTicketBinding binding = ActivityTicketBinding.inflate(getLayoutInflater()); setContentView(binding.getRoot());
        binding.toolbar.setNavigationIcon(R.drawable.ic_back);
        binding.ticketPaper.setClipToOutline(true);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        String code = getIntent().getStringExtra("bookingCode");
        if (code == null) { finish(); return; }
        binding.myTickets.setOnClickListener(view -> {
            startActivity(new Intent(this, MyTicketsActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            finish();
        });
        BookingStore.IO.execute(() -> loadTicket(code, binding));
    }

    private void loadTicket(String code, ActivityTicketBinding binding) {
        try {
            BookingStore store = BookingStore.get(this);
            Ticket ticket = store.ticket(code);
            boolean confirmed = ticket != null && (OnlineBooking.configured() || store.isConfirmed(code));
            Event event = ticket == null ? null : store.event(ticket.eventId);
            List<Seat> seats = ticket == null ? java.util.Collections.emptyList() : store.bookedSeats(code);
            Bitmap qr = makeQr(code);
            com.example.bookticket.data.chain.ChainStatus chain = ticket == null ? null
                    : com.example.bookticket.data.chain.ChainLedger.get(this).sealAndVerify(ticket, confirmed);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (ticket == null || event == null) { finish(); return; }
                binding.code.setText(code);
                binding.paidBadge.setVisibility(confirmed ? View.VISIBLE : View.GONE);
                binding.title.setText(EventText.title(this, event.id));
                binding.details.setText(getString(R.string.ticket_details, EventText.date(event), UiText.section(this, ticket.sectionId), UiText.seats(this, seats), EventText.price(this, ticket.total)));
                ChainBadge.show(binding.chainStatus, binding.chainHash, chain);
                if (qr == null) binding.qrError.setVisibility(View.VISIBLE); else binding.qr.setImageBitmap(qr);
            });
        } catch (RuntimeException failure) {
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(this, R.string.online_error, Toast.LENGTH_LONG).show();
                finish();
            });
        }
    }
    private Bitmap makeQr(String code) {
        try {
            BitMatrix matrix = new MultiFormatWriter().encode(code, BarcodeFormat.QR_CODE, 480, 480);
            Bitmap bitmap = Bitmap.createBitmap(480, 480, Bitmap.Config.ARGB_8888);
            int[] pixels = new int[480 * 480];
            for (int y = 0; y < 480; y++) for (int x = 0; x < 480; x++) pixels[y * 480 + x] = matrix.get(x, y) ? Color.BLACK : Color.WHITE;
            bitmap.setPixels(pixels, 0, 480, 0, 0, 480, 480);
            return bitmap;
        } catch (com.google.zxing.WriterException e) { return null; }
    }
}
