package com.example.bookticket.data.online;

import android.content.Context;
import android.net.Uri;
import com.example.bookticket.data.Event;
import com.example.bookticket.data.Reservation;
import com.example.bookticket.data.Seat;
import com.example.bookticket.data.SectionAvailability;
import com.example.bookticket.data.Ticket;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

public final class OnlineBooking {
    private static final Pattern FRACTION = Pattern.compile("\\.(\\d+)");
    private static OnlineBooking instance;
    private final SupabaseApi api;

    private OnlineBooking(Context context) {
        api = new SupabaseApi(context.getApplicationContext());
    }

    public static boolean configured() {
        return !SupabaseApi.KEY.isEmpty();
    }

    public static synchronized OnlineBooking get(Context context) {
        if (instance == null) instance = new OnlineBooking(context);
        return instance;
    }

    public boolean signedIn() { return api.signedIn(); }

    public void signIn(String email, String password) { api.signIn(email, password); }

    public boolean createAccount(String email, String password) { return api.createAccount(email, password); }

    public boolean restoreSession() { return api.restoreSession(); }

    public void signOut() { api.signOut(); }

    public List<Event> events() {
        JSONArray rows = api.query("events?order=starts_at", false);
        List<Event> result = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) result.add(event(rows.optJSONObject(i)));
        return result;
    }

    public List<SectionAvailability> sectionAvailability(int eventId) {
        JSONArray rows = api.query("section_availability?event_id=eq." + eventId + "&order=section_id", false);
        List<SectionAvailability> result = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.optJSONObject(i);
            result.add(new SectionAvailability(row.optInt("section_id"), row.optInt("price"),
                    row.optInt("remaining"), row.optInt("total")));
        }
        return result;
    }

    public List<Seat> availableGrid(int eventId, int sectionId) {
        return seats(api.query("seats?event_id=eq." + eventId + "&section_id=eq." + sectionId
                + "&order=row_number,seat_number", false));
    }

    public Reservation hold(int eventId, int sectionId, List<Long> ids, String requestId) {
        try {
            return reservation(api.rpc("hold_seats", SupabaseApi.json(
                    "p_event_id", eventId, "p_section_id", sectionId, "p_seat_ids", new JSONArray(ids),
                    "p_request_id", requestId)));
        } catch (SupabaseApi.Failure error) {
            if (error.status == 409 && "seat_unavailable".equals(error.getMessage())) return null;
            throw error;
        }
    }

    public Reservation reservation(String code) {
        JSONObject row = api.query("reservations?code=eq." + Uri.encode(code), true).optJSONObject(0);
        return row == null ? null : reservation(row);
    }

    public List<Seat> bookedSeats(String code) {
        JSONArray rows = api.query("reservation_seats?reservation_code=eq." + Uri.encode(code)
                + "&select=seats(*)", true);
        JSONArray result = new JSONArray();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject seat = rows.optJSONObject(i).optJSONObject("seats");
            if (seat != null) result.put(seat);
        }
        List<Seat> seats = seats(result);
        seats.sort(java.util.Comparator.comparingInt((Seat seat) -> seat.rowNumber)
                .thenComparingInt(seat -> seat.seatNumber));
        return seats;
    }

    public Ticket confirm(String code) {
        try {
            api.rpc("confirm_demo_booking", SupabaseApi.json("p_code", code));
        } catch (SupabaseApi.Failure error) {
            if ("reservation_expired".equals(error.getMessage())
                    || "reservation_inactive".equals(error.getMessage())) return null;
            throw error;
        }
        return ticket(code);
    }

    public void abandon(String code) {
        api.rpcVoid("cancel_reservation", SupabaseApi.json("p_code", code));
    }

    public Ticket ticket(String code) {
        JSONObject row = api.query("tickets?select=*,reservations(*)&booking_code=eq." + Uri.encode(code),
                true).optJSONObject(0);
        return row == null ? null : ticket(row);
    }

    public List<Ticket> tickets() {
        JSONArray rows = api.query("tickets?select=*,reservations(*)&order=issued_at.desc", true);
        List<Ticket> result = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) result.add(ticket(rows.optJSONObject(i)));
        return result;
    }

    private static Event event(JSONObject row) {
        return new Event(row.optInt("id"), timestamp(row.optString("starts_at")), row.optInt("base_price"));
    }

    private static Reservation reservation(JSONObject row) {
        return new Reservation(row.optString("code"), row.optInt("event_id"), row.optInt("section_id"),
                "", row.optString("status").toUpperCase(Locale.ROOT), timestamp(row.optString("expires_at")),
                row.optInt("total"));
    }

    private static Ticket ticket(JSONObject row) {
        JSONObject reservation = SupabaseApi.object(row.opt("reservations"));
        return new Ticket(row.optString("booking_code"), reservation.optInt("event_id"),
                reservation.optInt("section_id"), "", reservation.optInt("total"), timestamp(row.optString("issued_at")));
    }

    private static List<Seat> seats(JSONArray rows) {
        List<Seat> result = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.optJSONObject(i);
            boolean available = "available".equals(row.optString("status"));
            result.add(new Seat(row.optLong("id"), row.optInt("event_id"), row.optInt("section_id"),
                    row.optInt("row_number"), row.optInt("seat_number"), available ? null : "unavailable"));
        }
        return result;
    }

    private static long timestamp(String value) {
        Matcher fraction = FRACTION.matcher(value);
        boolean hasFraction = fraction.find();
        String normalized = hasFraction
                ? value.substring(0, fraction.start()) + "." + (fraction.group(1) + "000").substring(0, 3)
                    + value.substring(fraction.end())
                : value;
        String format = hasFraction ? "yyyy-MM-dd'T'HH:mm:ss.SSSXXX" : "yyyy-MM-dd'T'HH:mm:ssXXX";
        try {
            SimpleDateFormat parser = new SimpleDateFormat(format, Locale.ROOT);
            parser.setLenient(false);
            return parser.parse(normalized).getTime();
        } catch (ParseException failure) {
            throw new SupabaseApi.Failure(0, "invalid_timestamp");
        }
    }
}
