package space.planner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Headline flow on the real stack: PostgreSQL (DB_URL) and the C++ engine (ENGINE_ADDR). */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PlanFlowIT {

    @TempDir
    static Path exports;

    @DynamicPropertySource
    static void exportDir(DynamicPropertyRegistry registry) {
        registry.add("planner.export.dir", () -> exports.toString());
    }

    @Autowired TestRestTemplate http;
    @Autowired JdbcTemplate jdbc;

    private static final double[][] TARGETS = {{48.0, 2.0}, {35.0, -100.0}, {-33.0, 151.0}};
    private static final String[] NAMES = {"Alpha", "Bravo", "Charlie"};

    @BeforeEach
    void seed() {
        jdbc.execute("TRUNCATE plan_item, request, target RESTART IDENTITY CASCADE");
        for (int i = 0; i < 3; i++) {
            http.postForObject("/targets", Map.of("name", NAMES[i], "lat", TARGETS[i][0], "lon", TARGETS[i][1]), Map.class);
        }
        for (int i = 0; i < 12; i++) {
            http.postForObject("/requests",
                    Map.of("targetId", 1 + i % 3, "priority", 1 + i % 5, "durationS", 60 + 20 * (i % 4)), Map.class);
        }
    }

    @Test
    void req003_twelve_requests_are_stored_in_postgresql() {
        List<?> stored = http.getForObject("/requests", List.class);
        assertEquals(12, stored.size());
        assertEquals(12, jdbc.queryForObject("SELECT count(*) FROM request", Integer.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void req004_plan_has_no_overlaps_and_every_item_lies_in_an_engine_window() {
        Map<String, Object> plan = http.postForObject("/plan", null, Map.class);
        List<Map<String, Object>> items = (List<Map<String, Object>>) plan.get("items");
        assertFalse(items.isEmpty());
        System.out.println("plan: " + items.size() + " of 12 requests placed, rejected " + plan.get("rejected"));

        Instant previousEnd = Instant.MIN;
        for (Map<String, Object> item : items) {
            Instant start = Instant.parse((String) item.get("start"));
            Instant end = Instant.parse((String) item.get("end"));
            assertTrue(!start.isBefore(previousEnd), "no overlap: " + item);
            previousEnd = end;

            Number targetId = (Number) item.get("targetId");
            List<Map<String, Object>> windows = http.exchange("/targets/" + targetId + "/visibility", HttpMethod.GET, null,
                    new ParameterizedTypeReference<List<Map<String, Object>>>() {}).getBody();
            assertTrue(windows.stream().anyMatch(w -> !Instant.parse((String) w.get("start")).isAfter(start)
                            && !Instant.parse((String) w.get("end")).isBefore(end)),
                    "inside an engine visibility window: " + item);
        }
        assertEquals(items.size(), jdbc.queryForObject("SELECT count(*) FROM plan_item", Integer.class));
        assertTrue(((String) plan.get("export")).startsWith("file:"), "plan exported to the local folder");
    }
}
