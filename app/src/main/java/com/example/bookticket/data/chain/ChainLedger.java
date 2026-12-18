package com.example.bookticket.data.chain;

import android.content.Context;

import androidx.room.Room;

import com.example.bookticket.data.Ticket;

import java.util.List;

/** Stores ticket blocks in {@code tribunchain.db} and verifies them. */
public final class ChainLedger {
    private static ChainLedger instance;

    private final ChainDatabase database;
    private final ChainDao dao;

    public static synchronized ChainLedger get(Context context) {
        if (instance == null) {
            instance = new ChainLedger(Room.databaseBuilder(context.getApplicationContext(),
                    ChainDatabase.class, "tribunchain.db").build());
        }
        return instance;
    }

    public ChainLedger(ChainDatabase database) {
        this.database = database;
        this.dao = database.chain();
    }

    /** Records {@code ticket} as a new mined block; a no-op if it is already recorded. */
    public Block seal(Ticket ticket) {
        return database.runInTransaction(() -> {
            Block existing = dao.block(ticket.bookingCode);
            if (existing != null) return existing;
            Block last = dao.last();
            if (last == null) {
                last = TicketChain.genesis();
                dao.insert(last);
            }
            Block block = TicketChain.next(last, ticket, System.currentTimeMillis());
            dao.insert(block);
            return block;
        });
    }

    /** Verifies the chain up to the ticket's block and that the block matches the ticket. */
    public ChainStatus status(Ticket ticket) {
        return database.runInTransaction(() -> {
            List<Block> chain = dao.blocks();
            Block block = dao.block(ticket.bookingCode);
            if (block == null) {
                return new ChainStatus(ChainStatus.State.NOT_RECORDED, null, chain.size());
            }
            long broken = TicketChain.firstInvalid(chain);
            boolean intact = (broken == -1 || broken > block.height)
                    && block.payload.equals(TicketChain.payload(ticket));
            return new ChainStatus(intact ? ChainStatus.State.VERIFIED : ChainStatus.State.TAMPERED,
                    block, chain.size());
        });
    }

    /** Seals a paid ticket the first time it is shown, then verifies it. */
    public ChainStatus sealAndVerify(Ticket ticket, boolean paid) {
        try {
            if (paid) seal(ticket);
            return status(ticket);
        } catch (RuntimeException ledgerFailure) {
            return null; // The ticket itself must still show if the ledger is unavailable.
        }
    }
}
