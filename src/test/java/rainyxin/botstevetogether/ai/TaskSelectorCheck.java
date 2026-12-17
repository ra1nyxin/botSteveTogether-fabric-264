package rainyxin.botstevetogether.ai;

import java.util.List;
import static rainyxin.botstevetogether.ai.TaskSelector.*;

public final class TaskSelectorCheck {
    public static void main(String[] args) {
        var wood = new Candidate("wood", Priority.ROUTINE, 3);
        var drop = new Candidate("drop", Priority.ROUTINE, 8);
        var enemy = new Candidate("enemy", Priority.COMBAT, 30);
        check(choose(List.of(wood, drop), null).orElseThrow().equals(wood));
        check(choose(List.of(wood, drop), "drop").orElseThrow().equals(wood));
        check(choose(List.of(new Candidate("wood", Priority.ROUTINE, 5), drop), "drop").orElseThrow().equals(drop));
        check(choose(List.of(wood, enemy), "wood").orElseThrow().equals(enemy));
        check(choose(List.of(), null).isEmpty());
        try {
            new Candidate("bad", Priority.ROUTINE, Double.NaN);
            throw new AssertionError("NaN must be rejected");
        } catch (IllegalArgumentException expected) { }
    }

    private static void check(boolean value) {
        if (!value) throw new AssertionError();
    }
}
