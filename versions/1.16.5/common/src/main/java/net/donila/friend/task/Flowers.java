/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;
import net.donila.friend.shim.ServerValues;
import net.donila.friend.shim.ItemOwner;
import net.donila.friend.shim.Stacks;
import java.util.Map;
import java.util.Set;
import net.donila.friend.drop.Drops;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;

import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.Identifier;

public final class Flowers extends FlowerQueue<Identifier> {
    public static Identifier kind(ItemStack what) {
        Identifier name = Registry.ITEM.getId(what.getItem());
        if (!"minecraft".equals(name.getNamespace())) {
            return null;
        }
        String path = name.getPath();
        return Lines.FLOWERS_USUALLY.contains(path) || Lines.FLOWERS_SPECIAL.contains(path) ? Lines.flower(path) : null;
    }

    Identifier flower(String name) { return Lines.flower(name); }
    Identifier kindOf(Drops.Taken take) { return kind(take.what()); }
    Identifier kindOf(Gift gift) { return gift.kind(); }
    Identifier kindOf(Choice choice) { return choice.kind(); }
    void met(BoryaEntity who, Identifier kind) { who.met().met(kind); }
    int seen(BoryaEntity who, Identifier kind) { return who.met().met2(kind); }
    String name(Identifier kind) { return flowerName(kind); }
    private static String flowerName(Identifier kind) { return kind.getPath().substring("flower_".length()); }
    public static int faceSkin(Identifier kind) { return expression(flowerName(kind)); }

    Gift gift(Drops.Taken take, Identifier kind, long now, long until) {
        return new Gift(Stacks.copyWithCount(take.what(), 1), kind, now - take.age(), now, take.from(), until);
    }

    void nearby(BoryaEntity who, java.util.function.BiConsumer<Identifier, Integer> found) {
        for (ItemEntity lying : who.getEntityWorld().getEntitiesByClass(ItemEntity.class, who.getBoundingBox().expand(10.0), e -> e.isAlive() && ItemOwner.of(e) instanceof PlayerEntity)) {
            found.accept(kind(lying.getStack()), ServerValues.age(lying));
        }
    }

    Choice special(Identifier kind, int number) {
        return new Choice(kind, Set.of("раз " + number), new ItemStack((ItemConvertible)Registry.ITEM.get(new Identifier(name(kind)))));
    }

    Choice choice(Identifier kind, Set<String> marks, Gift first) {
        return new Choice(kind, marks, first.what());
    }

    public void save(NbtCompound tag) {
        NbtCompound ts = new NbtCompound();
        NbtCompound o = new NbtCompound();
        ts.putInt("Сказано", this.said);
        ts.putLong("ФразаВ", this.phraseIn);
        for (Map.Entry<Identifier, Integer> one : this.special.entrySet()) {
            o.putInt(one.getKey().toString(), one.getValue().intValue());
        }
        ts.put("Особые", (NbtElement)o);
        tag.put("Цветы", (NbtElement)ts);
    }

    public void load(NbtCompound tag) {
        NbtCompound ts = tag.getCompound("Цветы");
        NbtCompound o = ts.getCompound("Особые");
        this.said = ts.getInt("Сказано");
        this.phraseIn = ts.contains("ФразаВ") ? ts.getLong("ФразаВ") : -4611686018427387904L;
        this.special.clear();
        for (String key : o.getKeys()) {
            Identifier kind = Identifier.tryParse((String)key);
            if (kind == null) continue;
            this.special.put(kind, o.getInt(key));
        }
    }

    record Gift(ItemStack what, Identifier kind, long throwName, long take, PlayerEntity offFrom, long to) {
    }

    record Choice(Identifier kind, Set<String> exists, ItemStack inHand) {
    }
}
