package net.donila.friend.check;

import net.donila.friend.entity.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

public final class RepairCheck {
    private RepairCheck() {}

    public static void repeatedBlast(ServerLevel level) {
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        // Forge maps inherited methods in the separate test jar through the vanilla class.
        net.minecraft.world.entity.Entity actor = who;
        var pos = level.getSharedSpawnPos().above(19);
        var chest = pos.west(2);
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        actor.moveTo(x - 0.5, y, z + 0.5, 0, 0);
        who.home().setDown2(new net.donila.friend.home.HomeMemory.Home(x, z, y, y + 3,
                new float[]{x-4, x+4, x+4, x-4}, new float[]{z-4, z-4, z+4, z+4},
                net.donila.friend.home.HomeGuess.Tier.HOME, 1, true, 0, java.util.UUID.randomUUID()));
        var repair = who.homeRepair();
        require(level.isEmptyBlock(pos) && level.isEmptyBlock(chest), "repair fixture needs air");
        try {
            repair.recordBlast(who, level, java.util.Map.of(pos, Blocks.COBBLESTONE.defaultBlockState()));
            require(repair.prepareCi(who, null) && repair.acceptCi(who), "first repair");
            repair.pauseCi();
            repair.recordBlast(who, level, java.util.Map.of(pos, Blocks.BRICKS.defaultBlockState()));
            var tag = new CompoundTag();
            repair.save(tag);
            repair.load(tag);
            require(repair.resumeCi(who) && repair.remaining() == 1, "overlap lost paused plan");
            // Enable synthetic ticks again after loading outside the repair-only CI server.
            require(repair.acceptCi(who), "resume test");
            level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
            var source = (net.minecraft.world.Container) level.getBlockEntity(chest);
            source.setItem(0, new ItemStack(Items.BRICKS, 64));
            repair.tick(who);
            source.clearContent();
            level.setBlockAndUpdate(chest, Blocks.HOPPER.defaultBlockState());
            var hopper = (net.minecraft.world.Container) level.getBlockEntity(chest);
            hopper.setItem(0, new ItemStack(Items.BRICKS, 64));
            repair.tick(who);
            require(hopper.getItem(0).getCount() == 64 && who.bag().isEmpty(), "took from replacement hopper");
            hopper.clearContent();
            level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
            source = (net.minecraft.world.Container) level.getBlockEntity(chest);
            source.setItem(0, new ItemStack(Items.BRICKS, 64));
            repair.load(tag);
            require(repair.acceptCi(who), "retry after replacement");
            repair.tick(who);
            repair.tick(who);
            require(source.getItem(0).getCount() == 63, "wrong debit after second blast");
            actor.moveTo(x + 0.5, y - 1, z + 0.5, 0, 0);
            repair.tick(who);
            require(level.isEmptyBlock(pos) && repair.spent() == 0, "placed through builder");
            actor.moveTo(x - 0.5, y, z + 0.5, 0, 0);
            repair.load(tag);
            require(repair.acceptCi(who), "retry after obstruction");
            repair.tick(who);
            require(level.getBlockState(pos).is(Blocks.BRICKS) && repair.spent() == 1
                    && repair.remaining() == 0 && who.bag().isEmpty(), "stale wall or surplus");
            source.clearContent();
            System.out.println("CI_REPAIR_SECOND_BLAST_OK");
        } finally {
            level.setBlockAndUpdate(chest, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
    }

    private static void require(boolean passed, String message) {
        if (!passed) throw new IllegalStateException(message);
    }
}
