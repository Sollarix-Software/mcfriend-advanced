package net.donila.friend.wood;

import net.donila.friend.platform.CompanionTag;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtLongArray;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class Request extends LoggingRequest<BlockPos, Vec3d> {
    public Request(UUID whose, BlockPos fromWhere) {
        this.whose = whose;
        this.fromWhere = fromWhere.toImmutable();
    }

    @Override BlockPos unpack(long pos) { return BlockPos.fromLong(pos); }
    @Override long pack(BlockPos pos) { return pos.asLong(); }
    @Override String savedStep() { return step2.name(); }

    public NbtCompound save() {
        NbtCompound t = new NbtCompound();
        t.putUuid("who", this.whose);
        t.putLong("from", this.fromWhere.asLong());
        write(new CompanionTag(t));
        t.put("no", (NbtElement)new NbtLongArray(this.cannot.toLongArray()));
        t.put("pillar", (NbtElement)new NbtLongArray(this.pillar2.stream().mapToLong(BlockPos::asLong).toArray()));
        t.put("bridge", (NbtElement)new NbtLongArray(this.bridge.stream().mapToLong(BlockPos::asLong).toArray()));
        t.put("holes", (NbtElement)new NbtLongArray(this.pit.stream().mapToLong(BlockPos::asLong).toArray()));
        t.put("treeLogs", (NbtElement)new NbtLongArray(this.logTree.toLongArray()));
        return t;
    }

    public static Request load(NbtCompound t) {
        Request r2 = new Request(t.getUuid("who"), BlockPos.fromLong((long)t.getLong("from")));
        r2.read(new CompanionTag(t));
        r2.tree = t.contains("tree", 4) ? BlockPos.fromLong((long)t.getLong("tree")) : null;
        if (t.contains("chest", 4)) {
            r2.chest = BlockPos.fromLong((long)t.getLong("chest"));
            r2.inChest = t.getInt("inChest");
        }
        r2.readPositions(t.getLongArray("no"), t.getLongArray("bridge"), t.getLongArray("pillar"),
                t.getLongArray("holes"), t.getLongArray("treeLogs"));
        return r2;
    }
}
