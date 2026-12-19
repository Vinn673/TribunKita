package com.example.bookticket.ui;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.bookticket.R;
import com.example.bookticket.data.chain.GateSimulation;
import com.example.bookticket.databinding.ActivityGateSimulationBinding;

import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Puts the user in the gate keeper's place: scan a ticket, compare it with the ID, then decide. */
public class GateSimulationActivity extends AppCompatActivity {
    private static final int SCAN_MILLIS = 900;

    /** Survives rotation. Everything but {@code busy} is only touched by the worker while busy. */
    public static class Model extends ViewModel {
        private final ExecutorService worker = Executors.newSingleThreadExecutor();
        private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
        private GateSimulation gate;
        private Bitmap qr;
        private int index, score;
        /** Text read from the QR code, or null before the scan. */
        private String scanned;
        /** The guard's choice, or null while undecided. */
        private Boolean allowed;
        /** The right answer, fixed before the entry is sealed. */
        private GateSimulation.Verdict verdict;

        public Model() { start(); }

        private void run(Runnable change) {
            if (Boolean.TRUE.equals(busy.getValue())) return;
            busy.setValue(true);
            worker.execute(() -> {
                change.run();
                busy.postValue(false);
            });
        }

        private void start() {
            run(() -> {
                gate = new GateSimulation(new Random());
                score = 0;
                show(0);
            });
        }

        private void next() { run(() -> show(index + 1)); }

        private void scan() { run(() -> scanned = QrImage.read(qr)); }

        private void decide(boolean allow) {
            run(() -> {
                GateSimulation.Visitor visitor = visitor();
                verdict = gate.check(scanned, visitor.name);
                allowed = allow;
                if (allow) gate.admit(scanned, visitor.name);
                if (correct()) score++;
            });
        }

        private void show(int position) {
            index = position;
            scanned = null;
            allowed = null;
            verdict = null;
            if (!finished()) qr = QrImage.create(visitor().code);
        }

        private GateSimulation.Visitor visitor() { return gate.visitors().get(index); }
        private boolean finished() { return index >= gate.visitors().size(); }
        private boolean correct() { return allowed == (verdict == GateSimulation.Verdict.VALID); }

        @Override protected void onCleared() { worker.shutdown(); }
    }

    private ActivityGateSimulationBinding binding;
    private Model model;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivityGateSimulationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.toolbar.setNavigationIcon(R.drawable.ic_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        binding.intro.setText(getString(R.string.gate_intro, EventText.title(this, GateSimulation.EVENT)));
        model = new ViewModelProvider(this).get(Model.class);

        binding.scan.setOnClickListener(v -> animateScan());
        binding.allow.setOnClickListener(v -> model.decide(true));
        binding.deny.setOnClickListener(v -> model.decide(false));
        binding.next.setOnClickListener(v -> {
            if (model.finished()) model.start(); else model.next();
        });
        model.busy.observe(this, this::render);
    }

    @Override protected void onDestroy() {
        binding.scanLine.animate().cancel();
        super.onDestroy();
    }

    private void animateScan() {
        binding.scan.setEnabled(false);
        binding.scan.setText(R.string.gate_scanning);
        binding.scanLine.setTranslationY(0);
        binding.scanLine.setVisibility(View.VISIBLE);
        binding.scanLine.animate().setDuration(SCAN_MILLIS)
                .translationY(binding.qrFrame.getHeight() - binding.scanLine.getHeight())
                .withEndAction(() -> {
                    binding.scanLine.setVisibility(View.INVISIBLE);
                    model.scan();
                });
    }

    private void render(boolean busy) {
        for (View button : new View[]{binding.scan, binding.allow, binding.deny, binding.next}) {
            button.setEnabled(!busy);
        }
        if (busy) return;
        int total = model.gate.visitors().size();
        boolean finished = model.finished();
        boolean scanned = model.scanned != null;
        boolean decided = model.allowed != null;

        show(binding.visitorPanel, !finished);
        show(binding.scan, !finished && !scanned);
        show(binding.result, scanned);
        show(binding.decision, scanned && !decided);
        show(binding.feedback, decided || finished);
        show(binding.next, decided || finished);
        if (finished) {
            binding.progress.setText(R.string.gate_finished);
            color(binding.feedback, model.score == total);
            binding.feedback.setText(getString(R.string.gate_score, model.score, total));
            binding.next.setText(R.string.gate_restart);
            return;
        }
        binding.progress.setText(getString(R.string.gate_progress, model.index + 1, total, model.score));
        binding.visitor.setText(getString(R.string.gate_id_name, model.visitor().name));
        binding.qr.setImageBitmap(model.qr);
        binding.scan.setText(R.string.gate_scan);
        if (scanned) binding.result.setText(scanResult());
        if (decided) {
            color(binding.feedback, model.correct());
            binding.feedback.setText(getString(model.correct() ? R.string.gate_right : R.string.gate_wrong, reason()));
            binding.next.setText(model.index + 1 < total ? R.string.gate_next : R.string.gate_see_score);
        }
    }

    private String scanResult() {
        GateSimulation.Record record = model.gate.find(model.scanned);
        if (record == null) return getString(R.string.gate_not_found, model.scanned);
        // After a correct admission the entry belongs to this visitor, so keep showing it as unused.
        boolean usedBefore = record.entryHeight >= 0 && model.verdict != GateSimulation.Verdict.VALID;
        String status = usedBefore ? getString(R.string.gate_used, record.entryHeight) : getString(R.string.gate_unused);
        return getString(R.string.gate_record, model.scanned, record.height, record.owner,
                EventText.title(this, record.eventId), UiText.section(this, record.sectionId),
                String.valueOf((char) ('A' + record.seat / 6)) + (record.seat % 6 + 1), status);
    }

    private String reason() {
        GateSimulation.Record record = model.gate.find(model.scanned);
        switch (model.verdict) {
            case UNKNOWN: return getString(R.string.gate_why_unknown);
            case USED: return getString(R.string.gate_why_used, record.entryHeight);
            case WRONG_EVENT: return getString(R.string.gate_why_event, EventText.title(this, record.eventId));
            case NOT_OWNER: return getString(R.string.gate_why_owner, record.owner, model.visitor().name);
            default: return model.allowed ? getString(R.string.gate_why_valid, record.entryHeight)
                    : getString(R.string.gate_why_valid_denied);
        }
    }

    private void color(TextView view, boolean good) {
        view.setTextColor(ContextCompat.getColor(this, good ? R.color.highlight : R.color.urgent));
    }

    private static void show(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }
}
