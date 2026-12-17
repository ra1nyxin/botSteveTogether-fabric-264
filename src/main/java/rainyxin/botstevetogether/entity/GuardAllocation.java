package rainyxin.botstevetogether.entity;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Counts exclude the guard being assigned, so ties keep its current target. */
final class GuardAllocation {
    record Candidate<T>(T target, int otherGuards, double distance, boolean current) {}
    private GuardAllocation() {}
    static <T> Optional<Candidate<T>> choose(List<Candidate<T>> candidates) {
        return candidates.stream().min(Comparator.<Candidate<T>>comparingInt(Candidate::otherGuards)
                .thenComparing(c -> !c.current()).thenComparingDouble(Candidate::distance));
    }
}
