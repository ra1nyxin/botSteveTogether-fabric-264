package rainyxin.botstevetogether.entity;

import java.util.HashMap;
import net.minecraft.core.BlockPos;
import static rainyxin.botstevetogether.entity.TreeSafety.Kind.*;

public final class TreeSafetyCheck {
    public static void main(String[] args) {
        var blocks = new HashMap<BlockPos, TreeSafety.Kind>();
        var root = new BlockPos(0, 0, 0);
        blocks.put(root, LOG);
        blocks.put(root.above(), LOG);
        blocks.put(root.above(2), NATURAL_LEAF);
        blocks.put(root.below(), GRASS);
        java.util.function.Function<BlockPos, TreeSafety.Kind> query = p -> blocks.getOrDefault(p, AIR);
        check(TreeSafety.inspect(query, root).size() == 2);
        blocks.put(root.below(), DIRT);
        check(TreeSafety.inspect(query, root).size() == 2);
        blocks.put(root.below(), OTHER);
        check(TreeSafety.inspect(query, root).isEmpty());
        blocks.put(root.below(), AIR);
        check(TreeSafety.inspect(query, root).size() == 2);
        blocks.put(root.above(2), LEAF);
        check(TreeSafety.inspect(query, root).isEmpty());
        blocks.put(root.above(2), NATURAL_LEAF);
        blocks.put(root.east(), UNLOADED);
        check(TreeSafety.inspect(query, root).isEmpty());
        blocks.put(root.east(), LOG);
        blocks.put(root.east().below(), OTHER);
        check(TreeSafety.inspect(query, root).isEmpty());
    }
    private static void check(boolean condition) { if (!condition) throw new AssertionError(); }
}
