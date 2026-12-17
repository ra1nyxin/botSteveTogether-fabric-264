package rainyxin.botstevetogether.inventory;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** Stack-preserving insertion. The caller owns and must persist the returned remainder. */
public final class ContainerInsertion {
    private ContainerInsertion() {}

    public static boolean canInsert(Container destination, ItemStack offered) {
        if (offered.isEmpty()) return false;
        for (int slot = 0; slot < destination.getContainerSize(); slot++) {
            if (!destination.canPlaceItem(slot, offered)) continue;
            ItemStack existing = destination.getItem(slot);
            if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, offered)) continue;
            int limit = Math.min(offered.getMaxStackSize(), destination.getMaxStackSize(offered));
            if (existing.getCount() < limit) return true;
        }
        return false;
    }

    public static ItemStack insert(Container destination, ItemStack offered) {
        ItemStack remaining = offered.copy();
        if (remaining.isEmpty()) return remaining;

        boolean changed = false;
        for (int pass = 0; pass < 2 && !remaining.isEmpty(); pass++) {
            for (int slot = 0; slot < destination.getContainerSize() && !remaining.isEmpty(); slot++) {
                ItemStack existing = destination.getItem(slot);
                if (!destination.canPlaceItem(slot, remaining)) continue;
                if (pass == 0 && (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, remaining))) continue;
                if (pass == 1 && !existing.isEmpty()) continue;

                int limit = Math.min(remaining.getMaxStackSize(), destination.getMaxStackSize(remaining));
                int available = Math.max(0, limit - existing.getCount());
                int moved = Math.min(remaining.getCount(), available);
                if (moved == 0) continue;

                if (existing.isEmpty()) {
                    destination.setItem(slot, remaining.copyWithCount(moved));
                } else {
                    ItemStack replacement = existing.copy();
                    replacement.grow(moved);
                    destination.setItem(slot, replacement);
                }
                remaining.shrink(moved);
                changed = true;
            }
        }
        if (changed) destination.setChanged();
        return remaining;
    }
}
