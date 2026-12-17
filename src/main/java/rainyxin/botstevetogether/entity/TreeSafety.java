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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Finds a bounded connected batch of non-cherry logs without loading chunks. */
final class TreeSafety {
    private static final int MAX_LOGS = 256;
    private static final Set<Block> ALLOWED_LOGS = Set.of(
            Blocks.OAK_LOG, Blocks.SPRUCE_LOG, Blocks.BIRCH_LOG, Blocks.JUNGLE_LOG,
            Blocks.ACACIA_LOG, Blocks.DARK_OAK_LOG, Blocks.PALE_OAK_LOG,
            Blocks.MANGROVE_LOG, Blocks.POPLAR_LOG);
    enum Kind { LOG, PROTECTED, OTHER, UNLOADED }
    private TreeSafety() {}

    static boolean isProtected(BlockState state) {
        return state.is(Blocks.CHERRY_LOG) || state.is(Blocks.CHERRY_WOOD)
                || state.is(Blocks.STRIPPED_CHERRY_LOG) || state.is(Blocks.STRIPPED_CHERRY_WOOD)
                || state.is(Blocks.CHERRY_PLANKS)
                || (!isWorkable(state) && (state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS)
                    || state.is(BlockTags.WOODEN_FENCES) || state.is(BlockTags.FENCE_GATES)
                    || state.is(BlockTags.WOODEN_STAIRS) || state.is(BlockTags.WOODEN_SLABS)));
    }
    static boolean isWorkable(BlockState state) {
        return ALLOWED_LOGS.contains(state.getBlock());
    }

    static List<BlockPos> inspect(Level level, BlockPos start) {
        return inspect(pos -> {
            if (!level.hasChunkAt(pos)) return Kind.UNLOADED;
            BlockState state = level.getBlockState(pos);
            if (isProtected(state)) return Kind.PROTECTED;
            return isWorkable(state) ? Kind.LOG : Kind.OTHER;
        }, start);
    }

    static List<BlockPos> inspect(Function<BlockPos, Kind> blocks, BlockPos start) {
        if (blocks.apply(start) != Kind.LOG) return List.of();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> pending = new ArrayDeque<>();
        pending.add(start.immutable());
        while (!pending.isEmpty() && seen.size() < MAX_LOGS) {
            BlockPos pos = pending.removeFirst();
            if (seen.contains(pos) || Math.abs(pos.getX() - start.getX()) > 12
                    || Math.abs(pos.getZ() - start.getZ()) > 12 || Math.abs(pos.getY() - start.getY()) > 32
                    || blocks.apply(pos) != Kind.LOG) continue;
            seen.add(pos);
            for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
                if (x != 0 || y != 0 || z != 0) {
                    BlockPos next = pos.offset(x, y, z);
                    if (!seen.contains(next) && blocks.apply(next) == Kind.LOG) pending.addLast(next);
                }
            }
        }
        return new ArrayList<>(seen);
    }
}
