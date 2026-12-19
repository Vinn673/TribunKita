package com.example.bookticket.data.chain;

import static com.example.bookticket.data.chain.AntiScalping.Verdict.ACCEPTED;
import static com.example.bookticket.data.chain.AntiScalping.Verdict.NOT_OWNER;
import static com.example.bookticket.data.chain.AntiScalping.Verdict.OVERPRICED;
import static com.example.bookticket.data.chain.AntiScalping.Verdict.OVER_LIMIT;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class AntiScalpingTest {
    private static final int PRICE = 175000;
    private final AntiScalping market = new AntiScalping();

    @Test public void limitAppliesPerPersonAndEvent() {
        assertEquals(ACCEPTED, market.buy("Calo", 1, PRICE).verdict);
        assertEquals(ACCEPTED, market.buy("Calo", 1, PRICE).verdict);
        AntiScalping.Result third = market.buy("Calo", 1, PRICE);
        assertEquals(OVER_LIMIT, third.verdict);
        assertNull(third.block);
        assertEquals(3, market.blocks().size());
        assertEquals(ACCEPTED, market.buy("Calo", 2, PRICE).verdict);
        assertEquals(ACCEPTED, market.buy("Budi", 1, PRICE).verdict);
    }

    @Test public void sellingATicketDoesNotResetTheLimit() {
        String ticket = market.buy("Calo", 1, PRICE).ticketId;
        market.buy("Calo", 1, PRICE);
        assertEquals(ACCEPTED, market.resell(ticket, "Calo", "Budi", PRICE).verdict);
        assertEquals(OVER_LIMIT, market.buy("Calo", 1, PRICE).verdict);
    }

    @Test public void resaleCannotExceedOriginalPriceOrBuyerLimit() {
        String ticket = market.buy("Calo", 1, PRICE).ticketId;
        assertEquals(OVERPRICED, market.resell(ticket, "Calo", "Budi", PRICE + 1).verdict);
        assertEquals("Calo", market.ownerOf(ticket));
        market.buy("Budi", 1, PRICE);
        market.buy("Budi", 1, PRICE);
        assertEquals(OVER_LIMIT, market.resell(ticket, "Calo", "Budi", PRICE).verdict);
    }

    @Test public void onlyTheRecordedOwnerCanEnterOrSell() {
        String ticket = market.buy("Calo", 1, PRICE).ticketId;
        assertEquals(NOT_OWNER, market.enter(ticket, "Budi"));
        assertEquals(ACCEPTED, market.resell(ticket, "Calo", "Budi", PRICE).verdict);
        assertEquals(NOT_OWNER, market.enter(ticket, "Calo"));
        assertEquals(ACCEPTED, market.enter(ticket, "Budi"));
        assertEquals(NOT_OWNER, market.resell(ticket, "Calo", "Ani", PRICE).verdict);
        assertEquals(NOT_OWNER, market.resell("missing", "Calo", "Ani", PRICE).verdict);
        assertEquals(-1, TicketChain.firstInvalid(market.blocks()));
    }
}
