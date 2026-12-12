package net.donila.friend.test;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.module.FriendModules;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.common.Mod;

@Mod("mcfriend_carryon_test")
public final class CarryOnTest {
    public CarryOnTest() {
        MinecraftForge.EVENT_BUS.addListener(this::register);
    }

    private void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("mcfriend_carryon_test")
            .requires(source -> source.hasPermission(4))
            .executes(context -> {
                run(context.getSource().getLevel());
                context.getSource().sendSuccess(() -> Component.literal("CI_CARRYON_ROUNDTRIP_OK"), false);
                return 1;
            }));
    }

    private static void run(ServerLevel world) throws CommandSyntaxException {
        try {
            Class.forName("tschipp.carryon.common.carry.PickupHandler");
            Class<?> data = Class.forName("tschipp.carryon.common.carry.CarryOnData");
            BoryaEntity original = ModEntities.BORYA.create(world);
            require(original != null && FriendModules.enabled("carryon"), "module initialization");
            UUID owner = UUID.randomUUID();
            require(FriendModules.canPickUp(original, owner), "new Borya may be carried before assigning a home");
            CompoundTag ownerTag = new CompoundTag();
            ownerTag.putUUID("чей", owner);
            CompoundTag home = new CompoundTag();
            home.put("Дом", ownerTag);
            original.home().load(home);
            require(FriendModules.canPickUp(original, owner), "owner may carry");
            require(!FriendModules.canPickUp(original, UUID.randomUUID()), "stranger may not carry");
            // The test jar is reobfuscated separately, so bind inherited calls to Entity.
            Entity source = original;
            source.addTag("ci_original_tag");
            Object carried = data.getConstructor(CompoundTag.class).newInstance(new CompoundTag());
            data.getMethod("setEntity", Entity.class).invoke(carried, original);
            BoryaEntity placed = (BoryaEntity)data.getMethod("getEntity", Level.class).invoke(carried, world);
            Entity restored = placed;
            require(restored != null && restored.getTags().contains("ci_original_tag"), "original data");
            require(FriendModules.canPickUp(placed, owner), "home ownership survives placement");
            require(restored.getTags().contains("mcfriend.carryon.placed"), "capture mixin marked the copy");
            FriendModules.tick(placed);
            require(!restored.getTags().contains("mcfriend.carryon.placed"), "placement acknowledged");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Carry On runtime API failed", e);
        }
    }

    private static void require(boolean passed, String stage) throws CommandSyntaxException {
        if (!passed) throw new SimpleCommandExceptionType(Component.literal(stage)).create();
    }
}
