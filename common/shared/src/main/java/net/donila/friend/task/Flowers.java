package net.donila.friend.task;
import net.donila.friend.platform.ResourceIds;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.donila.friend.drop.Drops;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class Flowers extends FlowerQueue<ResourceLocation> {
    public static ResourceLocation kind(ItemStack what) {
        ResourceLocation name = BuiltInRegistries.ITEM.getKey(what.getItem());
        if (!"minecraft".equals(name.getNamespace())) {
            return null;
        }

        String path = name.getPath();
        return !Lines.FLOWERS_USUALLY.contains(path) && !Lines.FLOWERS_SPECIAL.contains(path) ? null : Lines.flower(path);
    }

    ResourceLocation flower(String name) { return Lines.flower(name); }
    ResourceLocation kindOf(Drops.Taken take) { return kind(take.what()); }
    ResourceLocation kindOf(Gift gift) { return gift.kind(); }
    ResourceLocation kindOf(Choice choice) { return choice.kind(); }
    void met(BoryaEntity who, ResourceLocation kind) { who.met().met(kind); }
    int seen(BoryaEntity who, ResourceLocation kind) { return who.met().met2(kind); }
    String name(ResourceLocation kind) { return flowerName(kind); }
    private static String flowerName(ResourceLocation kind) { return kind.getPath().substring("flower_".length()); }
    public static int faceSkin(ResourceLocation kind) { return expression(flowerName(kind)); }

    Gift gift(Drops.Taken take, ResourceLocation kind, long now, long until) {
        return new Gift(take.what().copyWithCount(1), kind, now - take.age(), now, take.from(), until);
    }

    void nearby(BoryaEntity who, java.util.function.BiConsumer<ResourceLocation, Integer> found) {
        for (ItemEntity lying : who.level()
            .getEntitiesOfClass(ItemEntity.class, who.getBoundingBox().inflate(10.0), e -> e.isAlive() && e.getOwner() instanceof Player)) {
            found.accept(kind(lying.getItem()), lying.getAge());
        }
    }

    Choice special(ResourceLocation kind, int number) {
        return new Choice(kind, Set.of("раз " + number), new ItemStack((ItemLike)BuiltInRegistries.ITEM.get(ResourceIds.vanilla(name(kind)))));
    }

    Choice choice(ResourceLocation kind, Set<String> marks, Gift first) {
        return new Choice(kind, marks, first.what());
    }

    public void save(CompoundTag tag) {
        CompoundTag ts = new CompoundTag();
        CompoundTag o = new CompoundTag();
        ts.putInt("Сказано", this.said);
        ts.putLong("ФразаВ", this.phraseIn);

        for (Entry<ResourceLocation, Integer> one : this.special.entrySet()) {
            o.putInt(one.getKey().toString(), one.getValue());
        }

        ts.put("Особые", o);
        tag.put("Цветы", ts);
    }

    public void load(CompoundTag tag) {
        CompoundTag ts = tag.getCompound("Цветы");
        CompoundTag o = ts.getCompound("Особые");
        this.said = ts.getInt("Сказано");
        this.phraseIn = ts.contains("ФразаВ") ? ts.getLong("ФразаВ") : -4611686018427387904L;
        this.special.clear();

        for (String key : o.getAllKeys()) {
            ResourceLocation kind = ResourceLocation.tryParse(key);
            if (kind != null) {
                this.special.put(kind, o.getInt(key));
            }
        }
    }

    record Choice(ResourceLocation kind, Set<String> exists, ItemStack inHand) {
    }

    record Gift(ItemStack what, ResourceLocation kind, long throwName, long take, Player offFrom, long to) {
    }
}
