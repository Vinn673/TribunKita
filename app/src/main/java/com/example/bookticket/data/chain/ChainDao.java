package com.example.bookticket.data.chain;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ChainDao {
    @Insert void insert(Block block);

    @Query("SELECT * FROM blocks ORDER BY height") List<Block> blocks();
    @Query("SELECT * FROM blocks ORDER BY height DESC LIMIT 1") Block last();
    @Query("SELECT * FROM blocks WHERE bookingCode = :code") Block block(String code);
}
