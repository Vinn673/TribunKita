package com.example.bookticket.ui;
import android.content.Context;
import com.example.bookticket.R;
import com.example.bookticket.data.Seat;
import java.util.List;
public final class UiText {
    private UiText() {}
    public static String section(Context c, int id) {
        int[] names = {R.string.north, R.string.east, R.string.south, R.string.west,
                R.string.vip, R.string.vvip};
        return c.getString(names[Math.max(0, Math.min(id - 1, names.length - 1))]);
    }
    public static String seat(Context c, Seat seat) {
        return c.getString(R.string.seat_label, String.valueOf((char) ('A' + seat.rowNumber)), seat.seatNumber);
    }
    public static String seats(Context c, List<Seat> seats) {
        StringBuilder text = new StringBuilder();
        for (Seat seat : seats) {
            if (text.length() > 0) text.append(", ");
            text.append(seat(c, seat));
        }
        return text.toString();
    }
}
