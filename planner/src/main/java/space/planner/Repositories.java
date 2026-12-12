package space.planner;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

// REQ-003: Spring Data JPA repositories over PostgreSQL
interface TargetRepository extends JpaRepository<Target, Long> {}

interface RequestRepository extends JpaRepository<ObservationRequest, Long> {}

interface PlanItemRepository extends JpaRepository<PlanItem, Long> {
    List<PlanItem> findAllByOrderByStartAsc();
}
