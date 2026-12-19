package com.example.bookticket.data.chain;

import java.util.ArrayList;
import java.util.List;

/**
 * Simulated anti-scalping rules. Purchases and resales are sealed as blocks, and every decision
 * is made by reading the chain back, so the chain is the only record of who owns a ticket.
 */
public final class AntiScalping {
    public enum Verdict { ACCEPTED, OVER_LIMIT, OVERPRICED, NOT_OWNER }

    /** Tickets one person may receive per event, whether bought or resold to them. */
    public static final int LIMIT = 2;
    private static final String BUY = "BUY";
    private static final String RESELL = "RESELL";
    private static final int TYPE = 0, TICKET = 1, EVENT = 2, OWNER = 3, PRICE = 4;

    public static final class Result {
        public final Verdict verdict;
        /** The sealed block, or null when the request was rejected. */
        public final Block block;
        public final String ticketId;

        private Result(Verdict verdict, Block block, String ticketId) {
            this.verdict = verdict;
            this.block = block;
            this.ticketId = ticketId;
        }
    }

    private final List<Block> chain = new ArrayList<>();

    public AntiScalping() {
        chain.add(TicketChain.genesis());
    }

    public List<Block> blocks() {
        return chain;
    }

    public Result buy(String person, int eventId, int price) {
        if (received(person, eventId) >= LIMIT) return rejected(Verdict.OVER_LIMIT, null);
        return seal(BUY, "T" + chain.size(), eventId, person, price);
    }

    public Result resell(String ticketId, String seller, String buyer, int price) {
        String[] origin = find(ticketId, true);
        if (origin == null || !seller.equals(ownerOf(ticketId))) {
            return rejected(Verdict.NOT_OWNER, ticketId);
        }
        if (price > Integer.parseInt(origin[PRICE])) return rejected(Verdict.OVERPRICED, ticketId);
        int eventId = Integer.parseInt(origin[EVENT]);
        if (received(buyer, eventId) >= LIMIT) return rejected(Verdict.OVER_LIMIT, ticketId);
        return seal(RESELL, ticketId, eventId, buyer, price);
    }

    /** The gate check: only the owner recorded in the chain may enter. */
    public Verdict enter(String ticketId, String person) {
        return person.equals(ownerOf(ticketId)) ? Verdict.ACCEPTED : Verdict.NOT_OWNER;
    }

    public String ownerOf(String ticketId) {
        String[] latest = find(ticketId, false);
        return latest == null ? null : latest[OWNER];
    }

    /** Counts tickets ever received, so selling one does not free up another purchase. */
    private int received(String person, int eventId) {
        int count = 0;
        for (Block block : chain.subList(1, chain.size())) {
            String[] fields = block.payload.split("\\|");
            if (fields[OWNER].equals(person) && Integer.parseInt(fields[EVENT]) == eventId) count++;
        }
        return count;
    }

    private String[] find(String ticketId, boolean purchase) {
        String[] found = null;
        for (Block block : chain.subList(1, chain.size())) {
            String[] fields = block.payload.split("\\|");
            if (fields[TICKET].equals(ticketId) && (!purchase || fields[TYPE].equals(BUY))) found = fields;
        }
        return found;
    }

    private Result seal(String type, String ticketId, int eventId, String owner, int price) {
        Block last = chain.get(chain.size() - 1);
        String payload = type + '|' + ticketId + '|' + eventId + '|' + owner + '|' + price;
        Block block = TicketChain.mine(last.height + 1, System.currentTimeMillis(),
                type + '-' + (last.height + 1), payload, last.hash);
        chain.add(block);
        return new Result(Verdict.ACCEPTED, block, ticketId);
    }

    private static Result rejected(Verdict verdict, String ticketId) {
        return new Result(verdict, null, ticketId);
    }
}
