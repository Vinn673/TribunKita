package com.example.bookticket.data.chain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * One simulated shift at the stadium gate. Tickets and entries are sealed as blocks, and a scan
 * is judged only by what the chain says about the scanned code.
 */
public final class GateSimulation {
    public enum Verdict { VALID, UNKNOWN, USED, WRONG_EVENT, NOT_OWNER }

    /** The event this gate is open for. */
    public static final int EVENT = 3;
    private static final int OTHER_EVENT = 4;
    private static final String TICKET = "TICKET", ENTRY = "ENTRY";

    /** Someone in the queue: the name on their ID card and the QR content on their phone. */
    public static final class Visitor {
        public final String name;
        public final String code;

        private Visitor(String name, String code) {
            this.name = name;
            this.code = code;
        }
    }

    /** What the chain knows about a scanned code. */
    public static final class Record {
        public final long height;
        public final int eventId;
        public final int sectionId;
        public final int seat;
        public final String owner;
        /** Block that recorded the entry, or -1 when the ticket has not been used. */
        public final long entryHeight;

        private Record(Block block, String[] fields, long entryHeight) {
            height = block.height;
            eventId = Integer.parseInt(fields[1]);
            sectionId = Integer.parseInt(fields[2]);
            seat = Integer.parseInt(fields[3]);
            owner = fields[4];
            this.entryHeight = entryHeight;
        }
    }

    private final List<Block> chain = new ArrayList<>();
    private final List<Visitor> visitors = new ArrayList<>();
    private final Random random;

    public GateSimulation(Random random) {
        this.random = random;
        chain.add(TicketChain.genesis());
        List<String> names = new ArrayList<>(Arrays.asList("Budi", "Siti", "Rudi", "Dewi", "Agus", "Joko", "Tono"));
        Collections.shuffle(names, random);

        visitors.add(new Visitor(names.get(0), issue(names.get(0), EVENT)));
        visitors.add(new Visitor(names.get(1), issue(names.get(1), EVENT)));
        // A screenshot of a ticket that still belongs to someone else.
        visitors.add(new Visitor(names.get(2), issue(names.get(6), EVENT)));
        String used = issue(names.get(3), EVENT);
        seal(ENTRY, used, names.get(3));
        visitors.add(new Visitor(names.get(3), used));
        visitors.add(new Visitor(names.get(4), issue(names.get(4), OTHER_EVENT)));
        visitors.add(new Visitor(names.get(5), newCode()));
        Collections.shuffle(visitors, random);
    }

    public List<Visitor> visitors() {
        return visitors;
    }

    public List<Block> blocks() {
        return chain;
    }

    /** Looks a scanned code up in the chain, or returns null when no ticket was sealed for it. */
    public Record find(String code) {
        Block ticket = block(TICKET, code);
        if (ticket == null) return null;
        Block entry = block(ENTRY, code);
        return new Record(ticket, ticket.payload.split("\\|"), entry == null ? -1 : entry.height);
    }

    public Verdict check(String code, String nameOnId) {
        Record record = find(code);
        if (record == null) return Verdict.UNKNOWN;
        if (record.entryHeight >= 0) return Verdict.USED;
        if (record.eventId != EVENT) return Verdict.WRONG_EVENT;
        return record.owner.equals(nameOnId) ? Verdict.VALID : Verdict.NOT_OWNER;
    }

    /** Admits a visitor and seals the entry, so the same ticket cannot be used again. */
    public boolean admit(String code, String nameOnId) {
        if (check(code, nameOnId) != Verdict.VALID) return false;
        seal(ENTRY, code, nameOnId);
        return true;
    }

    private String issue(String owner, int eventId) {
        String code = newCode();
        seal(TICKET, code, eventId + "|" + (1 + random.nextInt(6)) + '|' + random.nextInt(24) + '|' + owner);
        return code;
    }

    private String newCode() {
        String code;
        do {
            code = String.format(java.util.Locale.ROOT, "TK-%06X", random.nextInt(0x1000000));
        } while (block(TICKET, code) != null);
        return code;
    }

    private Block block(String type, String code) {
        for (Block block : chain) {
            if (block.bookingCode.equals(code) && block.payload.startsWith(type + '|')) return block;
        }
        return null;
    }

    private void seal(String type, String code, String details) {
        Block last = chain.get(chain.size() - 1);
        chain.add(TicketChain.mine(last.height + 1, System.currentTimeMillis(), code,
                type + '|' + details, last.hash));
    }
}
