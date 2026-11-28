package com.example.bookticket.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "sections")
public class Section {
    @PrimaryKey public int id;
    public int surcharge;

    public Section(int id, int surcharge) {
        this.id = id;
        this.surcharge = surcharge;
    }
}
