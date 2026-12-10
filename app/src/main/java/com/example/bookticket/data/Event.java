package com.example.bookticket.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.annotation.DrawableRes;

@Entity(tableName = "events")
public class Event {
    @PrimaryKey public int id;
    public long startsAt;
    public int basePrice;

    public Event(int id, long startsAt, int basePrice) {
        this.id = id;
        this.startsAt = startsAt;
        this.basePrice = basePrice;

    }
}
