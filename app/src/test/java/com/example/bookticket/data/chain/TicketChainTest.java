package com.example.bookticket.data.chain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.bookticket.data.Ticket;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class TicketChainTest {
    private static List<Block> chainOf(int tickets) {
        List<Block> chain = new ArrayList<>();
        chain.add(TicketChain.genesis());
        for (int i = 0; i < tickets; i++) {
            Ticket ticket = new Ticket("GBK-" + i, 1, 2, "10,11", 350000, 1000L + i);
            chain.add(TicketChain.next(chain.get(chain.size() - 1), ticket, 2000L + i));
        }
        return chain;
    }

    @Test public void minedBlocksMeetDifficultyAndLink() {
        List<Block> chain = chainOf(3);
        for (int i = 0; i < chain.size(); i++) {
            Block block = chain.get(i);
            assertEquals(i, block.height);
            assertTrue(block.hash.startsWith("000"));
            if (i > 0) assertEquals(chain.get(i - 1).hash, block.previousHash);
        }
        assertEquals(-1, TicketChain.firstInvalid(chain));
    }

    @Test public void editingPayloadIsDetected() {
        List<Block> chain = chainOf(3);
        chain.get(2).payload = chain.get(2).payload.replace("350000", "1");
        assertEquals(2, TicketChain.firstInvalid(chain));
    }

    @Test public void rehashingTamperedBlockBreaksNextLink() {
        List<Block> chain = chainOf(3);
        Block forged = TicketChain.mine(2, 0, "GBK-1", "forged", chain.get(1).hash);
        chain.set(2, forged);
        assertEquals(3, TicketChain.firstInvalid(chain));
    }

    @Test public void payloadIsStable() {
        Ticket ticket = new Ticket("GBK-X", 4, 6, "1,2,3", 720000, 42L);
        assertEquals("GBK-X|4|6|1,2,3|720000|42", TicketChain.payload(ticket));
    }
}
