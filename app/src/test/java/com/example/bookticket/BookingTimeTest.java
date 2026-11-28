package com.example.bookticket;

import com.example.bookticket.data.BookingTime;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class BookingTimeTest {
    @Test public void expirationClampsAtZero() {
        assertEquals(1000, BookingTime.remaining(5000, 4000));
        assertEquals(0, BookingTime.remaining(5000, 5000));
        assertEquals(0, BookingTime.remaining(5000, 6000));
    }

    @Test public void displayedSecondsRoundUp() {
        assertEquals(1, BookingTime.displaySeconds(1));
        assertEquals(1, BookingTime.displaySeconds(1000));
        assertEquals(2, BookingTime.displaySeconds(1001));
    }
}
