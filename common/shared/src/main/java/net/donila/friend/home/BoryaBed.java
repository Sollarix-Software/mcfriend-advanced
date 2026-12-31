package net.donila.friend.home;
import net.donila.friend.platform.ResourceIds;
import java.util.HashSet;
import java.util.Set;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;

import net.donila.friend.task.Sights;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.item.BedItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BoryaBed extends BedRoutine<ServerLevel, BlockPos, Direction, Block> {
    ServerLevel server(BoryaEntity who) { return who.level() instanceof ServerLevel ? (ServerLevel)who.level() : null; }
    long time(BoryaEntity who) { return who.level().getGameTime(); }
    long daylight(ServerLevel world) { return world.getDayTime(); }
    BlockPos frozen(BlockPos pos) { return pos.immutable(); }
    String point(BlockPos pos) { return pos.toShortString(); }
    boolean reserved(BoryaEntity who, BlockPos head) {
        return net.donila.friend.entity.RoomClaims.reservedBed(who, head.asLong());
    }
    boolean exists(ServerLevel world, BlockPos pos) { return headboard(world, pos); }
    boolean inside(HomeMemory.Home home, BlockPos pos) { return inHome(home, pos); }
    int beds(ServerLevel world, HomeMemory.Home home) { return bedInHome(world, home); }
    BlockPos choose(ServerLevel world, HomeMemory.Home home) { return choice(world, home, bedPlayer(world)); }
    boolean noticed(BoryaEntity who, BlockPos pos, long seen) { return noticedWillVanish(who, pos, seen); }
    boolean visible(BoryaEntity who, BlockPos pos) { return sawPlace(who, pos); }
    void gaze(BoryaEntity who, BlockPos pos, Object topic) {
        who.lookForNowSay(new Vec3(pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5), topic);
    }
    BlockPos sleepingAt(BoryaEntity who) { return who.getSleepingPos().orElse(null); }
    double distanceSquared(BoryaEntity who, BlockPos pos) { return pos.distToCenterSqr(who.position()); }
    boolean playerNearby(BoryaEntity who, double range) { return who.level().getNearestPlayer(who, range) != null; }
    boolean day(ServerLevel world) { return world.isDay(); }
    void equip(BoryaEntity who, Block bed) {
        who.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(bed));
        who.setDropChance(EquipmentSlot.OFFHAND, 2.0F);
    }
    void clearHand(BoryaEntity who) { fromHand(who); }
    boolean store(BoryaEntity who, Block bed) {
        ItemStack remained = who.stow(new ItemStack(bed));
        if (remained.isEmpty()) return true;
        who.spawnAtLocation(remained);
        return false;
    }
    void swing(BoryaEntity who, boolean offhand) {
        if (offhand) who.swing(InteractionHand.OFF_HAND);
        else who.swing(InteractionHand.MAIN_HAND);
    }
    int slots(BoryaEntity who) { return who.bag().getContainerSize(); }
    Block bedAt(BoryaEntity who, int slot) {
        ItemStack stack = who.bag().getItem(slot);
        return stack.getItem() instanceof BedItem ? ((BedItem)stack.getItem()).getBlock() : null;
    }
    void consume(BoryaEntity who, int slot) {
        ItemStack bed = who.bag().getItem(slot);
        bed.shrink(1);
        who.bag().setItem(slot, bed.isEmpty() ? ItemStack.EMPTY : bed);
    }
    boolean install(ServerLevel world, BoryaEntity who, Block bed, BlockPos head, Direction facing) {
        return setDown2(world, who, bed, head, facing);
    }
    BlockPos feet(BlockPos head, Direction facing) { return head.relative(facing.getOpposite()); }
    Iterable<Direction> directions() { return Plane.HORIZONTAL; }
    BlockPos offset(BlockPos pos, int x, int y, int z) { return pos.offset(x, y, z); }
    BlockPos origin(BoryaEntity who) { return who.blockPosition(); }
    boolean suitable(ServerLevel world, BoryaEntity who, BlockPos head, BlockPos foot) {
        return fits(world, head) && fits(world, foot) && nobody(world, who, head, foot);
    }
    boolean rains(ServerLevel world, BlockPos pos) { return underRainCell(world, pos); }

    public static boolean noticedWillVanish(BoryaEntity who, BlockPos where, long wholeSaw) {
        double far = who.getEyePosition().distanceTo(Vec3.atCenterOf(where));
        return far <= 2.5 ? true : wholeSaw >= 0L && who.level().getGameTime() - wholeSaw <= 40L && sawPlace(who, where);
    }

    public static boolean sawPlace(BoryaEntity who, BlockPos where) {
        Vec3 middle = Vec3.atCenterOf(where);
        double far = who.getEyePosition().distanceTo(middle);
        return far <= 2.5 ? true : far <= 16.0 && Sights.beforeEye(who, middle) && Sights.sawInCell(who, where);
    }

    static int bedInHome(ServerLevel world3, HomeMemory.Home home) {
        Placed setDown = Placed.of(world3);
        return (int)world3.getPoiManager()
            .findAllClosestFirstWithType(
                type -> type.is(PoiTypes.HOME),
                where -> setDown.exists(where) && headboard(world3, where) && inHome(home, where),
                BlockPos.containing(home.x(), home.lower(), home.z()),
                48,
                Occupancy.ANY
            )
            .count();
    }

    public static Set<BlockPos> bedYour(ServerLevel world3, BoryaEntity who) {
        Set<BlockPos> your = new HashSet<>(bedPlayer(world3));
        HomeMemory.Home home = who.home().home();
        if (home == null) {
            return your;
        }

        BlockPos own2 = who.bed().where();
        Placed setDown = Placed.of(world3);
        world3.getPoiManager()
            .findAllClosestFirstWithType(
                type -> type.is(PoiTypes.HOME),
                where -> setDown.exists(where) && headboard(world3, where) && inHome(home, where) && !where.equals(own2),
                BlockPos.containing(home.x(), home.lower(), home.z()),
                48,
                Occupancy.ANY
            )
            .forEach(pair -> your.add((BlockPos)pair.getSecond()));
        return your;
    }

    static BlockPos choice(ServerLevel world3, HomeMemory.Home home, Set<BlockPos> player) {
        if (bedInHome(world3, home) < 2) {
            return null;
        }

        BlockPos offFrom = closestOrigin(player, pos -> inHome(home, pos),
            () -> BlockPos.containing(home.x(), home.lower(), home.z()));
        Placed setDown = Placed.of(world3);
        return world3.getPoiManager()
            .findAllClosestFirstWithType(
                type -> type.is(PoiTypes.HOME),
                where -> !player.contains(where) && setDown.exists(where) && headboard(world3, where) && inHome(home, where),
                offFrom,
                48,
                Occupancy.ANY
            )
            .map(pair -> (BlockPos)pair.getSecond())
            .findFirst()
            .orElse(null);
    }

    public static String whoHer(ServerLevel world3, BlockPos where) {
        for (ServerPlayer player : world3.players()) {
            if (player.isSleeping() && where.equals(player.getSleepingPos().orElse(null))) {
                return "ты";
            }
        }

        return world3.getEntitiesOfClass(LivingEntity.class, new AABB(where).inflate(1.0), e -> e.isSleeping() && where.equals(e.getSleepingPos().orElse(null)))
            .stream()
            .map(e -> e.getName().getString())
            .findFirst()
            .orElse(null);
    }

    public static Set<BlockPos> bedPlayer(ServerLevel world3) {
        Set<BlockPos> all = new HashSet<>();

        for (ServerPlayer player : world3.getServer().getPlayerList().getPlayers()) {
            if (player.getRespawnPosition() != null && player.getRespawnDimension() == world3.dimension()) {
                all.add(player.getRespawnPosition());
            }
        }

        return all;
    }

    public static boolean headboard(ServerLevel world3, BlockPos where) {
        BlockState s = world3.getBlockState(where);
        return s.getBlock() instanceof BedBlock && s.getValue(BedBlock.PART) == BedPart.HEAD;
    }

    public static boolean inHome(HomeMemory.Home home, BlockPos p) {
        return inHome(home, p.getX(), p.getY(), p.getZ());
    }

    public static boolean underRain(ServerLevel world3, BlockPos head) {
        BlockState s = world3.getBlockState(head);
        if (!(s.getBlock() instanceof BedBlock)) {
            return false;
        }

        BlockPos feet = head.relative(((Direction)s.getValue(BedBlock.FACING)).getOpposite());
        return Weather.falls(world3, head.above()) == Precipitation.RAIN || Weather.falls(world3, feet.above()) == Precipitation.RAIN;
    }

    Block remove(BoryaEntity who, ServerLevel world3, BlockPos head) {
        BlockState s = world3.getBlockState(head);
        BlockPos feet = head.relative(((Direction)s.getValue(BedBlock.FACING)).getOpposite());
        BlockState n2 = world3.getBlockState(feet);
        if (n2.getBlock() != s.getBlock() || n2.getValue(BedBlock.PART) != BedPart.FOOT
                || n2.getValue(BedBlock.FACING) != s.getValue(BedBlock.FACING) || s.getValue(BedBlock.OCCUPIED)
                || !world3.destroyBlock(head, false, who) || world3.getBlockState(head) == s) return null;
        if (world3.getBlockState(feet) == n2) world3.removeBlock(feet, false);
        return s.getBlock();
    }

    public static boolean setDown2(ServerLevel world3, BoryaEntity who, Block bed, BlockPos head, Direction look3) {
        BlockState s = (BlockState)bed.defaultBlockState().setValue(BedBlock.FACING, look3);
        BlockPos feet = head.relative(look3.getOpposite());
        if (!fits(world3, feet) || !fits(world3, head) || !nobody(world3, who, head, feet)) return false;
        BlockState before = world3.getBlockState(feet);
        BlockState target = world3.getBlockState(head);
        BlockState footState = (BlockState)s.setValue(BedBlock.PART, BedPart.FOOT);
        BlockState headState = (BlockState)s.setValue(BedBlock.PART, BedPart.HEAD);
        if (!placeBoth(() -> world3.setBlock(feet, footState, 3),
                () -> world3.getBlockState(feet) == footState,
                () -> world3.getBlockState(head) == target && world3.setBlock(head, headState, 3)
                    && world3.getBlockState(head) == headState,
                () -> world3.setBlock(feet, before, 3))) return false;
        SoundType sound = s.getSoundType();
        world3.playSound(null, head, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        world3.gameEvent(GameEvent.BLOCK_PLACE, head, Context.of(who, s));
        return true;
    }

    public static Vec3 middle(BlockPos head, Direction look3) {
        return Vec3.atLowerCornerOf(head).add(0.5 - look3.getStepX() * 0.5, 0.5625, 0.5 - look3.getStepZ() * 0.5);
    }

    public static boolean nobody(ServerLevel world3, BoryaEntity who, BlockPos head, BlockPos feet) {
        AABB where = new AABB(head).minmax(new AABB(feet));
        return world3.getEntitiesOfClass(LivingEntity.class, where, e -> e != who).isEmpty();
    }

    private static void fromHand(BoryaEntity who) {
        if (who.getOffhandItem().getItem() instanceof BedItem) {
            who.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
    }

    private static boolean fits(ServerLevel world3, BlockPos toward) {
        BlockState s = world3.getBlockState(toward);
        BlockPos under = toward.below();
        return s.getFluidState().isEmpty() && (s.isAir() || s.canBeReplaced()) && world3.getBlockState(under).isFaceSturdy(world3, under, Direction.UP);
    }

    private static boolean underRainCell(ServerLevel world3, BlockPos toward) {
        return Weather.falls(world3, toward) == Precipitation.RAIN;
    }

    public void save(CompoundTag tag) {
        if (this.where != null || this.carry != null) {
            CompoundTag toward = new CompoundTag();
            if (this.where != null) {
                toward.putLong("где", this.where.asLong());
                toward.putBoolean("назначена", this.assigned);
            }

            if (this.carry != null) {
                toward.putString("несу", BuiltInRegistries.BLOCK.getKey(this.carry).toString());
                if (this.takeFromHere != null) {
                    toward.putLong("откуда", this.takeFromHere.asLong());
                }

                if (this.carryIn != null && this.carryLook != null) {
                    toward.putLong("куда", this.carryIn.asLong());
                    toward.putInt("смотрит", this.carryLook.get2DDataValue());
                }
            }

            tag.put("Кровать", toward);
        }
    }

    public void load(CompoundTag tag) {
        if (tag.contains("Кровать")) {
            CompoundTag toward = tag.getCompound("Кровать");
            this.where = toward.contains("где") ? BlockPos.of(toward.getLong("где")) : null;
            this.assigned = toward.getBoolean("назначена");
            if (toward.contains("несу")) {
                Block which = (Block)BuiltInRegistries.BLOCK.get(ResourceIds.parse(toward.getString("несу")));
                this.carry = which instanceof BedBlock ? which : Blocks.RED_BED;
                this.takeFromHere = toward.contains("откуда") ? BlockPos.of(toward.getLong("откуда")) : null;
                if (toward.contains("куда")) {
                    this.carryIn = BlockPos.of(toward.getLong("куда"));
                    this.carryLook = Direction.from2DDataValue(toward.getInt("смотрит"));
                }
            }
        }
    }

}
