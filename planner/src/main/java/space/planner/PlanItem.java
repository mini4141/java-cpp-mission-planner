package space.planner;

import jakarta.persistence.*;
import java.time.Instant;

// REQ-003
@Entity
@Table(name = "plan_item")
public class PlanItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "request_id")
    private Long requestId;
    @Column(name = "start_time")
    private Instant start;
    @Column(name = "end_time")
    private Instant end;

    protected PlanItem() {}

    public PlanItem(Long requestId, Instant start, Instant end) {
        this.requestId = requestId;
        this.start = start;
        this.end = end;
    }

    public Long getId() { return id; }
    public Long getRequestId() { return requestId; }
    public Instant getStart() { return start; }
    public Instant getEnd() { return end; }
}
