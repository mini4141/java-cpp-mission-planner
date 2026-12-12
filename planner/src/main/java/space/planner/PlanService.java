package space.planner;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Turns stored requests into a stored plan, using visibility windows from the C++ engine. */
@Service
public class PlanService {

    private static final Logger log = LoggerFactory.getLogger(PlanService.class);

    public record Item(long requestId, long targetId, String target, int priority, Instant start, Instant end) {}

    public record Win(Instant start, Instant end, double maxElevationDeg) {}

    public record PlanView(Instant horizonStart, Instant horizonEnd, List<Item> items, List<Long> rejected,
                           Map<Long, List<Win>> windows, String export) {}

    private final TargetRepository targets;
    private final RequestRepository requests;
    private final PlanItemRepository planItems;
    private final EngineClient engine;
    private final PlanExporter exporter;
    private final PlannerProperties props;
    private final ObjectMapper json;

    PlanService(TargetRepository targets, RequestRepository requests, PlanItemRepository planItems,
                EngineClient engine, PlanExporter exporter, PlannerProperties props, ObjectMapper json) {
        this.targets = targets;
        this.requests = requests;
        this.planItems = planItems;
        this.engine = engine;
        this.exporter = exporter;
        this.props = props;
        this.json = json;
    }

    public List<Win> windows(Target target) {
        return engine.visibility(target.getLat(), target.getLon(), props.horizon().start(), props.horizon().end())
                .stream()
                .map(w -> new Win(Instant.ofEpochSecond(w.start()), Instant.ofEpochSecond(w.end()), w.maxElevationDeg()))
                .toList();
    }

    @Transactional
    public PlanView plan() {
        List<Target> allTargets = targets.findAll();
        Map<Long, List<Win>> windows = new HashMap<>();
        allTargets.forEach(t -> windows.put(t.getId(), windows(t)));

        Map<Long, List<Scheduler.Slot>> slots = new HashMap<>();
        windows.forEach((id, list) -> slots.put(id,
                list.stream().map(w -> new Scheduler.Slot(w.start().getEpochSecond(), w.end().getEpochSecond())).toList()));
        List<ObservationRequest> all = requests.findAll();
        List<Scheduler.Placement> placed = Scheduler.plan(
                all.stream().map(r -> new Scheduler.Req(r.getId(), r.getTargetId(), r.getPriority(), r.getDurationS())).toList(),
                slots);

        planItems.deleteAllInBatch();
        planItems.saveAll(placed.stream()
                .map(p -> new PlanItem(p.requestId(), Instant.ofEpochSecond(p.start()), Instant.ofEpochSecond(p.end())))
                .toList());
        log.info("planned {} of {} requests", placed.size(), all.size());

        PlanView view = view(windows);
        try {
            String where = exporter.export("plan-" + System.currentTimeMillis() + ".json", json.writeValueAsString(view));
            return new PlanView(view.horizonStart(), view.horizonEnd(), view.items(), view.rejected(), view.windows(), where);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    @Transactional(readOnly = true)
    public PlanView current() {
        Map<Long, List<Win>> windows = new HashMap<>();
        targets.findAll().forEach(t -> windows.put(t.getId(), windows(t)));
        return view(windows);
    }

    private PlanView view(Map<Long, List<Win>> windows) {
        Map<Long, Target> byId = targets.findAll().stream().collect(Collectors.toMap(Target::getId, Function.identity()));
        Map<Long, ObservationRequest> reqById = requests.findAll().stream()
                .collect(Collectors.toMap(ObservationRequest::getId, Function.identity()));
        List<Item> items = planItems.findAllByOrderByStartAsc().stream().map(p -> {
            ObservationRequest r = reqById.get(p.getRequestId());
            Target t = byId.get(r.getTargetId());
            return new Item(r.getId(), t.getId(), t.getName(), r.getPriority(), p.getStart(), p.getEnd());
        }).toList();
        List<Long> planned = items.stream().map(Item::requestId).toList();
        List<Long> rejected = reqById.keySet().stream().filter(id -> !planned.contains(id)).sorted().toList();
        return new PlanView(props.horizon().start(), props.horizon().end(), items, rejected, windows, null);
    }
}
