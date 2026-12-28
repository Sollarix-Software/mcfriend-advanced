package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.BoryaSkills;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class MineTorches extends TorchInventory {
    private final BoryaEntity who;
    private final SimpleContainer staged = new SimpleContainer(BoryaSkills.bagSlots());

    MineTorches(BoryaEntity who) {
        this.who = who;
        stage();
    }

    private static Part part(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.getItem() == Items.COAL || stack.getItem() == Items.CHARCOAL) return Part.FUEL;
        if (stack.getItem() == Items.STICK) return Part.STICK;
        if (stack.getItem() == Items.TORCH) return Part.TORCH;
        if (WoodenThings.plank(stack)) return Part.PLANK;
        if (WoodenThings.log(stack)) return Part.LOG;
        return null;
    }

    int size() { return staged.getContainerSize(); }
    void copySlot(int i) { staged.setItem(i, who.bag().getItem(i).copy()); }
    int amount(int i) { return staged.getItem(i).getCount(); }
    Part ingredient(int i) { return part(staged.getItem(i)); }

    @Override boolean craft(Part result, int first, int second) {
        ItemStack output;
        if (result == Part.PLANK) {
            if (!(who.level() instanceof ServerLevel level)) return false;
            output = WoodenThings.plankFrom(level, staged.getItem(first));
            if (output.getCount() < 2 || part(output) != Part.PLANK) return false;
        } else {
            output = new ItemStack(result == Part.STICK ? Items.STICK : Items.TORCH, 4);
        }
        staged.removeItem(first, 1);
        if (second >= 0) staged.removeItem(second, 1);
        return staged.addItem(output).isEmpty();
    }

    void updateSlot(int i) {
        if (!ItemStack.matches(who.bag().getItem(i), staged.getItem(i))) who.bag().setItem(i, staged.getItem(i));
    }
    void changed() { who.bag().setChanged(); }
}
