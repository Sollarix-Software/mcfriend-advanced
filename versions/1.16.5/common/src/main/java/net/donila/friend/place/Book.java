/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.place;

import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

public final class Book
extends PersistentState {
    public Book() { super(FILE); }
    private static final String FILE = "mcfriend_места";
    public static final long FRESH = PlaceNotes.FRESH;
    public static final int LIMIT = PlaceNotes.LIMIT;
    private final PlaceNotes<BlockPos> notes = new PlaceNotes<>(
        (a, b) -> a.getSquaredDistance(b), BlockPos::toImmutable, this::markDirty);

    public static Book of(ServerWorld level) {
        return (Book)level.getPersistentStateManager().getOrCreate(Book::new, FILE);
    }

    public NbtCompound writeNbt(NbtCompound nbt) {
        this.save(nbt);
        return nbt;
    }

    public void own(BlockPos pos, Whose whose) { notes.own(pos, whose); }
    public BlockPos nearestOwn(BlockPos from, double radius, Predicate<BlockPos> fits) {
        return notes.nearestOwn(from, radius, fits);
    }
    public Whose whose(BlockPos pos) { return notes.whose(pos); }
    public void looked(BlockPos pos, Set<String> found, long now) { notes.looked(pos, found, now); }
    public long since(BlockPos pos, long now) { return notes.since(pos, now); }
    public boolean found(BlockPos pos, String mark, long now) { return notes.found(pos, mark, now); }
    public BlockPos nearest(BlockPos from, String mark, long now) { return notes.nearest(from, mark, now); }
    public void tidy(long now) { notes.tidy(now); }
    public int size() { return notes.size(); }
    public String say(BlockPos pos, long now) { return notes.say(pos, now); }

    public void save(NbtCompound tag) {
        NbtList list = new NbtList();
        notes.save((pos, owner) -> {
            NbtCompound note = new NbtCompound();
            note.putInt("х", pos.getX());
            note.putInt("у", pos.getY());
            note.putInt("з", pos.getZ());
            note.putString("чьё", owner);
            list.add(note);
        });
        tag.put("Места", list);
    }

    public void fromTag(NbtCompound tag) {
        notes.clear();
        NbtList list = tag.getList("Места", 10);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound note = list.getCompound(i);
            notes.load(new BlockPos(note.getInt("х"), note.getInt("у"), note.getInt("з")), note.getString("чьё"));
        }
    }

    public enum Whose { OWN, FOREIGN, UNKNOWN }
}
