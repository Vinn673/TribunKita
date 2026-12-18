package com.example.bookticket.data.chain;

import androidx.room.Database;
import androidx.room.RoomDatabase;

/** Separate database file for the ledger, so the booking database stays unchanged. */
@Database(entities = {Block.class}, version = 1, exportSchema = false)
public abstract class ChainDatabase extends RoomDatabase {
    public abstract ChainDao chain();
}
