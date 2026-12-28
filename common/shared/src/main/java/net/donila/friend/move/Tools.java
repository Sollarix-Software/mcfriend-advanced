package net.donila.friend.move;

import net.donila.friend.platform.GameCompat;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public final class Tools extends ToolKit<ItemStack, BlockState> {
    public static final Tools BARE = new Tools(0.0);

    private Tools(double efficiency) { super(efficiency); }

    public static Tools of(ItemStack hand, Container bag, double efficiency) {
        return of(hand, bag, efficiency, stack -> true);
    }

    public static Tools of(ItemStack hand, Container bag, double efficiency, Predicate<ItemStack> may) {
        Tools tools = new Tools(efficiency);
        tools.collect(hand, bag == null ? 0 : bag.getContainerSize(), i -> bag.getItem(i), may);
        return tools;
    }

    public static Tools of(List<ItemStack> stacks, double efficiency) {
        Tools tools = new Tools(efficiency);
        for (ItemStack stack : stacks) tools.add(stack);
        return tools;
    }

    @Override boolean empty(ItemStack stack) { return stack.isEmpty(); }
    @Override boolean same(ItemStack a, ItemStack b) { return GameCompat.same(a, b); }
    @Override ItemStack copy(ItemStack stack) { return stack.copy(); }
    @Override ItemStack bare() { return ItemStack.EMPTY; }
    @Override Object item(ItemStack stack) { return stack.getItem(); }
    @Override boolean mines(BlockState state, ItemStack tool) { return Breaking.withMines(state, tool); }
    @Override double cost(BlockState state, ItemStack tool, double efficiency) {
        return Breaking.perHardness(state, tool, efficiency, 1.0, true);
    }

    @Override public ItemStack best(BlockState state) { return super.best(state); }
}
