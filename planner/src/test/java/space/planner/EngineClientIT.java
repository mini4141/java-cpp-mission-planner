package space.planner;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Needs the C++ engine: ENGINE_ADDR=host:port (set by scripts/test-all.sh). */
class EngineClientIT {

    @Test
    void req002_java_calls_the_cpp_engine_over_grpc() {
        String addr = System.getenv().getOrDefault("ENGINE_ADDR", "localhost:50051");
        PlannerProperties props = new PlannerProperties(new PlannerProperties.Engine(addr, false),
                new PlannerProperties.Horizon(Instant.parse("2026-01-01T00:00:00Z"), 24), 10, 30, null);
        EngineClient client = new EngineClient(props);
        try {
            List<EngineClient.Window> windows = client.visibility(48.0, 2.0, props.horizon().start(), props.horizon().end());

            System.out.println("grpc Visibility(48.0, 2.0) -> " + windows.size() + " windows from " + addr);
            windows.forEach(w -> System.out.println("  " + Instant.ofEpochSecond(w.start()) + " .. " + Instant.ofEpochSecond(w.end())
                    + "  max elevation " + Math.round(w.maxElevationDeg()) + " deg"));
            assertFalse(windows.isEmpty());
            windows.forEach(w -> assertTrue(w.end() > w.start()));
        } finally {
            client.close();
        }
    }
}
