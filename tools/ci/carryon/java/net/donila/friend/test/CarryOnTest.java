package net.donila.friend.test;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.module.FriendModules;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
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
                eatsInBoat(context.getSource().getLevel());
                staysUnderRoof(context.getSource().getLevel());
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

    private static void eatsInBoat(ServerLevel world) throws CommandSyntaxException {
        BoryaEntity borya = ModEntities.BORYA.create(world);
        Entity boat = EntityType.BOAT.create(world);
        require(borya != null && boat != null, "boat meal fixture");
        Entity passenger = borya;
        passenger.addTag("mcfriend.boat.pilot:" + UUID.randomUUID());
        require(passenger.startRiding(boat, true) && FriendModules.ridingWithPlayer(borya), "boat passenger recognized");

        borya.meters().get("сытость").set(0);
        borya.bag().setItem(0, new ItemStack(Items.BREAD));
        for (int tick = 0; tick < 240 && borya.meters().value("сытость") == 0; tick++) {
            borya.tasks().tick(borya);
        }

        require(passenger.getVehicle() == boat, "eating keeps the seat in the boat");
        require(borya.bag().getItem(0).isEmpty() && borya.meters().value("сытость") > 0, "passenger eats carried food");
        passenger.stopRiding();
    }

    private static void staysUnderRoof(ServerLevel world) throws CommandSyntaxException {
        float previousRain = world.getRainLevel(1.0F);
        world.setRainLevel(1.0F);
        try {
            BlockPos spawn = world.getSharedSpawnPos();
            BlockPos start = null;
            for (BlockPos column : BlockPos.betweenClosed(spawn.offset(-16, 0, -16), spawn.offset(16, 0, 16))) {
                if (!world.hasChunkAt(column) || !world.hasChunkAt(column.east())) continue;
                int height = Math.max(world.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ()),
                    world.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX() + 1, column.getZ()));
                BlockPos feet = column.atY(height + 3);
                if (world.isRainingAt(feet) && world.isRainingAt(feet.east())) {
                    start = feet;
                    break;
                }
            }

            require(start != null, "found a rainy column for the roof fixture");
            BlockPos roof = start.above(3);
            BlockState previousRoof = world.getBlockState(roof);
            world.setBlock(roof, Blocks.STONE.defaultBlockState(), 3);
            try {
                Entity borya = ModEntities.BORYA.create(world);
                require(borya != null && !world.isRainingAt(start) && world.isRainingAt(start.east()), "dry and exposed columns");
                double x = start.getX() + 0.5;
                borya.setPos(x, start.getY(), start.getZ() + 0.5);
                borya.move(MoverType.SELF, new Vec3(1.0, 0.0, 0.0));
                require(borya.getX() < start.getX() + 1.0, "does not leave the roof in rain");

                borya.setPos(x + 1.0, start.getY(), start.getZ() + 0.5);
                borya.move(MoverType.SELF, new Vec3(-1.0, 0.0, 0.0));
                require(borya.getX() < start.getX() + 1.0, "can enter shelter while already wet");

                world.setRainLevel(0.0F);
                borya.move(MoverType.SELF, new Vec3(1.0, 0.0, 0.0));
                require(borya.getX() >= start.getX() + 1.0, "can leave once the rain ends");
            } finally {
                world.setBlock(roof, previousRoof, 3);
            }
        } finally {
            world.setRainLevel(previousRain);
        }
    }

    private static void require(boolean passed, String stage) throws CommandSyntaxException {
        if (!passed) throw new SimpleCommandExceptionType(Component.literal(stage)).create();
    }
}
