package rainyxin.botstevetogether.entity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Conservatively identifies a bounded connected group of logs with natural foliage. */
final class TreeSafety {
    private static final int MAX_LOGS = 256;
    enum Kind { LOG, NATURAL_LEAF, LEAF, GRASS, DIRT, AIR, OTHER, UNLOADED }
    private TreeSafety() {}

    static List<BlockPos> inspect(Level level, BlockPos start) {
        return inspect(pos -> classify(level, pos), start);
    }

    private static Kind classify(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return Kind.UNLOADED;
        BlockState state = level.getBlockState(pos);
        if (state.is(BlockTags.LOGS)) return Kind.LOG;
        if (state.is(BlockTags.LEAVES)) return !state.hasProperty(LeavesBlock.PERSISTENT)
                || !state.getValue(LeavesBlock.PERSISTENT) ? Kind.NATURAL_LEAF : Kind.LEAF;
        if (state.is(Blocks.GRASS_BLOCK)) return Kind.GRASS;
        if (state.is(BlockTags.DIRT)) return Kind.DIRT;
        return state.isAir() ? Kind.AIR : Kind.OTHER;
    }

    static List<BlockPos> inspect(Function<BlockPos, Kind> blocks, BlockPos start) {
        if (blocks.apply(start) != Kind.LOG) return List.of();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> pending = new ArrayDeque<>();
        pending.add(start.immutable());
        boolean naturalLeaves = false;
        while (!pending.isEmpty()) {
            BlockPos pos = pending.removeFirst();
            if (!seen.add(pos)) continue;
            if (seen.size() > MAX_LOGS || Math.abs(pos.getX() - start.getX()) > 12
                    || Math.abs(pos.getZ() - start.getZ()) > 12 || Math.abs(pos.getY() - start.getY()) > 32)
                return List.of();
            Kind ground = blocks.apply(pos.below());
            if (ground != Kind.LOG && ground != Kind.AIR && ground != Kind.GRASS && ground != Kind.DIRT
                    && ground != Kind.LEAF && ground != Kind.NATURAL_LEAF) return List.of();
            for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
                if (x == 0 && y == 0 && z == 0) continue;
                BlockPos neighbor = pos.offset(x, y, z);
                Kind kind = blocks.apply(neighbor);
                if (kind == Kind.UNLOADED) return List.of();
                if (kind == Kind.LOG && !seen.contains(neighbor)) pending.addLast(neighbor);
                if (kind == Kind.NATURAL_LEAF) naturalLeaves = true;
            }
        }
        if (!naturalLeaves) return List.of();
        int lowest = seen.stream().mapToInt(BlockPos::getY).min().orElseThrow();
        for (BlockPos pos : seen) {
            if (pos.getY() != lowest) continue;
            Kind ground = blocks.apply(pos.below());
            if (ground != Kind.AIR && ground != Kind.GRASS && ground != Kind.DIRT) return List.of();
        }
        return new ArrayList<>(seen);
    }
}
