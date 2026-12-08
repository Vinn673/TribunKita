package com.example.bookticket.data;

import android.content.Context;

import androidx.room.Room;
import com.example.bookticket.data.online.OnlineBooking;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class BookingStore {
    public static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static BookingStore instance;

    private final BookingDatabase database;
    private final BookingDao dao;
    private OnlineBooking online;

    public static synchronized BookingStore get(Context context) {
        if (instance == null) {
            instance = new BookingStore(Room.databaseBuilder(context.getApplicationContext(),
                    BookingDatabase.class, "bookticket.db").build());
            if (OnlineBooking.configured()) instance.online = OnlineBooking.get(context);
        }
        return instance;
    }

    public BookingStore(BookingDatabase database) {
        this.database = database;
        this.dao = database.bookings();
    }

    public void seed() {
        database.runInTransaction(() -> {
            if (dao.event(1) == null) {
                seedOriginalInventory();
            }
            if (dao.section(5) == null) {
                List<Section> premium = new ArrayList<>();
                premium.add(new Section(5, 125000));
                premium.add(new Section(6, 200000));
                seedSections(dao.events(), premium, 1000);
            }
        });
    }

    private void seedOriginalInventory() {
        List<Event> events = new ArrayList<>();
        events.add(new Event(1, start(Calendar.DECEMBER, 12, 19, 30), 175000));
        events.add(new Event(2, start(Calendar.DECEMBER, 19, 20, 0), 280000));
        events.add(new Event(3, start(Calendar.DECEMBER, 27, 18, 30), 145000));
        events.add(new Event(4, start(Calendar.DECEMBER, 30, 19, 0), 240000));
        dao.insertEvents(events);
        List<Section> sections = new ArrayList<>();
        sections.add(new Section(1, 0));
        sections.add(new Section(2, 50000));
        sections.add(new Section(3, 0));
        sections.add(new Section(4, 85000));
        seedSections(events, sections, 1);
    }

    private void seedSections(List<Event> events, List<Section> sections, long firstSeatId) {
        dao.insertSections(sections);
        List<Seat> seats = new ArrayList<>();
        long id = firstSeatId;
        for (Event event : events) {
            for (Section section : sections) {
                for (int row = 0; row < 6; row++) {
                    for (int number = 1; number <= 6; number++) {
                        seats.add(new Seat(id++, event.id, section.id, row, number, null));
                    }
                }
            }
        }
        dao.insertSeats(seats);
    }

    private static long start(int month, int day, int hour, int minute) {
        Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"));
        calendar.clear();
        calendar.set(2026, month, day, hour, minute);
        return calendar.getTimeInMillis();
    }

    public List<Event> events() {
        if (online != null) {
            try {
                return online.events();
            } catch (RuntimeException ignored) {
                // Keep the demo catalogue browsable while the network is unavailable.
            }
        }
        return dao.events();
    }
    public Event event(int id) { return dao.event(id); }
    public List<Section> sections() { return dao.sections(); }
    public Section section(int id) { return dao.section(id); }
    public List<Ticket> tickets() { return online == null ? dao.tickets() : online.tickets(); }
    public Ticket ticket(String code) { return online == null ? dao.ticket(code) : online.ticket(code); }
    public boolean isConfirmed(String code) { return dao.isConfirmed(code); }
    public List<Seat> bookedSeats(String code) { return online == null ? dao.bookedSeats(code) : online.bookedSeats(code); }

    public List<Seat> availableGrid(int eventId, int sectionId) {
        if (online != null) return online.availableGrid(eventId, sectionId);
        return database.runInTransaction(() -> {
            expire(System.currentTimeMillis());
            return dao.seats(eventId, sectionId);
        });
    }

    public List<SectionAvailability> sectionAvailability(int eventId) {
        if (online != null) return online.sectionAvailability(eventId);
        return database.runInTransaction(() -> {
            expire(System.currentTimeMillis());
            return dao.sectionAvailability(eventId);
        });
    }

    public Reservation reservation(String code) {
        if (online != null) return online.reservation(code);
        return database.runInTransaction(() -> {
            expire(System.currentTimeMillis());
            return dao.reservation(code);
        });
    }

    public Reservation hold(int eventId, int sectionId, List<Long> ids) {
        return hold(eventId, sectionId, ids, UUID.randomUUID().toString());
    }

    public Reservation hold(int eventId, int sectionId, List<Long> ids, String requestId) {
        if (ids.isEmpty() || new HashSet<>(ids).size() != ids.size()) {
            return null;
        }
        if (online != null) return online.hold(eventId, sectionId, ids, requestId);
        try {
            return database.runInTransaction(() -> {
                long now = System.currentTimeMillis();
                expire(now);
                Event event = dao.event(eventId);
                Section section = dao.section(sectionId);
                if (event == null || section == null) {
                    return null;
                }
                String code = "GBK-" + UUID.randomUUID().toString().replace("-", "")
                        .substring(0, 12).toUpperCase(Locale.ROOT);
                StringBuilder seatIds = new StringBuilder();
                for (long id : ids) {
                    if (dao.claim(id, eventId, sectionId, code) != 1) {
                        throw new SeatUnavailable();
                    }
                    if (seatIds.length() > 0) {
                        seatIds.append(',');
                    }
                    seatIds.append(id);
                }
                Reservation held = new Reservation(code, eventId, sectionId, seatIds.toString(),
                        Reservation.HELD, now + BookingTime.HOLD_MILLIS,
                        (event.basePrice + section.surcharge) * ids.size());
                dao.insertReservation(held);
                return held;
            });
        } catch (SeatUnavailable unavailable) {
            return null;
        }
    }

    public Ticket confirm(String code) {
        if (online != null) return online.confirm(code);
        return database.runInTransaction(() -> {
            Ticket existing = dao.ticket(code);
            if (existing != null) {
                return existing;
            }
            long now = System.currentTimeMillis();
            expire(now);
            Reservation reservation = dao.reservation(code);
            if (reservation == null || !Reservation.HELD.equals(reservation.status)
                    || BookingTime.remaining(reservation.expiresAt, now) == 0) {
                return null;
            }
            dao.complete(code);
            Ticket ticket = new Ticket(code, reservation.eventId, reservation.sectionId,
                    reservation.seatIds, reservation.total, now);
            dao.insertTicket(ticket);
            return ticket;
        });
    }

    public void abandon(String code) {
        if (online != null) {
            online.abandon(code);
            return;
        }
        database.runInTransaction(() -> {
            dao.abandon(code);
            dao.releaseExpired();
        });
    }

    private void expire(long now) {
        dao.expire(now);
        dao.releaseExpired();
    }

    private static class SeatUnavailable extends RuntimeException {}
}
