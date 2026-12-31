/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.home;

import net.donila.friend.platform.PositionText;
import java.util.HashSet;
import java.util.Set;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.perception.Weather;

import net.donila.friend.task.Sights;

import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.BedItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.util.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.property.Property;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestType;
import net.donila.friend.shim.Poi;

public final class BoryaBed extends BedRoutine<ServerWorld, BlockPos, Direction, Block> {
    ServerWorld server(BoryaEntity who) { return who.getEntityWorld() instanceof ServerWorld ? (ServerWorld)who.getEntityWorld() : null; }
    long time(BoryaEntity who) { return who.getEntityWorld().getTime(); }
    long daylight(ServerWorld world) { return world.getTimeOfDay(); }
    BlockPos frozen(BlockPos pos) { return pos.toImmutable(); }
    String point(BlockPos pos) { return PositionText.format(pos); }
    boolean reserved(BoryaEntity who, BlockPos head) {
        return net.donila.friend.entity.RoomClaims.reservedBed(who, head.asLong());
    }
    boolean exists(ServerWorld world, BlockPos pos) { return headboard(world, pos); }
    boolean inside(HomeMemory.Home home, BlockPos pos) { return inHome(home, pos); }
    int beds(ServerWorld world, HomeMemory.Home home) { return bedInHome(world, home); }
    BlockPos choose(ServerWorld world, HomeMemory.Home home) { return choice(world, home, bedPlayer(world)); }
    boolean noticed(BoryaEntity who, BlockPos pos, long seen) { return noticedWillVanish(who, pos, seen); }
    boolean visible(BoryaEntity who, BlockPos pos) { return sawPlace(who, pos); }
    void gaze(BoryaEntity who, BlockPos pos, Object topic) {
        who.lookForNowSay(new Vec3d(pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5), topic);
    }
    BlockPos sleepingAt(BoryaEntity who) { return who.getSleepingPosition().orElse(null); }
    double distanceSquared(BoryaEntity who, BlockPos pos) { return pos.getSquaredDistance(who.getBlockPos()); }
    boolean playerNearby(BoryaEntity who, double range) { return who.getEntityWorld().getClosestPlayer(who, range) != null; }
    boolean day(ServerWorld world) { return world.isDay(); }
    void equip(BoryaEntity who, Block bed) {
        who.equipStack(EquipmentSlot.OFFHAND, new ItemStack(bed));
        who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 2.0F);
    }
    void clearHand(BoryaEntity who) { fromHand(who); }
    boolean store(BoryaEntity who, Block bed) {
        ItemStack remained = who.stow(new ItemStack(bed));
        if (remained.isEmpty()) return true;
        who.dropStack(remained);
        return false;
    }
    void swing(BoryaEntity who, boolean offhand) {
        if (offhand) who.swingHand(Hand.OFF_HAND);
        else who.swingHand(Hand.MAIN_HAND);
    }
    int slots(BoryaEntity who) { return who.bag().size(); }
    Block bedAt(BoryaEntity who, int slot) {
        ItemStack stack = who.bag().getStack(slot);
        return stack.getItem() instanceof BedItem ? ((BedItem)stack.getItem()).getBlock() : null;
    }
    void consume(BoryaEntity who, int slot) {
        ItemStack bed = who.bag().getStack(slot);
        bed.decrement(1);
        who.bag().setStack(slot, bed.isEmpty() ? ItemStack.EMPTY : bed);
    }
    boolean install(ServerWorld world, BoryaEntity who, Block bed, BlockPos head, Direction facing) {
        return setDown2(world, who, bed, head, facing);
    }
    BlockPos feet(BlockPos head, Direction facing) { return head.offset(facing.getOpposite()); }
    Iterable<Direction> directions() { return Direction.Type.HORIZONTAL; }
    BlockPos offset(BlockPos pos, int x, int y, int z) { return pos.add(x, y, z); }
    BlockPos origin(BoryaEntity who) { return who.getBlockPos(); }
    boolean suitable(ServerWorld world, BoryaEntity who, BlockPos head, BlockPos foot) {
        return fits(world, head) && fits(world, foot) && nobody(world, who, head, foot);
    }
    boolean rains(ServerWorld world, BlockPos pos) { return underRainCell(world, pos); }

    public static boolean noticedWillVanish(BoryaEntity who, BlockPos where, long wholeSaw) {
        double far = new Vec3d(who.getX(), who.getEyeY(), who.getZ()).distanceTo(Vec3d.ofCenter((Vec3i)where));
        if (far <= 2.5) {
            return true;
        }
        return wholeSaw >= 0L && who.getEntityWorld().getTime() - wholeSaw <= 40L && BoryaBed.sawPlace(who, where);
    }

    public static boolean sawPlace(BoryaEntity who, BlockPos where) {
        Vec3d middle = Vec3d.ofCenter((Vec3i)where);
        double far = new Vec3d(who.getX(), who.getEyeY(), who.getZ()).distanceTo(middle);
        if (far <= 2.5) {
            return true;
        }
        return far <= 16.0 && Sights.beforeEye((Entity)who, middle) && Sights.sawInCell((Entity)who, where);
    }

    static int bedInHome(ServerWorld world3, HomeMemory.Home home) {
        Placed setDown = Placed.of(world3);
        return (int)Poi.positions(world3, type -> type == PointOfInterestType.HOME, where -> setDown.exists((BlockPos)where) && BoryaBed.headboard(world3, where) && BoryaBed.inHome(home, where), new BlockPos((double)home.x(), (double)home.lower(), (double)home.z()), 48, PointOfInterestStorage.OccupationStatus.ANY).count();
    }

    public static Set<BlockPos> bedYour(ServerWorld world3, BoryaEntity who) {
        HashSet<BlockPos> your = new HashSet<BlockPos>(BoryaBed.bedPlayer(world3));
        HomeMemory.Home home = who.home().home();
        if (home == null) {
            return your;
        }
        BlockPos own2 = who.bed().where();
        Placed setDown = Placed.of(world3);
        Poi.positions(world3, type -> type == PointOfInterestType.HOME, where -> setDown.exists((BlockPos)where) && BoryaBed.headboard(world3, where) && BoryaBed.inHome(home, where) && !where.equals(own2), new BlockPos((double)home.x(), (double)home.lower(), (double)home.z()), 48, PointOfInterestStorage.OccupationStatus.ANY).forEach(your::add);
        return your;
    }

    static BlockPos choice(ServerWorld world3, HomeMemory.Home home, Set<BlockPos> player) {
        if (BoryaBed.bedInHome(world3, home) < 2) {
            return null;
        }
        BlockPos offFrom = closestOrigin(player, pos -> inHome(home, pos),
            () -> new BlockPos(home.x(), home.lower(), home.z()));
        Placed setDown = Placed.of(world3);
        return Poi.positions(world3, type -> type == PointOfInterestType.HOME, where -> !player.contains(where) && setDown.exists((BlockPos)where) && BoryaBed.headboard(world3, where) && BoryaBed.inHome(home, where), offFrom, 48, PointOfInterestStorage.OccupationStatus.ANY).findFirst().orElse(null);
    }

    public static String whoHer(ServerWorld world3, BlockPos where) {
        for (ServerPlayerEntity player : world3.getPlayers()) {
            if (!player.isSleeping() || !where.equals(player.getSleepingPosition().orElse(null))) continue;
            return "ты";
        }
        return world3.getEntitiesByClass(LivingEntity.class, new Box(where).expand(1.0), e -> e.isSleeping() && where.equals(e.getSleepingPosition().orElse(null))).stream().map(e -> e.getName().getString()).findFirst().orElse(null);
    }

    public static Set<BlockPos> bedPlayer(ServerWorld world3) {
        HashSet<BlockPos> all = new HashSet<BlockPos>();
        for (ServerPlayerEntity player : world3.getServer().getPlayerManager().getPlayerList()) {
            if (player.getSpawnPointPosition() == null || player.getSpawnPointDimension() != world3.getRegistryKey()) continue;
            all.add(player.getSpawnPointPosition());
        }
        return all;
    }

    public static boolean headboard(ServerWorld world3, BlockPos where) {
        BlockState s = world3.getBlockState(where);
        return s.getBlock() instanceof BedBlock && s.get((Property)BedBlock.PART) == BedPart.HEAD;
    }

    public static boolean inHome(HomeMemory.Home home, BlockPos p) {
        return inHome(home, p.getX(), p.getY(), p.getZ());
    }

    public static boolean underRain(ServerWorld world3, BlockPos head) {
        BlockState s = world3.getBlockState(head);
        if (!(s.getBlock() instanceof BedBlock)) {
            return false;
        }
        BlockPos feet = head.offset(((Direction)s.get((Property)BedBlock.FACING)).getOpposite());
        return Weather.falls((World)world3, head.up()) == Biome.Precipitation.RAIN || Weather.falls((World)world3, feet.up()) == Biome.Precipitation.RAIN;
    }

    Block remove(BoryaEntity who, ServerWorld world3, BlockPos head) {
        BlockState s = world3.getBlockState(head);
        BlockPos feet = head.offset(((Direction)s.get((Property)BedBlock.FACING)).getOpposite());
        BlockState n2 = world3.getBlockState(feet);
        if (n2.getBlock() != s.getBlock() || n2.get(BedBlock.PART) != BedPart.FOOT
                || n2.get(BedBlock.FACING) != s.get(BedBlock.FACING) || s.get(BedBlock.OCCUPIED)
                || !world3.breakBlock(head, false, who) || world3.getBlockState(head) == s) return null;
        if (world3.getBlockState(feet) == n2) world3.removeBlock(feet, false);
        return s.getBlock();
    }

    public static boolean setDown2(ServerWorld world3, BoryaEntity who, Block bed, BlockPos head, Direction look3) {
        BlockState s = (BlockState)bed.getDefaultState().with((Property)BedBlock.FACING, (Comparable)look3);
        BlockPos feet = head.offset(look3.getOpposite());
        if (!fits(world3, feet) || !fits(world3, head) || !nobody(world3, who, head, feet)) return false;
        BlockState before = world3.getBlockState(feet);
        BlockState target = world3.getBlockState(head);
        BlockState footState = (BlockState)s.with((Property)BedBlock.PART, (Comparable)BedPart.FOOT);
        BlockState headState = (BlockState)s.with((Property)BedBlock.PART, (Comparable)BedPart.HEAD);
        if (!placeBoth(() -> world3.setBlockState(feet, footState, 3),
                () -> world3.getBlockState(feet) == footState,
                () -> world3.getBlockState(head) == target && world3.setBlockState(head, headState, 3)
                    && world3.getBlockState(head) == headState,
                () -> world3.setBlockState(feet, before, 3))) return false;
        BlockSoundGroup sound = s.getSoundGroup();
        world3.playSound(null, head, sound.getPlaceSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1.0f) / 2.0f, sound.getPitch() * 0.8f);
        /* 1.16.5: emitGameEvent вырезан (game events нет) */;
        return true;
    }

    public static Vec3d middle(BlockPos head, Direction look3) {
        return Vec3d.of((Vec3i)head).add(0.5 - (double)look3.getOffsetX() * 0.5, 0.5625, 0.5 - (double)look3.getOffsetZ() * 0.5);
    }

    public static boolean nobody(ServerWorld world3, BoryaEntity who, BlockPos head, BlockPos feet) {
        Box where = new Box(head).union(new Box(feet));
        return world3.getEntitiesByClass(LivingEntity.class, where, e -> e != who).isEmpty();
    }

    private static void fromHand(BoryaEntity who) {
        if (who.getOffHandStack().getItem() instanceof BedItem) {
            who.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
    }

    private static boolean fits(ServerWorld world3, BlockPos toward) {
        BlockState s = world3.getBlockState(toward);
        BlockPos under = toward.down();
        return s.getFluidState().isEmpty() && (s.isAir() || s.getMaterial().isReplaceable()) && world3.getBlockState(under).isSideSolidFullSquare((BlockView)world3, under, Direction.UP);
    }

    private static boolean underRainCell(ServerWorld world3, BlockPos toward) {
        return Weather.falls((World)world3, toward) == Biome.Precipitation.RAIN;
    }

    public void save(NbtCompound tag) {
        if (this.where == null && this.carry == null) {
            return;
        }
        NbtCompound toward = new NbtCompound();
        if (this.where != null) {
            toward.putLong("где", this.where.asLong());
            toward.putBoolean("назначена", this.assigned);
        }
        if (this.carry != null) {
            toward.putString("несу", Registry.BLOCK.getId(this.carry).toString());
            if (this.takeFromHere != null) {
                toward.putLong("откуда", this.takeFromHere.asLong());
            }
            if (this.carryIn != null && this.carryLook != null) {
                toward.putLong("куда", this.carryIn.asLong());
                toward.putInt("смотрит", this.carryLook.getHorizontal());
            }
        }
        tag.put("Кровать", (NbtElement)toward);
    }

    public void load(NbtCompound tag) {
        if (!tag.contains("Кровать")) {
            return;
        }
        NbtCompound toward = tag.getCompound("Кровать");
        this.where = toward.contains("где") ? BlockPos.fromLong((long)toward.getLong("где")) : null;
        this.assigned = toward.getBoolean("назначена");
        if (toward.contains("несу")) {
            Block which = (Block)Registry.BLOCK.get(new Identifier((String)toward.getString("несу")));
            this.carry = which instanceof BedBlock ? which : Blocks.RED_BED;
            BlockPos blockPos = this.takeFromHere = toward.contains("откуда") ? BlockPos.fromLong((long)toward.getLong("откуда")) : null;
            if (toward.contains("куда")) {
                this.carryIn = BlockPos.fromLong((long)toward.getLong("куда"));
                this.carryLook = Direction.fromHorizontal((int)toward.getInt("смотрит"));
            }
        }
    }

}
