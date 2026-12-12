package space.planner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import space.planner.Scheduler.Placement;
import space.planner.Scheduler.Req;
import space.planner.Scheduler.Slot;

class SchedulerTest {

    // two targets, each with two visibility windows (epoch seconds)
    private final Map<Long, List<Slot>> windows = Map.of(
            1L, List.of(new Slot(1000, 1400), new Slot(5000, 5300)),
            2L, List.of(new Slot(1100, 1500), new Slot(9000, 9200)));

    @Test
    void req004_plan_has_no_overlaps_and_stays_inside_windows() {
        List<Req> requests = List.of(
                new Req(1, 1, 5, 200), new Req(2, 1, 3, 150), new Req(3, 2, 4, 300),
                new Req(4, 2, 2, 100), new Req(5, 1, 1, 250));

        List<Placement> plan = Scheduler.plan(requests, windows);

        assertTrue(plan.size() >= 4, "most requests fit");
        for (int i = 0; i < plan.size(); i++) {
            Placement p = plan.get(i);
            assertTrue(windows.get(p.targetId()).stream().anyMatch(w -> w.start() <= p.start() && p.end() <= w.end()),
                    "inside a visibility window: " + p);
            if (i > 0) {
                assertTrue(plan.get(i - 1).end() <= p.start(), "no overlap with the previous item");
            }
        }
    }

    @Test
    void req004_higher_priority_wins_the_contested_slot() {
        // both fit only in the same 400 s window; the first window of target 1 holds just one of them
        List<Req> requests = List.of(new Req(1, 1, 1, 300), new Req(2, 1, 5, 300));

        List<Placement> plan = Scheduler.plan(requests, windows);

        assertEquals(2, plan.size(), "the low priority request moves to the next window");
        assertEquals(1000, plan.get(0).start());
        assertEquals(2, plan.get(0).requestId());
        assertEquals(5000, plan.get(1).start());
    }
}
