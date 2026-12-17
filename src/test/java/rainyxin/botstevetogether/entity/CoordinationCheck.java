package rainyxin.botstevetogether.entity;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;

public final class CoordinationCheck {
    public static void main(String[] args) {
        var reservations = new WorkReservations();
        var a = new BlockPos(0, 0, 0);
        var b = new BlockPos(1, 0, 0);
        var c = new BlockPos(2, 0, 0);
        var first = UUID.randomUUID();
        var second = UUID.randomUUID();
        check(reservations.claim(List.of(a, b), first, 0));
        check(!reservations.claim(List.of(b, c), second, 1));
        check(reservations.claim(List.of(c), second, 1));
        reservations.release(List.of(a, b), second);
        check(!reservations.claim(List.of(a), second, 2));
        reservations.release(List.of(a, b), first);
        check(reservations.claim(List.of(a), second, 2));
        check(reservations.claim(List.of(c), first, 402));
        reservations.releaseAll(first);
        check(reservations.claim(List.of(c), second, 403));

        int[] counts = {0, 0};
        for (int i = 0; i < 10; i++) {
            var selected = GuardAllocation.choose(List.of(
                    new GuardAllocation.Candidate<>(0, counts[0], 5, false),
                    new GuardAllocation.Candidate<>(1, counts[1], 7, false))).orElseThrow();
            counts[selected.target()]++;
        }
        check(counts[0] == 5 && counts[1] == 5);
        var stable = GuardAllocation.choose(List.of(
                new GuardAllocation.Candidate<>(0, 4, 10, true),
                new GuardAllocation.Candidate<>(1, 4, 1, false))).orElseThrow();
        check(stable.target() == 0);
        var rebalance = GuardAllocation.choose(List.of(
                new GuardAllocation.Candidate<>(0, 8, 1, true),
                new GuardAllocation.Candidate<>(1, 1, 10, false))).orElseThrow();
        check(rebalance.target() == 1);
    }
    private static void check(boolean condition) { if (!condition) throw new AssertionError(); }
}
