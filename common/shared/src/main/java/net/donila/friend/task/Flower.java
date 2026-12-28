package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

import net.minecraft.tags.ItemTags;

public final class Flower extends FlowerReaction {
    static boolean flower(BoryaEntity who) { return who.getOffhandItem().is(ItemTags.FLOWERS); }
}
