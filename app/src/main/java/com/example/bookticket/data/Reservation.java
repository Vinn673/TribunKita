package com.example.bookticket.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "reservations", indices = @Index(value = {"status", "expiresAt"}))
public class Reservation {
    public static final String HELD = "HELD";
    public static final String EXPIRED = "EXPIRED";
    public static final String COMPLETE = "COMPLETE";

    @PrimaryKey @NonNull public String code;
    public int eventId;
    public int sectionId;
    @NonNull public String seatIds;
    @NonNull public String status;
    public long expiresAt;
    public int total;

    public Reservation(@NonNull String code, int eventId, int sectionId, @NonNull String seatIds,
                       @NonNull String status, long expiresAt, int total) {
        this.code = code;
        this.eventId = eventId;
        this.sectionId = sectionId;
        this.seatIds = seatIds;
        this.status = status;
        this.expiresAt = expiresAt;
        this.total = total;
    }
}
