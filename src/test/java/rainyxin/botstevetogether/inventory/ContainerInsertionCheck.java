package rainyxin.botstevetogether.inventory;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;

public final class ContainerInsertionCheck {
    public static void main(String[] args) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Items.DIAMOND.builtInRegistryHolder().bindComponents(net.minecraft.core.component.DataComponentMap.builder()
                .set(DataComponents.MAX_STACK_SIZE, 64).build());
        SimpleContainer destination = new SimpleContainer(2);
        destination.setItem(0, new ItemStack(Items.DIAMOND, 60));
        ItemStack offered = new ItemStack(Items.DIAMOND, 70);
        ItemStack remaining = ContainerInsertion.insert(destination, offered);
        check(destination.getItem(0).getCount() == 64, "merge first");
        check(destination.getItem(1).getCount() == 64, "fill empty slot");
        check(remaining.getCount() == 2 && offered.getCount() == 70, "remainder and source");
        check(!ContainerInsertion.canInsert(destination, remaining), "full destination");
        ItemStack named = new ItemStack(Items.DIAMOND, 1);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("different"));
        destination.setItem(1, new ItemStack(Items.DIAMOND, 10));
        check(!ContainerInsertion.canInsert(destination, named), "components must match");
        ItemStack result = ContainerInsertion.insert(destination, named);
        check(result.getCount() == 1 && destination.getItem(1).getCount() == 10, "no mixed components");
        destination.setItem(1, ItemStack.EMPTY);
        check(ContainerInsertion.insert(destination, named).isEmpty(), "empty slot accepts named item");
        check(ItemStack.isSameItemSameComponents(destination.getItem(1), named), "components retained");
    }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
