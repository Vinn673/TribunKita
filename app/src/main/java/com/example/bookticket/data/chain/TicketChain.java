package com.example.bookticket.data.chain;

import com.example.bookticket.data.Ticket;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

/**
 * Pure blockchain logic for TribunKita tickets: SHA-256 hashing, a light proof-of-work and
 * full-chain verification. It has no Android dependencies so it can be unit tested on the JVM.
 */
public final class TicketChain {
    /** Number of leading hex zeros a block hash must have (proof-of-work). */
    public static final int DIFFICULTY = 3;
    public static final String GENESIS_CODE = "GENESIS";
    public static final String ZERO_HASH = repeat('0', 64);
    private static final String TARGET = repeat('0', DIFFICULTY);

    private TicketChain() {}

    /** Canonical, order-stable description of a ticket; this is what the block seals. */
    public static String payload(Ticket ticket) {
        return ticket.bookingCode + '|' + ticket.eventId + '|' + ticket.sectionId + '|'
                + ticket.seatIds + '|' + ticket.total + '|' + ticket.issuedAt;
    }

    public static Block genesis() {
        return mine(0, 0L, GENESIS_CODE, "TribunKita genesis", ZERO_HASH);
    }

    /** Mines the block that follows {@code previous} and seals {@code ticket} into it. */
    public static Block next(Block previous, Ticket ticket, long now) {
        return mine(previous.height + 1, now, ticket.bookingCode, payload(ticket), previous.hash);
    }

    static Block mine(long height, long timestamp, String code, String payload, String previousHash) {
        long nonce = 0;
        String hash;
        do {
            hash = hash(height, timestamp, code, payload, previousHash, nonce++);
        } while (!hash.startsWith(TARGET));
        return new Block(height, timestamp, code, payload, previousHash, nonce - 1, hash);
    }

    public static String hash(Block block) {
        return hash(block.height, block.timestamp, block.bookingCode, block.payload,
                block.previousHash, block.nonce);
    }

    static String hash(long height, long timestamp, String code, String payload,
                       String previousHash, long nonce) {
        return sha256(height + ":" + timestamp + ":" + code + ":" + payload + ":"
                + previousHash + ":" + nonce);
    }

    /**
     * Checks every block in height order: hash recomputes, proof-of-work holds and the link to
     * the previous block is intact.
     *
     * @return the height of the first broken block, or -1 when the whole chain is valid.
     */
    public static long firstInvalid(List<Block> chain) {
        String previousHash = ZERO_HASH;
        long expectedHeight = 0;
        for (Block block : chain) {
            if (block.height != expectedHeight
                    || !block.previousHash.equals(previousHash)
                    || !block.hash.startsWith(TARGET)
                    || !block.hash.equals(hash(block))) {
                return block.height;
            }
            previousHash = block.hash;
            expectedHeight++;
        }
        return -1;
    }

    public static String sha256(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(Character.forDigit((b >> 4) & 0xF, 16))
                        .append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static String repeat(char c, int count) {
        StringBuilder out = new StringBuilder(count);
        for (int i = 0; i < count; i++) out.append(c);
        return out.toString();
    }
}
