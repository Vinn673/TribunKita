package com.example.bookticket.ui;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.bookticket.data.Ticket;
import com.example.bookticket.databinding.ItemTicketBinding;
import java.util.ArrayList;
import java.util.List;

public class TicketAdapter extends RecyclerView.Adapter<TicketAdapter.Holder> {
    public interface Listener { void onTicket(String code); }
    private final Listener listener;
    private final List<Ticket> tickets = new ArrayList<>();
    public TicketAdapter(Listener listener) { this.listener = listener; }
    public void setTickets(List<Ticket> values) { tickets.clear(); tickets.addAll(values); notifyDataSetChanged(); }
    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) { return new Holder(ItemTicketBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false)); }
    @Override public void onBindViewHolder(@NonNull Holder h, int position) {
        Ticket ticket = tickets.get(position);
        h.binding.title.setText(EventText.title(h.itemView.getContext(), ticket.eventId));
        h.binding.poster.setImageResource(EventText.poster(ticket.eventId));
        h.binding.code.setText(ticket.bookingCode);
        h.itemView.setOnClickListener(v -> listener.onTicket(ticket.bookingCode));
    }
    @Override public int getItemCount() { return tickets.size(); }
    static class Holder extends RecyclerView.ViewHolder {
        ItemTicketBinding binding;
        Holder(ItemTicketBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            itemView.setClipToOutline(true);
        }
    }
}
