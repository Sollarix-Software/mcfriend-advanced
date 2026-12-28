/*
 * Порт 1.21.1 -> 1.16.5 (yarn), сверено javap по Items:
 * - Items.GOAT_HORN (1.19+) и Items.SPYGLASS (1.17+) в 1.16.5 НЕТ:
 *   «ворчит на тебя» -> BELL (звучащий предмет, ближайший к рогу), «издали» -> ENDER_EYE (смотрящий предмет).
 *   Остальные иконки существуют в 1.16.5 без замен.
 * - ItemStack.copyWithCount(1) -> copy() + setCount(1) (хелпер один); ItemEntity.getItem -> getStack;
 *   getOffhandItem/getMainHandItem -> getOffHandStack/getMainHandStack.
 */
package net.donila.friend.okno;

import java.util.function.Function;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Crafts;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public final class TaskLine {
    public static final int WITHOUT = 0;
    public static final int HEART = 1;
    public static final int LIGHTNING = 2;
    private TaskLine() {
    }

    static TaskLine.Manner thing2(String lines, Item what) {
        return new TaskLine.Manner(lines, b -> new ItemStack(what), 0);
    }

    /** Дело без значка: то же, что показывается для незнакомого дела, но с переводимой строкой. */
    static TaskLine.Manner withoutIcon(String lines) {
        return new TaskLine.Manner(lines, b -> ItemStack.EMPTY, 0);
    }

    static TaskLine.Manner inLeftSide(String lines) {
        return new TaskLine.Manner(lines, b -> one(b.getOffHandStack()), 0);
    }

    static TaskLine.Manner makes(String lines, Item usually) {
        return new TaskLine.Manner(lines, b -> {
            ItemStack what = b.tasks().current() instanceof Crafts m ? m.master() : ItemStack.EMPTY;
            return what.isEmpty() ? new ItemStack(usually) : one(what);
        }, 0);
    }

    /* ItemStack.copyWithCount(1) в 1.16.5 нет: копия + setCount. */
    private static ItemStack one(ItemStack thing2) {
        ItemStack copies = thing2.copy();
        copies.setCount(1);
        return copies;
    }

    static ItemStack throwName3(BoryaEntity b) {
        ItemEntity e = b.throwMe();
        return e != null && e.isAlive() ? one(e.getStack()) : one(b.getMainHandStack());
    }

    public static TaskLine.Task from(BoryaEntity who) {
        return TaskLabels.from(who);
    }

    static ItemStack stack(Item item) { return new ItemStack(item); }
    static ItemStack empty() { return ItemStack.EMPTY; }
    static Manner special(String text, int symbol) { return new Manner(text, b -> ItemStack.EMPTY, symbol); }

    static Item item(String name) {
        switch (name) {
            case "CHEST": return Items.CHEST;
            case "CLOCK": return Items.CLOCK;
            case "COBBLESTONE": return Items.COBBLESTONE;
            case "COMPASS": return Items.COMPASS;
            case "COOKED_BEEF": return Items.COOKED_BEEF;
            case "CRAFTING_TABLE": return Items.CRAFTING_TABLE;
            case "DIRT": return Items.DIRT;
            case "FURNACE": return Items.FURNACE;
            case "GOAT_HORN": return Items.BELL;
            case "GUNPOWDER": return Items.GUNPOWDER;
            case "IRON_BOOTS": return Items.IRON_BOOTS;
            case "IRON_CHESTPLATE": return Items.IRON_CHESTPLATE;
            case "IRON_HELMET": return Items.IRON_HELMET;
            case "IRON_HOE": return Items.IRON_HOE;
            case "IRON_INGOT": return Items.IRON_INGOT;
            case "IRON_LEGGINGS": return Items.IRON_LEGGINGS;
            case "IRON_PICKAXE": return Items.IRON_PICKAXE;
            case "IRON_SWORD": return Items.IRON_SWORD;
            case "LILY_PAD": return Items.LILY_PAD;
            case "MAP": return Items.MAP;
            case "OAK_DOOR": return Items.OAK_DOOR;
            case "OAK_LOG": return Items.OAK_LOG;
            case "OAK_PLANKS": return Items.OAK_PLANKS;
            case "OAK_SAPLING": return Items.OAK_SAPLING;
            case "RABBIT_FOOT": return Items.RABBIT_FOOT;
            case "RAW_IRON": return Items.IRON_ORE;
            case "RED_BED": return Items.RED_BED;
            case "SHIELD": return Items.SHIELD;
            case "SPYGLASS": return Items.ENDER_EYE;
            case "TORCH": return Items.TORCH;
            case "WATER_BUCKET": return Items.WATER_BUCKET;
            case "WHEAT": return Items.WHEAT;
            case "WOODEN_AXE": return Items.WOODEN_AXE;
            case "WOODEN_HOE": return Items.WOODEN_HOE;
            case "WOODEN_PICKAXE": return Items.WOODEN_PICKAXE;
            case "WOODEN_SHOVEL": return Items.WOODEN_SHOVEL;
            case "WOODEN_SWORD": return Items.WOODEN_SWORD;
            case "WRITABLE_BOOK": return Items.WRITABLE_BOOK;
            default: throw new IllegalArgumentException(name);
        }
    }

    public record Task(String lines, ItemStack icon, int special2) {
    }

    record Manner(String lines, Function<BoryaEntity, ItemStack> icon, int special2) {
    }
}