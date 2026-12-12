package space.planner;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * REQ-004: greedy observation planning. Requests are taken by priority (high first); each one gets the earliest
 * slot inside a visibility window of its target that does not overlap an observation already planned.
 * One satellite, so the plan is a single timeline.
 */
public final class Scheduler {

    public record Slot(long start, long end) {}

    public record Req(long id, long targetId, int priority, int durationS) {}

    public record Placement(long requestId, long targetId, long start, long end) {}

    private Scheduler() {}

    public static List<Placement> plan(List<Req> requests, Map<Long, List<Slot>> windowsByTarget) {
        List<Placement> placed = new ArrayList<>();
        List<Req> ordered = requests.stream()
                .sorted(Comparator.comparingInt(Req::priority).reversed().thenComparingLong(Req::id))
                .toList();
        for (Req req : ordered) {
            for (Slot window : windowsByTarget.getOrDefault(req.targetId(), List.of())) {
                Placement p = firstFit(req, window, placed);
                if (p != null) {
                    placed.add(p);
                    break;
                }
            }
        }
        placed.sort(Comparator.comparingLong(Placement::start));
        return placed;
    }

    private static Placement firstFit(Req req, Slot window, List<Placement> placed) {
        long start = window.start();
        while (start + req.durationS() <= window.end()) {
            long end = start + req.durationS();
            long blockedUntil = -1;
            for (Placement other : placed) {
                if (other.start() < end && start < other.end()) {
                    blockedUntil = Math.max(blockedUntil, other.end());
                }
            }
            if (blockedUntil < 0) {
                return new Placement(req.id(), req.targetId(), start, end);
            }
            start = blockedUntil;
        }
        return null;
    }
}
