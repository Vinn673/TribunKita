package com.example.bookticket.data.chain;

/** Result of checking one ticket against the ledger. */
public final class ChainStatus {
    public enum State { VERIFIED, NOT_RECORDED, TAMPERED }

    public final State state;
    /** The ticket's block, or null when it was never recorded. */
    public final Block block;
    /** Total number of blocks in the chain, genesis included. */
    public final int chainLength;

    public ChainStatus(State state, Block block, int chainLength) {
        this.state = state;
        this.block = block;
        this.chainLength = chainLength;
    }
}
