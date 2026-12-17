package com.example.bookticket.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.bookticket.R;
import com.example.bookticket.data.Event;
import com.example.bookticket.databinding.ItemEventBinding;
import java.util.ArrayList;
import java.util.List;

public class EventAdapter extends RecyclerView.Adapter<EventAdapter.Holder> {
    public interface OnEventClick { void onClick(int id); }
    private final OnEventClick listener;
    private final List<Event> events = new ArrayList<>();
    public EventAdapter(OnEventClick listener) { this.listener = listener; }
    public void setEvents(List<Event> values) {
        events.clear(); events.addAll(values); notifyDataSetChanged();
    }
    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemEventBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }
    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        Event event = events.get(position);
        android.content.Context context = holder.itemView.getContext();
        holder.binding.poster.setImageResource(imageFor(event.id));
        holder.binding.title.setText(EventText.title(context, event.id));
        holder.binding.subtitle.setText(context.getString(R.string.event_info, EventText.date(event), context.getString(R.string.stadium_name)));
        holder.binding.price.setText(context.getString(R.string.price_from, EventText.price(context, event.basePrice)));
        holder.itemView.setOnClickListener(v -> listener.onClick(event.id));
    }
    @Override public int getItemCount() { return events.size(); }
    private static int imageFor(int eventId) {
        switch (eventId) {
            case 2: return R.drawable.concert;    // GBK Night Concert
            case 3: return R.drawable.football2;  // Garuda XI vs Pacific Mariners
            case 4: return R.drawable.concert2;   // Year End Music Festival
            default: return R.drawable.football;  // Jakarta Thunder vs Bandung Lions
        }
    }
    static class Holder extends RecyclerView.ViewHolder {
        final ItemEventBinding binding;
        Holder(ItemEventBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
