package space.planner;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** REQ-003 REQ-004: REST interface (targets, requests, plan, visibility, ground track). */
@RestController
public class PlannerController {

    public record NewTarget(String name, double lat, double lon) {}

    public record NewRequest(Long targetId, int priority, int durationS) {}

    private final TargetRepository targets;
    private final RequestRepository requests;
    private final PlanService plans;
    private final EngineClient engine;
    private final PlannerProperties props;

    PlannerController(TargetRepository targets, RequestRepository requests, PlanService plans, EngineClient engine,
                      PlannerProperties props) {
        this.targets = targets;
        this.requests = requests;
        this.plans = plans;
        this.engine = engine;
        this.props = props;
    }

    @PostMapping("/targets")
    @ResponseStatus(HttpStatus.CREATED)
    Target addTarget(@RequestBody NewTarget body) {
        return targets.save(new Target(body.name(), body.lat(), body.lon()));
    }

    @GetMapping("/targets")
    List<Target> listTargets() {
        return targets.findAll();
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    ObservationRequest addRequest(@RequestBody NewRequest body) {
        if (body.targetId() == null || !targets.existsById(body.targetId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "unknown target");
        }
        return requests.save(new ObservationRequest(body.targetId(), body.priority(), body.durationS()));
    }

    @GetMapping("/requests")
    List<ObservationRequest> listRequests() {
        return requests.findAll();
    }

    @PostMapping("/plan")
    PlanService.PlanView plan() {
        return plans.plan();
    }

    @GetMapping("/plan")
    PlanService.PlanView currentPlan() {
        return plans.current();
    }

    @GetMapping("/targets/{id}/visibility")
    List<PlanService.Win> visibility(@PathVariable long id) {
        Target target = targets.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return plans.windows(target);
    }

    @GetMapping("/track")
    List<Map<String, Object>> track() {
        return engine.track(props.horizon().start(), props.horizon().end(), props.trackStepS()).stream()
                .map(p -> Map.<String, Object>of("t", java.time.Instant.ofEpochSecond(p.epochS()).toString(),
                        "lat", p.lat(), "lon", p.lon()))
                .toList();
    }
}
