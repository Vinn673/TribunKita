package com.example.bookticket.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface BookingDao {
    @Insert void insertEvents(List<Event> events);
    @Insert void insertSections(List<Section> sections);
    @Insert void insertSeats(List<Seat> seats);
    @Insert void insertReservation(Reservation reservation);
    @Insert void insertTicket(Ticket ticket);

    @Query("SELECT * FROM events ORDER BY startsAt") List<Event> events();
    @Query("SELECT * FROM events WHERE id = :id") Event event(int id);
    @Query("SELECT * FROM sections ORDER BY id") List<Section> sections();
    @Query("SELECT * FROM sections WHERE id = :id") Section section(int id);
    @Query("SELECT s.id AS sectionId, e.basePrice + s.surcharge AS price, COUNT(a.id) - COUNT(a.bookingCode) AS remaining, COUNT(a.id) AS total "
            + "FROM sections s JOIN events e ON e.id = :eventId "
            + "LEFT JOIN seats a ON a.sectionId = s.id AND a.eventId = e.id "
            + "GROUP BY s.id ORDER BY s.id")
    List<SectionAvailability> sectionAvailability(int eventId);
    @Query("SELECT * FROM seats WHERE eventId = :eventId AND sectionId = :sectionId ORDER BY rowNumber, seatNumber")
    List<Seat> seats(int eventId, int sectionId);
    @Query("SELECT * FROM seats WHERE bookingCode = :code ORDER BY rowNumber, seatNumber")
    List<Seat> bookedSeats(String code);
    @Query("SELECT * FROM reservations WHERE code = :code") Reservation reservation(String code);
    @Query("SELECT * FROM tickets WHERE bookingCode = :code") Ticket ticket(String code);
    @Query("SELECT t.* FROM tickets t JOIN reservations r ON r.code = t.bookingCode "
            + "WHERE r.status = 'COMPLETE' ORDER BY t.rowid DESC")
    List<Ticket> tickets();
    @Query("SELECT EXISTS(SELECT 1 FROM reservations WHERE code = :code AND status = 'COMPLETE')")
    boolean isConfirmed(String code);

    @Query("UPDATE seats SET bookingCode = :code WHERE id = :id AND eventId = :eventId "
            + "AND sectionId = :sectionId AND bookingCode IS NULL")
    int claim(long id, int eventId, int sectionId, String code);

    @Query("UPDATE reservations SET status = 'EXPIRED' WHERE status = 'HELD' AND expiresAt <= :now")
    void expire(long now);
    @Query("UPDATE seats SET bookingCode = NULL WHERE bookingCode IN "
            + "(SELECT code FROM reservations WHERE status = 'EXPIRED')")
    void releaseExpired();
    @Query("UPDATE reservations SET status = 'COMPLETE' WHERE code = :code")
    void complete(String code);

    @Query("UPDATE reservations SET status = 'EXPIRED' WHERE code = :code AND status = 'HELD'")
    void abandon(String code);
}
