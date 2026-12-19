package com.example.bookticket.ui;

import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.bookticket.R;
import com.example.bookticket.data.chain.AntiScalping;
import com.example.bookticket.databinding.PanelAntiScalpingBinding;

/** Plays ready-made scalping scenarios. Each one starts from a fresh simulated chain. */
final class AntiScalpingPanel {
    private static final int EVENT = 1, PRICE = 175000, MARKUP = 3, ATTEMPTS = 5;
    private final AppCompatActivity activity;
    private final PanelAntiScalpingBinding binding;
    private final String scalper, fan;

    private interface Scenario { void play(AntiScalping market, StringBuilder log); }

    private AntiScalpingPanel(AppCompatActivity activity, PanelAntiScalpingBinding binding) {
        this.activity = activity;
        this.binding = binding;
        scalper = activity.getString(R.string.scalp_scalper);
        fan = activity.getString(R.string.scalp_fan);
    }

    static void bind(AppCompatActivity activity, PanelAntiScalpingBinding binding) {
        AntiScalpingPanel panel = new AntiScalpingPanel(activity, binding);
        binding.scalpRules.setText(activity.getString(R.string.scalp_rules, AntiScalping.LIMIT));
        panel.on(binding.scalpHoard, panel::hoard);
        panel.on(binding.scalpMarkup, panel::markup);
        panel.on(binding.scalpGate, panel::gate);
        panel.on(binding.scalpFair, panel::fairResale);
    }

    private void on(View button, Scenario scenario) {
        button.setOnClickListener(v -> {
            setEnabled(false);
            binding.scalpResult.setText(R.string.scalp_working);
            new Thread(() -> {
                AntiScalping market = new AntiScalping();
                StringBuilder log = new StringBuilder();
                scenario.play(market, log);
                log.append(activity.getString(R.string.scalp_summary, market.blocks().size() - 1));
                activity.runOnUiThread(() -> {
                    binding.scalpResult.setText(log);
                    setEnabled(true);
                });
            }).start();
        });
    }

    private void setEnabled(boolean enabled) {
        binding.scalpHoard.setEnabled(enabled);
        binding.scalpMarkup.setEnabled(enabled);
        binding.scalpGate.setEnabled(enabled);
        binding.scalpFair.setEnabled(enabled);
    }

    private void hoard(AntiScalping market, StringBuilder log) {
        for (int i = 1; i <= ATTEMPTS; i++) {
            add(log, market.buy(scalper, EVENT, PRICE), activity.getString(R.string.scalp_buy_nth, scalper, i));
        }
    }

    private void markup(AntiScalping market, StringBuilder log) {
        resell(market, log, PRICE * MARKUP);
    }

    private void gate(AntiScalping market, StringBuilder log) {
        String ticket = buy(market, log);
        log.append(activity.getString(R.string.scalp_screenshot, scalper, fan)).append('\n');
        enter(market, log, ticket, fan);
    }

    private void fairResale(AntiScalping market, StringBuilder log) {
        String ticket = resell(market, log, PRICE);
        enter(market, log, ticket, scalper);
        enter(market, log, ticket, fan);
    }

    private String buy(AntiScalping market, StringBuilder log) {
        AntiScalping.Result bought = market.buy(scalper, EVENT, PRICE);
        add(log, bought, activity.getString(R.string.scalp_buy, scalper, EventText.price(activity, PRICE)));
        return bought.ticketId;
    }

    private String resell(AntiScalping market, StringBuilder log, int price) {
        String ticket = buy(market, log);
        add(log, market.resell(ticket, scalper, fan, price),
                activity.getString(R.string.scalp_resell, scalper, fan, EventText.price(activity, price)));
        return ticket;
    }

    private void enter(AntiScalping market, StringBuilder log, String ticket, String person) {
        boolean allowed = market.enter(ticket, person) == AntiScalping.Verdict.ACCEPTED;
        log.append(activity.getString(allowed ? R.string.scalp_enter_ok : R.string.scalp_enter_no,
                person, market.ownerOf(ticket))).append('\n');
    }

    private void add(StringBuilder log, AntiScalping.Result result, String action) {
        if (result.verdict == AntiScalping.Verdict.ACCEPTED) {
            log.append(activity.getString(R.string.scalp_ok, action, result.block.height));
        } else {
            log.append(activity.getString(R.string.scalp_rejected, action, reason(result.verdict)));
        }
        log.append('\n');
    }

    private String reason(AntiScalping.Verdict verdict) {
        switch (verdict) {
            case OVER_LIMIT: return activity.getString(R.string.scalp_over_limit, AntiScalping.LIMIT);
            case OVERPRICED: return activity.getString(R.string.scalp_overpriced, EventText.price(activity, PRICE));
            default: return activity.getString(R.string.scalp_not_owner);
        }
    }
}
