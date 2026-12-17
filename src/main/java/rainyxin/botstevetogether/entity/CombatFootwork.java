package rainyxin.botstevetogether.entity;

/** Computes a short retreat and sidestep relative to an opponent. */
final class CombatFootwork {
    record Offset(double x, double z) {}
    private CombatFootwork() {}

    static Offset choose(double dx, double dz, int side, int attackCooldown) {
        double distance = Math.hypot(dx, dz);
        if (distance < 0.1 || distance > 3.4 || attackCooldown <= 3 || (side != 1 && side != -1)) return null;
        dx /= distance;
        dz /= distance;
        double retreat = distance < 2.2 ? 1.2 : 0.25;
        return new Offset(dx * retreat - dz * side * 1.5, dz * retreat + dx * side * 1.5);
    }
}
