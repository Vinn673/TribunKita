package com.example.bookticket.data.chain;

import static com.example.bookticket.data.chain.GateSimulation.Verdict.NOT_OWNER;
import static com.example.bookticket.data.chain.GateSimulation.Verdict.UNKNOWN;
import static com.example.bookticket.data.chain.GateSimulation.Verdict.USED;
import static com.example.bookticket.data.chain.GateSimulation.Verdict.VALID;
import static com.example.bookticket.data.chain.GateSimulation.Verdict.WRONG_EVENT;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

public class GateSimulationTest {
    @Test public void everyShiftHasTwoValidVisitorsAndOneOfEachProblem() {
        for (int seed = 0; seed < 20; seed++) {
            GateSimulation gate = new GateSimulation(new Random(seed));
            Map<GateSimulation.Verdict, Integer> counts = new EnumMap<>(GateSimulation.Verdict.class);
            for (GateSimulation.Visitor visitor : gate.visitors()) {
                counts.merge(gate.check(visitor.code, visitor.name), 1, Integer::sum);
            }
            assertEquals(6, gate.visitors().size());
            assertEquals(2, (int) counts.get(VALID));
            for (GateSimulation.Verdict problem : new GateSimulation.Verdict[]{UNKNOWN, USED, WRONG_EVENT, NOT_OWNER}) {
                assertEquals(1, (int) counts.get(problem));
            }
        }
    }

    @Test public void anAdmittedTicketCannotBeUsedAgain() {
        GateSimulation gate = new GateSimulation(new Random(1));
        GateSimulation.Visitor visitor = first(gate, VALID);
        assertTrue(gate.admit(visitor.code, visitor.name));
        assertEquals(USED, gate.check(visitor.code, visitor.name));
        assertEquals(gate.blocks().size() - 1, gate.find(visitor.code).entryHeight);
        assertFalse(gate.admit(visitor.code, visitor.name));
        assertEquals(-1, TicketChain.firstInvalid(gate.blocks()));
    }

    @Test public void rejectedTicketsLeaveNoEntryInTheChain() {
        GateSimulation gate = new GateSimulation(new Random(2));
        int before = gate.blocks().size();
        for (GateSimulation.Verdict problem : new GateSimulation.Verdict[]{UNKNOWN, USED, WRONG_EVENT, NOT_OWNER}) {
            GateSimulation.Visitor visitor = first(gate, problem);
            assertFalse(gate.admit(visitor.code, visitor.name));
        }
        assertEquals(before, gate.blocks().size());
        assertNull(gate.find(first(gate, UNKNOWN).code));
    }

    private static GateSimulation.Visitor first(GateSimulation gate, GateSimulation.Verdict verdict) {
        for (GateSimulation.Visitor visitor : gate.visitors()) {
            if (gate.check(visitor.code, visitor.name) == verdict) return visitor;
        }
        throw new AssertionError("No visitor with " + verdict);
    }
}
