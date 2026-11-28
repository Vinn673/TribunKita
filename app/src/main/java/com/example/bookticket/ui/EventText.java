package com.example.bookticket.ui;

import android.content.Context;
import com.example.bookticket.R;
import com.example.bookticket.data.Event;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class EventText {
    private EventText() {}
    public static int poster(int id) {
        switch (id) {
            case 2: return R.drawable.poster_night;
            case 3: return R.drawable.poster_garuda;
            case 4: return R.drawable.poster_festival;
            default: return R.drawable.poster_thunder;
        }
    }
    public static String title(Context context, int id) {
        int[] titles = {R.string.event_1, R.string.event_2, R.string.event_3, R.string.event_4};
        return context.getString(titles[Math.max(0, Math.min(titles.length - 1, id - 1))]);
    }
    public static String date(Event event) {
        SimpleDateFormat format = new SimpleDateFormat("EEE, d MMM yyyy · HH:mm 'WIB'", Locale.forLanguageTag("id-ID"));
        format.setTimeZone(TimeZone.getTimeZone("Asia/Jakarta"));
        return format.format(new Date(event.startsAt));
    }
    public static String price(Context context, int amount) {
        return context.getString(R.string.currency, NumberFormat.getIntegerInstance(new Locale("id", "ID")).format(amount));
    }
}
