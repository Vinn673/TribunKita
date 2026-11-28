package com.example.bookticket;

import android.content.Context;
import android.content.res.Configuration;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.view.ContextThemeWrapper;
import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.bookticket.data.BookingDatabase;
import com.example.bookticket.data.BookingStore;
import com.example.bookticket.data.Reservation;
import com.example.bookticket.data.Ticket;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class BookingRegressionTest {
    @Test public void confirmedTicketIsSavedOnceAndNewestAppearsFirst() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        BookingDatabase database = Room.inMemoryDatabaseBuilder(context, BookingDatabase.class).build();
        try {
            BookingStore store = new BookingStore(database);
            store.seed();
            long firstSeat = store.availableGrid(1, 1).get(0).id;
            Reservation first = store.hold(1, 1, Collections.singletonList(firstSeat));
            assertNotNull(first);
            assertFalse(store.isConfirmed(first.code));
            assertTrue(store.tickets().isEmpty());
            assertNotNull(store.confirm(first.code));

            long secondSeat = store.availableGrid(1, 1).get(1).id;
            Reservation second = store.hold(1, 1, Collections.singletonList(secondSeat));
            assertNotNull(second);
            assertNotNull(store.confirm(second.code));
            assertEquals(second.code, store.confirm(second.code).bookingCode);

            List<Ticket> tickets = store.tickets();
            assertTrue(store.isConfirmed(second.code));
            assertEquals(2, tickets.size());
            assertEquals(second.code, tickets.get(0).bookingCode);
            assertEquals(first.code, tickets.get(1).bookingCode);
            assertEquals(34, store.sectionAvailability(1).get(0).remaining);
        } finally {
            database.close();
        }
    }

    @Test public void longTitleHasRoomForEachLineAtLargeFontScale() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
            Configuration configuration = new Configuration(context.getResources().getConfiguration());
            configuration.fontScale = 2.0f;
            Context themed = new ContextThemeWrapper(context.createConfigurationContext(configuration), R.style.Theme_BookTicket);
            View detail = LayoutInflater.from(themed).inflate(R.layout.activity_detail, null);
            TextView title = detail.findViewById(R.id.title);
            title.setText(R.string.event_1);
            int width = Math.round(288 * themed.getResources().getDisplayMetrics().density);
            title.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            title.layout(0, 0, width, title.getMeasuredHeight());
            assertTrue(title.getLineCount() > 1);
            int naturalLineHeight = title.getPaint().getFontMetricsInt(null);
            for (int line = 1; line < title.getLineCount(); line++) {
                assertTrue(title.getLayout().getLineBaseline(line)
                        - title.getLayout().getLineBaseline(line - 1) >= naturalLineHeight);
            }
        });
    }
}
