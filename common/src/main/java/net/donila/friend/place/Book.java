package net.donila.friend.place;

import net.donila.friend.platform.NbtCompat;

import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

public final class Book extends SavedData {
    private static final String FILE = "mcfriend_места";
    private static final Factory<Book> FACTORY = new Factory<>(Book::new, (tag, lookup) -> {
        Book book = new Book();
        book.load(tag);
        return book;
    }, DataFixTypes.SAVED_DATA_MAP_DATA);
    public static final long FRESH = PlaceNotes.FRESH;
    public static final int LIMIT = PlaceNotes.LIMIT;
    private final PlaceNotes<BlockPos> notes = new PlaceNotes<>(
        (a, b) -> a.distSqr(b), BlockPos::immutable, this::setDirty);

    public static Book of(ServerLevel level) {
        return (Book)level.getDataStorage().computeIfAbsent(FACTORY, "mcfriend_места");
    }

    public CompoundTag save(CompoundTag nbt, Provider registryLookup) {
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

    public void save(CompoundTag tag) {
        ListTag list = new ListTag();
        notes.save((pos, owner) -> {
            CompoundTag note = new CompoundTag();
            note.putInt("х", pos.getX());
            note.putInt("у", pos.getY());
            note.putInt("з", pos.getZ());
            note.putString("чьё", owner);
            list.add(note);
        });
        tag.put("Места", list);
    }

    public void load(CompoundTag tag) {
        notes.clear();
        ListTag list = NbtCompat.list(tag, "Места", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag note = list.getCompound(i);
            notes.load(new BlockPos(note.getInt("х"), note.getInt("у"), note.getInt("з")), note.getString("чьё"));
        }
    }

    public enum Whose { OWN, FOREIGN, UNKNOWN }
}
