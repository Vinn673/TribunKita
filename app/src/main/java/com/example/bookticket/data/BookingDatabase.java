package com.example.bookticket.data;

import androidx.room.Database;
import androidx.room.RoomDatabase;

@Database(entities = {Event.class, Section.class, Seat.class, Reservation.class, Ticket.class},
        version = 1, exportSchema = false)
public abstract class BookingDatabase extends RoomDatabase {
    public abstract BookingDao bookings();
}
