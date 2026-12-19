package com.example.bookticket.data.chain;

import static com.example.bookticket.data.chain.ChainSimulation.State.AFTER_BROKEN;
import static com.example.bookticket.data.chain.ChainSimulation.State.BAD_HASH;
import static com.example.bookticket.data.chain.ChainSimulation.State.BROKEN_LINK;
import static com.example.bookticket.data.chain.ChainSimulation.State.MISMATCH;
import static com.example.bookticket.data.chain.ChainSimulation.State.VALID;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class ChainSimulationTest {
    private static void assertStates(ChainSimulation simulation, ChainSimulation.State... expected) {
        assertArrayEquals(expected, simulation.states());
    }

    @Test public void forgeryIsCaughtAtEveryStage() {
        ChainSimulation simulation = new ChainSimulation();
        assertStates(simulation, VALID, VALID, VALID, VALID);
        simulation.forgeTotal(1, 1);
        assertEquals(1, ChainSimulation.total(simulation.blocks().get(1)));
        assertStates(simulation, VALID, BAD_HASH, AFTER_BROKEN, AFTER_BROKEN);
        simulation.remine(1);
        assertStates(simulation, VALID, MISMATCH, BROKEN_LINK, AFTER_BROKEN);
        simulation.remineAll();
        assertStates(simulation, VALID, MISMATCH, VALID, VALID);
        simulation.reset();
        assertStates(simulation, VALID, VALID, VALID, VALID);
    }

    @Test public void seatCanOnlyBeSoldOnce() {
        ChainSimulation simulation = new ChainSimulation();
        assertNotNull(simulation.buy(4, 6, 35));
        assertNull(simulation.buy(4, 6, 35));
        assertEquals(5, simulation.blocks().size());
    }
}
