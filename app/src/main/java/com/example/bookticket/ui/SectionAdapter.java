package com.example.bookticket.ui;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.bookticket.R;
import com.example.bookticket.data.SectionAvailability;
import com.example.bookticket.databinding.ItemSectionBinding;
import java.util.ArrayList;
import java.util.List;

public class SectionAdapter extends RecyclerView.Adapter<SectionAdapter.Holder> {
    public interface Listener { void onSection(int id); }
    private final Listener listener;
    private final List<SectionAvailability> sections = new ArrayList<>();
    private static final int[] CATEGORY_COLORS = {
            R.color.category_north, R.color.category_east, R.color.category_south,
            R.color.category_west, R.color.category_vip, R.color.category_vvip
    };
    public SectionAdapter(Listener listener) { this.listener = listener; }
    public void setSections(List<SectionAvailability> values) { sections.clear(); sections.addAll(values); notifyDataSetChanged(); }
    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) { return new Holder(ItemSectionBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false)); }
    @Override public void onBindViewHolder(@NonNull Holder h, int position) {
        SectionAvailability section = sections.get(position);
        android.content.Context context = h.itemView.getContext();
        h.binding.name.setText(UiText.section(context, section.sectionId));
        h.binding.availability.setText(context.getString(R.string.section_availability,
                EventText.price(context, section.price), section.remaining, section.total));
        h.binding.categoryDot.setBackgroundTintList(ContextCompat.getColorStateList(
                context, CATEGORY_COLORS[section.sectionId - 1]));
        h.itemView.setOnClickListener(v -> listener.onSection(section.sectionId));
    }
    @Override public int getItemCount() { return sections.size(); }
    static class Holder extends RecyclerView.ViewHolder {
        ItemSectionBinding binding;
        Holder(ItemSectionBinding binding) { super(binding.getRoot()); this.binding = binding; }
    }
}
