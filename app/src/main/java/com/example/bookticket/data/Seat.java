package com.example.bookticket.data;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "seats", indices = {
        @Index(value = {"eventId", "sectionId", "rowNumber", "seatNumber"}, unique = true),
        @Index("bookingCode")
})
public class Seat {
    @PrimaryKey public long id;
    public int eventId;
    public int sectionId;
    public int rowNumber;
    public int seatNumber;
    public String bookingCode;

    public Seat(long id, int eventId, int sectionId, int rowNumber, int seatNumber, String bookingCode) {
        this.id = id;
        this.eventId = eventId;
        this.sectionId = sectionId;
        this.rowNumber = rowNumber;
        this.seatNumber = seatNumber;
        this.bookingCode = bookingCode;
    }
}
