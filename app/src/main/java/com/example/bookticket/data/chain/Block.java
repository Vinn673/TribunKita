package com.example.bookticket.data.chain;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** One block of the ticket ledger. Each issued ticket is sealed into exactly one block. */
@Entity(tableName = "blocks", indices = @Index(value = "bookingCode", unique = true))
public class Block {
    @PrimaryKey public long height;
    public long timestamp;
    @NonNull public String bookingCode;
    @NonNull public String payload;
    @NonNull public String previousHash;
    public long nonce;
    @NonNull public String hash;

    public Block(long height, long timestamp, @NonNull String bookingCode, @NonNull String payload,
                 @NonNull String previousHash, long nonce, @NonNull String hash) {
        this.height = height;
        this.timestamp = timestamp;
        this.bookingCode = bookingCode;
        this.payload = payload;
        this.previousHash = previousHash;
        this.nonce = nonce;
        this.hash = hash;
    }
}
