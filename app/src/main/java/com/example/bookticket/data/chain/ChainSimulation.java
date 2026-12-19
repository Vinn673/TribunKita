package com.example.bookticket.data.chain;

import com.example.bookticket.data.Ticket;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * In-memory playground built on the real {@link TicketChain} rules. It never reads or writes
 * the booking database or the ticket ledger.
 */
public final class ChainSimulation {
    public enum State { VALID, BAD_HASH, BROKEN_LINK, AFTER_BROKEN, MISMATCH }

    public static final int SEATS = 36;
    private static final int[] BASE_PRICES = {175000, 280000, 145000, 240000};
    private static final int[] SURCHARGES = {0, 50000, 0, 85000, 125000, 200000};
    private static final int TOTAL_FIELD = 4;

    private final List<Block> chain = new ArrayList<>();
    private final Map<String, Ticket> tickets = new HashMap<>();

    public ChainSimulation() {
        reset();
    }

    /** Starts over with a genesis block and three sample tickets. */
    public void reset() {
        chain.clear();
        tickets.clear();
        chain.add(TicketChain.genesis());
        buy(1, 1, 0);
        buy(2, 5, 8);
        buy(3, 4, 15);
    }

    public List<Block> blocks() {
        return chain;
    }

    public Ticket ticket(Block block) {
        return tickets.get(block.bookingCode);
    }

    /** Mines a new block for the seat, or returns null when the seat is already sold. */
    public Block buy(int eventId, int sectionId, int seat) {
        if (isSold(eventId, sectionId, seat)) return null;
        String code = "SIM-" + UUID.randomUUID().toString().replace("-", "")
                .substring(0, 12).toUpperCase(Locale.ROOT);
        long now = System.currentTimeMillis();
        Ticket ticket = new Ticket(code, eventId, sectionId, String.valueOf(seat),
                BASE_PRICES[eventId - 1] + SURCHARGES[sectionId - 1], now);
        Block block = TicketChain.next(chain.get(chain.size() - 1), ticket, now);
        tickets.put(code, ticket);
        chain.add(block);
        return block;
    }

    public boolean isSold(int eventId, int sectionId, int seat) {
        for (Ticket ticket : tickets.values()) {
            if (ticket.eventId == eventId && ticket.sectionId == sectionId
                    && ticket.seatIds.equals(String.valueOf(seat))) return true;
        }
        return false;
    }

    /** The total currently written in the block, which a forger may have changed. */
    public static int total(Block block) {
        return Integer.parseInt(block.payload.split("\\|")[TOTAL_FIELD]);
    }

    /** Edits the block's content without mining it again. */
    public void forgeTotal(int height, int total) {
        Block block = chain.get(height);
        String[] fields = block.payload.split("\\|");
        fields[TOTAL_FIELD] = String.valueOf(total);
        StringBuilder payload = new StringBuilder(fields[0]);
        for (int i = 1; i < fields.length; i++) payload.append('|').append(fields[i]);
        block.payload = payload.toString();
    }

    public void remine(int height) {
        Block old = chain.get(height);
        chain.set(height, TicketChain.mine(old.height, old.timestamp, old.bookingCode, old.payload,
                chain.get(height - 1).hash));
    }

    public void remineAll() {
        for (int height = 1; height < chain.size(); height++) remine(height);
    }

    public State[] states() {
        long broken = TicketChain.firstInvalid(chain);
        State[] states = new State[chain.size()];
        for (int i = 0; i < states.length; i++) {
            Block block = chain.get(i);
            Ticket ticket = ticket(block);
            if (broken >= 0 && i > broken) {
                states[i] = State.AFTER_BROKEN;
            } else if (i == broken) {
                states[i] = block.hash.equals(TicketChain.hash(block))
                        ? State.BROKEN_LINK : State.BAD_HASH;
            } else if (ticket != null && !block.payload.equals(TicketChain.payload(ticket))) {
                states[i] = State.MISMATCH;
            } else {
                states[i] = State.VALID;
            }
        }
        return states;
    }
}
