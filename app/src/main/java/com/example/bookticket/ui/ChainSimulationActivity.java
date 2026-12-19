package com.example.bookticket.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.bookticket.R;
import com.example.bookticket.data.Ticket;
import com.example.bookticket.data.chain.Block;
import com.example.bookticket.data.chain.ChainSimulation;
import com.example.bookticket.databinding.ActivityChainSimulationBinding;
import com.example.bookticket.databinding.ItemChainBlockBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Native playground for buying, forging and re-mining simulated ticket blocks. */
public class ChainSimulationActivity extends AppCompatActivity {
    /** Survives rotation. The chain is only touched by the worker while {@code busy} is true. */
    public static class Model extends ViewModel {
        private final ExecutorService worker = Executors.newSingleThreadExecutor();
        private final MutableLiveData<Boolean> busy = new MutableLiveData<>(true);
        private ChainSimulation simulation;
        private Block mined;

        public Model() {
            worker.execute(() -> {
                simulation = new ChainSimulation();
                busy.postValue(false);
            });
        }

        private void run(Runnable change) {
            if (Boolean.TRUE.equals(busy.getValue())) return;
            busy.setValue(true);
            worker.execute(() -> {
                mined = null;
                change.run();
                busy.postValue(false);
            });
        }

        @Override protected void onCleared() { worker.shutdown(); }
    }

    private ActivityChainSimulationBinding binding;
    private Model model;
    private final List<Integer> openSeats = new ArrayList<>();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivityChainSimulationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.toolbar.setNavigationIcon(R.drawable.ic_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        model = new ViewModelProvider(this).get(Model.class);
        AntiScalpingPanel.bind(this, binding.antiScalping);

        List<String> events = new ArrayList<>();
        for (int id = 1; id <= 4; id++) events.add(EventText.title(this, id));
        List<String> sections = new ArrayList<>();
        for (int id = 1; id <= 6; id++) sections.add(UiText.section(this, id));
        fill(binding.event, events);
        fill(binding.section, sections);
        AdapterView.OnItemSelectedListener refresh = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (Boolean.FALSE.equals(model.busy.getValue())) showSeats();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        };
        binding.event.setOnItemSelectedListener(refresh);
        binding.section.setOnItemSelectedListener(refresh);

        binding.buy.setOnClickListener(v -> {
            int seat = binding.seat.getSelectedItemPosition();
            if (seat < 0 || seat >= openSeats.size()) return;
            int event = eventId();
            int section = sectionId();
            int number = openSeats.get(seat);
            model.run(() -> model.mined = model.simulation.buy(event, section, number));
        });
        binding.remineAll.setOnClickListener(v -> model.run(() -> model.simulation.remineAll()));
        binding.reset.setOnClickListener(v -> model.run(() -> model.simulation.reset()));
        model.busy.observe(this, this::render);
    }

    private int eventId() { return binding.event.getSelectedItemPosition() + 1; }
    private int sectionId() { return binding.section.getSelectedItemPosition() + 1; }

    private void fill(Spinner spinner, List<String> labels) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private static String seatName(int seat) {
        return String.valueOf((char) ('A' + seat / 6)) + (seat % 6 + 1);
    }

    private void showSeats() {
        openSeats.clear();
        List<String> labels = new ArrayList<>();
        for (int seat = 0; seat < ChainSimulation.SEATS; seat++) {
            if (model.simulation.isSold(eventId(), sectionId(), seat)) continue;
            openSeats.add(seat);
            labels.add(seatName(seat));
        }
        fill(binding.seat, labels);
    }

    private void render(boolean busy) {
        binding.buy.setEnabled(!busy);
        binding.remineAll.setEnabled(!busy);
        binding.reset.setEnabled(!busy);
        if (busy) {
            binding.verdict.setText(R.string.sim_mining);
            binding.verdict.setTextColor(ContextCompat.getColor(this, R.color.muted));
            return;
        }
        showSeats();
        List<Block> blocks = model.simulation.blocks();
        ChainSimulation.State[] states = model.simulation.states();
        int problems = 0;
        binding.blocks.removeAllViews();
        for (int i = 0; i < states.length; i++) {
            if (states[i] != ChainSimulation.State.VALID) problems++;
            addBlock(blocks.get(i), states[i]);
        }
        binding.verdict.setText(problems == 0 ? getString(R.string.sim_all_valid, states.length)
                : getString(R.string.sim_problems, problems, states.length));
        binding.verdict.setTextColor(ContextCompat.getColor(this,
                problems == 0 ? R.color.highlight : R.color.urgent));
        binding.buy.setEnabled(problems == 0 && !openSeats.isEmpty());
        binding.remineAll.setEnabled(problems > 0);
        binding.mined.setVisibility(model.mined == null ? View.GONE : View.VISIBLE);
        if (model.mined != null) {
            binding.mined.setText(getString(R.string.sim_mined, model.mined.height,
                    model.mined.nonce + 1, model.mined.hash));
        }
    }

    private void addBlock(Block block, ChainSimulation.State state) {
        ItemChainBlockBinding item = ItemChainBlockBinding.inflate(getLayoutInflater(), binding.blocks, false);
        int height = (int) block.height;
        Ticket ticket = model.simulation.ticket(block);
        item.title.setText(getString(R.string.sim_block, block.height));
        item.state.setText(label(state, ticket == null));
        int color = ContextCompat.getColor(this, state == ChainSimulation.State.VALID ? R.color.highlight
                : state == ChainSimulation.State.AFTER_BROKEN ? R.color.muted : R.color.urgent);
        item.state.setTextColor(color);
        item.getRoot().setStrokeColor(color);
        item.hash.setText(getString(R.string.sim_hashes, block.previousHash, block.nonce, block.hash));
        if (ticket != null) {
            item.ticket.setVisibility(View.VISIBLE);
            item.ticket.setText(getString(R.string.sim_ticket, EventText.title(this, ticket.eventId),
                    UiText.section(this, ticket.sectionId), seatName(Integer.parseInt(ticket.seatIds)),
                    EventText.price(this, ChainSimulation.total(block))));
            if (ChainSimulation.total(block) == ticket.total) {
                item.forge.setVisibility(View.VISIBLE);
                item.forge.setOnClickListener(v -> model.run(() -> model.simulation.forgeTotal(height, 1)));
            }
            if (state == ChainSimulation.State.BAD_HASH || state == ChainSimulation.State.BROKEN_LINK) {
                item.remine.setVisibility(View.VISIBLE);
                item.remine.setOnClickListener(v -> model.run(() -> model.simulation.remine(height)));
            }
        }
        binding.blocks.addView(item.getRoot());
    }

    private static int label(ChainSimulation.State state, boolean genesis) {
        switch (state) {
            case BAD_HASH: return R.string.sim_bad_hash;
            case BROKEN_LINK: return R.string.sim_broken_link;
            case AFTER_BROKEN: return R.string.sim_after_broken;
            case MISMATCH: return R.string.sim_mismatch;
            default: return genesis ? R.string.sim_genesis : R.string.sim_valid;
        }
    }
}
