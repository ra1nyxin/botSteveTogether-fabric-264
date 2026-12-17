package rainyxin.botstevetogether.entity;

final class TeleportRules {
    private static final double MAX_DISTANCE_SQUARED = 100.0 * 100.0;
    private TeleportRules() {}
    static boolean needsReturn(boolean sameDimension, double distanceSquared) {
        return !sameDimension || distanceSquared > MAX_DISTANCE_SQUARED;
    }
}
