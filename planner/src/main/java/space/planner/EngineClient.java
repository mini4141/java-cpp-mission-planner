package space.planner;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import jakarta.annotation.PreDestroy;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;
import space.planner.grpc.EngineGrpc;
import space.planner.grpc.TrackPoint;
import space.planner.grpc.VisibilityRequest;
import space.planner.grpc.VisibilityResponse;

/** REQ-002: the one gRPC call from the Java planner to the C++ orbit engine. */
@Component
public class EngineClient {

    public record Window(long start, long end, double maxElevationDeg) {}

    public record Track(long epochS, double lat, double lon) {}

    private final ManagedChannel channel;
    private final EngineGrpc.EngineBlockingStub stub;
    private final double minElevationDeg;

    public EngineClient(PlannerProperties props) {
        ManagedChannelBuilder<?> builder = ManagedChannelBuilder.forTarget(props.engine().addr());
        if (!props.engine().tls()) {
            builder.usePlaintext();
        }
        this.channel = builder.build();
        this.stub = EngineGrpc.newBlockingStub(channel);
        this.minElevationDeg = props.minElevationDeg();
    }

    public List<Window> visibility(double lat, double lon, Instant from, Instant to) {
        return call(lat, lon, from, to, false).getWindowsList().stream()
                .map(w -> new Window(w.getStartEpochS(), w.getEndEpochS(), w.getMaxElevationDeg()))
                .toList();
    }

    public List<Track> track(Instant from, Instant to, int stepS) {
        VisibilityRequest req = VisibilityRequest.newBuilder()
                .setFromEpochS(from.getEpochSecond()).setToEpochS(to.getEpochSecond())
                .setIncludeTrack(true).setTrackStepS(stepS).build();
        return stub.withDeadlineAfter(20, TimeUnit.SECONDS).visibility(req).getTrackList().stream()
                .map((TrackPoint p) -> new Track(p.getEpochS(), p.getLatDeg(), p.getLonDeg()))
                .toList();
    }

    private VisibilityResponse call(double lat, double lon, Instant from, Instant to, boolean track) {
        VisibilityRequest req = VisibilityRequest.newBuilder()
                .setLatDeg(lat).setLonDeg(lon)
                .setFromEpochS(from.getEpochSecond()).setToEpochS(to.getEpochSecond())
                .setMinElevationDeg(minElevationDeg).setIncludeTrack(track).build();
        return stub.withDeadlineAfter(20, TimeUnit.SECONDS).visibility(req);
    }

    @PreDestroy
    void close() {
        channel.shutdown();
    }
}
