package rainyxin.botstevetogether.entity;

public final class TeleportRulesCheck {
    public static void main(String[] args) {
        check(!TeleportRules.needsReturn(true, 0));
        check(!TeleportRules.needsReturn(true, 10000));
        check(TeleportRules.needsReturn(true, 10000.01));
        check(TeleportRules.needsReturn(false, 0));
    }
    private static void check(boolean condition) { if (!condition) throw new AssertionError(); }
}
