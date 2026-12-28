package net.donila.friend.okno;

import com.mojang.authlib.GameProfile;
import java.util.function.IntFunction;
import net.donila.friend.mixin.SynchedEntityDataAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.syncher.SynchedEntityData.DataItem;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

final class WindowData {
    private WindowData() {}

    static Iterable<DataItem<?>> all(Entity entity) {
        var items = ((SynchedEntityDataAccess)entity.getEntityData()).mcfriend$all();
        return items.values();
    }

    static IntFunction<DataItem<?>> lookup(Entity entity) {
        var items = ((SynchedEntityDataAccess)entity.getEntityData()).mcfriend$all();
        return items::get;
    }

    static Object serializer(DataItem<?> item) {
        return item.getAccessor().getSerializer();
    }

    static void write(FriendlyByteBuf buf, DataValue<?> value) {
        value.write(buf);
    }

    static DataValue<?> value(FriendlyByteBuf buf, int index) {
        return DataValue.read(buf, index);
    }

    static void write(FriendlyByteBuf buf, ItemStack stack) {
        buf.writeItem(stack);
    }

    static ItemStack item(FriendlyByteBuf buf) {
        return buf.readItem();
    }

    static void write(FriendlyByteBuf buf, GameProfile profile) {
        buf.writeGameProfile(profile);
    }

    static GameProfile profile(FriendlyByteBuf buf) {
        return buf.readGameProfile();
    }
}
