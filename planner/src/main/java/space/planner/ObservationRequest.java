package space.planner;

import jakarta.persistence.*;

// REQ-003
@Entity
@Table(name = "request")
public class ObservationRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "target_id")
    private Long targetId;
    private int priority;
    @Column(name = "duration_s")
    private int durationS;

    protected ObservationRequest() {}

    public ObservationRequest(Long targetId, int priority, int durationS) {
        this.targetId = targetId;
        this.priority = priority;
        this.durationS = durationS;
    }

    public Long getId() { return id; }
    public Long getTargetId() { return targetId; }
    public int getPriority() { return priority; }
    public int getDurationS() { return durationS; }
}
