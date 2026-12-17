package rainyxin.botstevetogether.entity;

import java.util.HashMap;
import net.minecraft.core.BlockPos;
import static rainyxin.botstevetogether.entity.TreeSafety.Kind.*;

public final class TreeSafetyCheck {
    public static void main(String[] args) {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        check(TreeSafety.isProtected(net.minecraft.world.level.block.Blocks.CHERRY_LOG.defaultBlockState()));
        check(TreeSafety.isProtected(net.minecraft.world.level.block.Blocks.STRIPPED_CHERRY_LOG.defaultBlockState()));
        check(TreeSafety.isProtected(net.minecraft.world.level.block.Blocks.CHERRY_WOOD.defaultBlockState()));
        check(TreeSafety.isProtected(net.minecraft.world.level.block.Blocks.STRIPPED_CHERRY_WOOD.defaultBlockState()));
        check(TreeSafety.isProtected(net.minecraft.world.level.block.Blocks.CHERRY_PLANKS.defaultBlockState()));
        check(!TreeSafety.isProtected(net.minecraft.world.level.block.Blocks.OAK_LOG.defaultBlockState()));
        var blocks = new HashMap<BlockPos, TreeSafety.Kind>();
        var root = new BlockPos(0, 0, 0);
        blocks.put(root, LOG);
        blocks.put(root.above(), LOG);
        blocks.put(root.east(), PROTECTED);
        blocks.put(root.below(), OTHER);
        java.util.function.Function<BlockPos, TreeSafety.Kind> query = p -> blocks.getOrDefault(p, OTHER);
        check(TreeSafety.inspect(query, root).size() == 2);
        check(TreeSafety.inspect(query, root.east()).isEmpty());
        blocks.put(root.above(), UNLOADED);
        check(TreeSafety.inspect(query, root).size() == 1);
        check(!TreeSafety.inspect(query, root).contains(root.east()));
    }
    private static void check(boolean condition) { if (!condition) throw new AssertionError(); }
}
