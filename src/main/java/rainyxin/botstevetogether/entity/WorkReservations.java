package rainyxin.botstevetogether.entity;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Per-world leases prevent two workers from working the same blocks. */
final class WorkReservations {
    private static final long LEASE_TICKS = 400;
    private static final Map<Level, WorkReservations> WORLDS = new WeakHashMap<>();
    private record Lease(UUID owner, long expires) {}
    private final Map<BlockPos, Lease> leases = new HashMap<>();
    private long nextPrune;

    static synchronized WorkReservations forLevel(Level level) {
        return WORLDS.computeIfAbsent(level, ignored -> new WorkReservations());
    }
    synchronized boolean canClaim(Collection<BlockPos> positions, UUID owner, long now) {
        if (now >= nextPrune) {
            leases.values().removeIf(lease -> lease.expires() <= now);
            nextPrune = now + 200;
        }
        for (BlockPos pos : positions) {
            Lease lease = leases.get(pos);
            if (lease != null && lease.expires() > now && !lease.owner().equals(owner)) return false;
        }
        return true;
    }
    synchronized boolean claim(Collection<BlockPos> positions, UUID owner, long now) {
        if (!canClaim(positions, owner, now)) return false;
        for (BlockPos pos : positions) leases.put(pos.immutable(), new Lease(owner, now + LEASE_TICKS));
        return true;
    }
    synchronized void release(Collection<BlockPos> positions, UUID owner) {
        for (BlockPos pos : positions) {
            Lease lease = leases.get(pos);
            if (lease != null && lease.owner().equals(owner)) leases.remove(pos);
        }
    }
    synchronized void releaseAll(UUID owner) {
        leases.values().removeIf(lease -> lease.owner().equals(owner));
    }
}
