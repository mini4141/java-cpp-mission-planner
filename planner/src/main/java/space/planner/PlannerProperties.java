package space.planner;

import java.time.Instant;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("planner")
public record PlannerProperties(Engine engine, Horizon horizon, double minElevationDeg, int trackStepS, Export export) {

    public record Engine(String addr, boolean tls) {}

    public record Horizon(Instant start, int hours) {
        public Instant end() {
            return start.plusSeconds(hours * 3600L);
        }
    }

    public record Export(String backend, String dir, String azureConnectionString, String azureContainer) {}
}
