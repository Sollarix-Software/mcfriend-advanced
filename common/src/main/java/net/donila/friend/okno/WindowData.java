package net.donila.friend.okno;

import com.mojang.authlib.GameProfile;
import java.util.Arrays;
import java.util.function.IntFunction;
import net.donila.friend.mixin.SynchedEntityDataAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.syncher.SynchedEntityData.DataItem;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

final class WindowData {
    private WindowData() {}

    static Iterable<DataItem<?>> all(Entity entity) {
        var items = ((SynchedEntityDataAccess)entity.getEntityData()).mcfriend$all();
        return Arrays.asList(items);
    }

    static IntFunction<DataItem<?>> lookup(Entity entity) {
        var items = ((SynchedEntityDataAccess)entity.getEntityData()).mcfriend$all();
        return id -> id < items.length ? items[id] : null;
    }

    static Object serializer(DataItem<?> item) {
        return item.getAccessor().serializer();
    }

    static void write(FriendlyByteBuf buf, DataValue<?> value) {
        value.write((RegistryFriendlyByteBuf)buf);
    }

    static DataValue<?> value(FriendlyByteBuf buf, int index) {
        return DataValue.read((RegistryFriendlyByteBuf)buf, index);
    }

    static void write(FriendlyByteBuf buf, ItemStack stack) {
        ItemStack.OPTIONAL_STREAM_CODEC.encode((RegistryFriendlyByteBuf)buf, stack);
    }

    static ItemStack item(FriendlyByteBuf buf) {
        return ItemStack.OPTIONAL_STREAM_CODEC.decode((RegistryFriendlyByteBuf)buf);
    }

    static void write(FriendlyByteBuf buf, GameProfile profile) {
        ByteBufCodecs.GAME_PROFILE.encode((RegistryFriendlyByteBuf)buf, profile);
    }

    static GameProfile profile(FriendlyByteBuf buf) {
        return ByteBufCodecs.GAME_PROFILE.decode((RegistryFriendlyByteBuf)buf);
    }
}
