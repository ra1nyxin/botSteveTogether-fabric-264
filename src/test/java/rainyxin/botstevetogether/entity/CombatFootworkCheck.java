package rainyxin.botstevetogether.entity;

public final class CombatFootworkCheck {
    public static void main(String[] args) {
        var left = CombatFootwork.choose(1, 0, 1, 10);
        var right = CombatFootwork.choose(1, 0, -1, 10);
        check(left != null && right != null && left.x() > 0 && right.x() > 0);
        check(left.z() > 0 && right.z() < 0);
        check(CombatFootwork.choose(5, 0, 1, 10) == null);
        check(CombatFootwork.choose(1, 0, 1, 3) == null);
        check(CombatFootwork.choose(0, 0, 1, 10) == null);
        check(CombatFootwork.choose(1, 0, 0, 10) == null);
    }
    private static void check(boolean condition) { if (!condition) throw new AssertionError(); }
}
