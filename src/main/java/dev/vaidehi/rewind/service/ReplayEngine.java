package dev.vaidehi.rewind.service;

import dev.vaidehi.rewind.dto.Replay.*;
import static dev.vaidehi.rewind.dto.Replay.Decision.*;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class ReplayEngine {
    private record Accepted(long amount, int position) {}

    // Each request models exactly one order. Never share the map across requests.
    public Report replay(Trace trace) {
        Map<String, Accepted> applied = new HashMap<>();
        List<Step> steps = new ArrayList<>();
        long naive = 0, guarded = 0;
        int first = 0;
        for (Refund event : trace.events()) {
            int position = steps.size() + 1;
            naive += event.paise();
            Accepted prior = applied.get(event.refundId());
            Decision decision;
            if (prior != null) {
                decision = prior.amount() == event.paise() ? DUPLICATE : CONFLICT;
            } else if (guarded + event.paise() > trace.captured()) {
                decision = OVER_LIMIT;
            } else {
                decision = APPLIED;
                applied.put(event.refundId(), new Accepted(event.paise(), position));
                guarded += event.paise();
            }
            if (first == 0 && naive != guarded) first = position;
            steps.add(new Step(position, event, decision,
                    prior == null ? null : prior.position(), naive, guarded));
        }
        return new Report(first, List.copyOf(steps));
    }

    // Preserve the first offending delivery and decision. Later events cannot affect it.
    public Trace isolate(Trace trace) {
        Report report = replay(trace);
        if (report.firstDifference() == 0) return trace;
        int end = report.firstDifference();
        Decision target = report.steps().get(end - 1).decision();
        List<Refund> prefix = new ArrayList<>(trace.events().subList(0, end));
        // Earlier accepted amounts are positive. Removing one can only lower the total.
        // Keep the triggering refund and remove any earlier event we can do without.
        for (int i = end - 2; i >= 0; i--) {
            Refund removed = prefix.remove(i);
            Report candidate = replay(new Trace(trace.captured(), prefix));
            if (candidate.steps().get(prefix.size() - 1).decision() != target)
                prefix.add(i, removed);
        }
        return new Trace(trace.captured(), List.copyOf(prefix));
    }
}
