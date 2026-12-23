package dev.vaidehi.rewind;

import dev.vaidehi.rewind.dto.Replay.*;
import dev.vaidehi.rewind.service.ReplayEngine;
import static dev.vaidehi.rewind.dto.Replay.Decision.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class RewindTest {
    final ReplayEngine engine = new ReplayEngine();
    final Refund a = new Refund("D1","R1",40000);
    final Refund b = new Refund("D2","R2",20000);
    final Refund retry = new Refund("D3","R1",40000);

    @Test void redeliveryWithNewEnvelope() {
        var report = engine.replay(new Trace(100000,List.of(a,b,retry)));
        assertEquals(3,report.firstDifference());
        var step = report.steps().get(2);
        assertEquals(DUPLICATE,step.decision());
        assertEquals(1,step.originalPosition());
        assertEquals(60000,step.guarded());
        assertEquals(100000,step.naive());
    }

    @Test void identicalAmountsWithDifferentRefunds() {
        var trace = new Trace(80000,List.of(a,new Refund("D2","R2",40000)));
        assertEquals(0,engine.replay(trace).firstDifference());
        assertEquals(trace,engine.isolate(trace));
    }

    @Test void conflictStillPointsToFirstAcceptance() {
        var trace = new Trace(50000,List.of(a,retry,new Refund("D4","R1",200)));
        Step last = engine.replay(trace).steps().get(2);
        assertEquals(CONFLICT,last.decision());
        assertEquals(1,last.originalPosition());
        assertEquals(40000,last.guarded());
    }

    @Test void rejectionDoesNotReserveId() {
        var trace = new Trace(50000,List.of(a,b,new Refund("D3","R2",10000)));
        var steps = engine.replay(trace).steps();
        assertEquals(OVER_LIMIT,steps.get(1).decision());
        assertEquals(APPLIED,steps.get(2).decision());
        assertNull(steps.get(2).originalPosition());
        assertEquals(50000,steps.get(2).guarded());
    }

    @Test void isolateKeepsTriggerAndCause() {
        assertEquals(List.of(a,retry),engine.isolate(new Trace(100000,List.of(a,b,retry,b))).events());
        assertEquals(List.of(a,b),engine.isolate(new Trace(50000,List.of(a,b))).events());
    }

    @Test void seededReplayIsRepeatableAndBounded() {
        Random random = new Random(27);
        for (int trial=0; trial<100; trial++) {
            List<Refund> events = new ArrayList<>();
            for (int i=0; i<100; i++)
                events.add(new Refund("d"+i,"r"+random.nextInt(30),1+random.nextInt(500)));
            var trace = new Trace(3000,events);
            var report = engine.replay(trace);
            assertEquals(report,engine.replay(trace));
            assertTrue(report.steps().stream().allMatch(s->s.guarded()<=3000));
        }
    }
}
