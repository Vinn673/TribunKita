package com.example.bookticket.ui;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.bookticket.R;
import com.example.bookticket.data.Seat;
import com.example.bookticket.databinding.ItemSeatBinding;
import com.example.bookticket.databinding.ItemSeatHeaderBinding;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class SeatAdapter extends RecyclerView.Adapter<SeatAdapter.Holder> {
    public interface Listener { void onSeat(long id); }
    private final Listener listener;
    private final Set<Long> selected;
    private final List<Seat> seats = new ArrayList<>();
    private final int fieldLabel;
    public SeatAdapter(Set<Long> selected, Listener listener, int fieldLabel) {
        this.selected = selected;
        this.listener = listener;
        this.fieldLabel = fieldLabel;
    }
    public void setSeats(List<Seat> data) { seats.clear(); seats.addAll(data); notifyDataSetChanged(); }

    public void refreshSeat(long id) {
        for (int index = 0; index < seats.size(); index++) {
            if (seats.get(index).id == id) {
                notifyItemChanged(index + 1);
                return;
            }
        }
    }
    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (type == 0) {
            ItemSeatHeaderBinding header = ItemSeatHeaderBinding.inflate(inflater, parent, false);
            header.field.setText(fieldLabel);
            return new Holder(header.getRoot());
        }
        return new Holder(ItemSeatBinding.inflate(inflater, parent, false));
    }
    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        if (position == 0) return;
        Seat seat = seats.get(position - 1);
        boolean available = seat.bookingCode == null;
        boolean chosen = selected.contains(seat.id);
        android.content.Context c = holder.itemView.getContext();
        int state = !available ? R.string.unavailable : chosen ? R.string.selected : R.string.available;
        String label = UiText.seat(c, seat);
        holder.binding.seat.setText(c.getString(!available ? R.string.seat_blocked_label : chosen ? R.string.seat_chosen_label : R.string.seat_plain_label, label));
        holder.binding.seat.setContentDescription(c.getString(R.string.seat_state, label, c.getString(state)));
        holder.binding.seat.setBackgroundResource(!available ? R.drawable.seat_blocked : chosen ? R.drawable.seat_chosen : R.drawable.seat_open);
        holder.binding.seat.setTextColor(ContextCompat.getColor(c, chosen ? R.color.on_accent : available ? R.color.on_surface : R.color.disabled_text));
        holder.itemView.setSelected(chosen);
        holder.itemView.setEnabled(available);
        holder.itemView.setOnClickListener(v -> listener.onSeat(seat.id));
    }
    @Override public int getItemViewType(int position) { return position == 0 ? 0 : 1; }
    @Override public int getItemCount() { return seats.size() + 1; }
    static class Holder extends RecyclerView.ViewHolder {
        ItemSeatBinding binding;
        Holder(ItemSeatBinding binding) { super(binding.getRoot()); this.binding = binding; }
        Holder(android.view.View header) { super(header); }
    }
}
