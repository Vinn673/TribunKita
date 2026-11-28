package com.example.bookticket.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "tickets", indices = @Index("issuedAt"))
public class Ticket {
    @PrimaryKey @NonNull public String bookingCode;
    public int eventId;
    public int sectionId;
    @NonNull public String seatIds;
    public int total;
    public long issuedAt;

    public Ticket(@NonNull String bookingCode, int eventId, int sectionId, @NonNull String seatIds,
                  int total, long issuedAt) {
        this.bookingCode = bookingCode;
        this.eventId = eventId;
        this.sectionId = sectionId;
        this.seatIds = seatIds;
        this.total = total;
        this.issuedAt = issuedAt;
    }
}
