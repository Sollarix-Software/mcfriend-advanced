package net.donila.friend.wood;

import net.donila.friend.platform.CompanionTag;
import net.donila.friend.platform.NbtCompat;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.world.phys.Vec3;

public final class Request extends LoggingRequest<BlockPos, Vec3> {
    public Request(UUID whose, BlockPos fromWhere) {
        this.whose = whose;
        this.fromWhere = fromWhere.immutable();
    }

    @Override BlockPos unpack(long pos) { return BlockPos.of(pos); }
    @Override long pack(BlockPos pos) { return pos.asLong(); }
    @Override String savedStep() { return step2.savedName; }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putUUID("who", this.whose);
        t.putLong("from", this.fromWhere.asLong());
        write(new CompanionTag(t));
        t.put("no", new LongArrayTag(this.cannot.toLongArray()));
        t.put("pillar", new LongArrayTag(this.pillar2.stream().mapToLong(BlockPos::asLong).toArray()));
        t.put("bridge", new LongArrayTag(this.bridge.stream().mapToLong(BlockPos::asLong).toArray()));
        t.put("holes", new LongArrayTag(this.pit.stream().mapToLong(BlockPos::asLong).toArray()));
        t.put("treeLogs", new LongArrayTag(this.logTree.toLongArray()));
        return t;
    }

    public static Request load(CompoundTag t) {
        Request r2 = new Request(t.getUUID("who"), BlockPos.of(t.getLong("from")));
        r2.read(new CompanionTag(t));
        r2.tree = NbtCompat.contains(t, "tree", 4) ? BlockPos.of(t.getLong("tree")) : null;
        if (NbtCompat.contains(t, "chest", 4)) {
            r2.chest = BlockPos.of(t.getLong("chest"));
            r2.inChest = t.getInt("inChest");
        }
        r2.readPositions(t.getLongArray("no"), t.getLongArray("bridge"), t.getLongArray("pillar"),
                t.getLongArray("holes"), t.getLongArray("treeLogs"));
        return r2;
    }
}
