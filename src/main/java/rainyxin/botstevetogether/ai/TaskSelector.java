package rainyxin.botstevetogether.ai;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Chooses among already validated and reachable tasks. Costs are route lengths in blocks. */
public final class TaskSelector {
    private static final double SWITCH_PENALTY = 4.0;

    private TaskSelector() {}

    public enum Priority {
        EMERGENCY, COMBAT, RECOVERY, ROUTINE
    }

    public record Candidate(String id, Priority priority, double routeLength) {
        public Candidate {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(priority, "priority");
            if (id.isBlank() || !Double.isFinite(routeLength) || routeLength < 0) {
                throw new IllegalArgumentException("Invalid task candidate");
            }
        }
    }

    /** Urgency always beats distance; within a tier, prefer a shorter route with hysteresis. */
    public static Optional<Candidate> choose(List<Candidate> candidates, String currentId) {
        Objects.requireNonNull(candidates, "candidates");
        return candidates.stream().min(Comparator
                .comparing(Candidate::priority)
                .thenComparingDouble(candidate -> candidate.routeLength()
                        + (Objects.equals(candidate.id(), currentId) ? 0 : SWITCH_PENALTY))
                .thenComparing(Candidate::id));
    }
}
