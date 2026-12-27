package net.donila.friend.skills;

import net.donila.friend.platform.Platform;

import java.util.ArrayList;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Companions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;




import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public final class WorldSkills extends SavedData {
    private static final String NAME = "mcfriend_skills";
    private static final boolean WALL = System.getProperty("fabric-api.gametest") != null;
    private static final List<String> TOOL_ON_PREP_WALL = List.of("borya.и1", "borya.и2", "borya.и3", "borya.и4", "borya.и5");
    private static final Factory<WorldSkills> FACTORY = new Factory<>(WorldSkills::newName, WorldSkills::load, null);
    private static final ThreadLocal<WorldSkills> ACTIVE = new ThreadLocal<>();
    private static final ThreadLocal<WorldSkills> UNSCOPED = ThreadLocal.withInitial(WorldSkills::new);
    private static volatile WorldSkills client = new WorldSkills();
    private static volatile MinecraftServer server;
    UUID presentationId = UUID.randomUUID();
    volatile List<String> opens2 = List.of();
    volatile int pointsFear;
    volatile int levelNFear;
    volatile int experienceFear;
    volatile List<Integer> wallShow;
    volatile List<String> nodeShow;
    volatile Integer tierFearShow;
    volatile boolean lockFearBroke;
    volatile long livedThrough = -1L;
    volatile long clockWas = -1L;
    /** Время мира на прошлом тике {@link BoryaProgress#tick}; не сохраняется, после загрузки -1. */
    volatile long gameClockWas = -1L;
    /** На прошлом тике в верхнем мире кто-то из игроков спал; не сохраняется. */
    volatile boolean sleptWas;
    /** Сколько тиков добавили командой /time add после прошлого тика {@link BoryaProgress#tick}; не сохраняется. */
    volatile long timeAdded;
    volatile int pointsBoryaTake;
    volatile int pointsBoryaShow;
    volatile Integer tierBoryaShow;
    volatile int pointsMine;
    volatile int levelNMine;
    volatile int experienceMine;
    volatile List<Integer> wallMineShow;
    volatile List<String> nodeMineShow;
    volatile Integer tierMineShow;
    volatile boolean pickaxeMineShow;
    volatile long inPlaceInMine;
    volatile List<String> oreLearns = List.of();
    volatile boolean firstCoal;
    volatile boolean firstIron;
    volatile boolean firstLapis;
    volatile List<String> firstOre = List.of();
    volatile boolean firstDigWait;
    volatile long windowMineOpensMs;
    volatile boolean returnWiggle;
    volatile long firstDigWaitSms;
    volatile int earnedGarden;
    volatile int buildingPointsEarned;
    volatile int earnedHerd;
    volatile Integer tierGardenShow;
    volatile Integer tierHerdShow;
    volatile long pointsGardenAfter;
    volatile long pointsHerdAfter;
    volatile boolean reactionGardenOpens;
    volatile boolean reactionHerdOpens;
    volatile int reactionGardenTier;
    volatile int reactionHerdTier;
    volatile int earnedFriendship;
    volatile int friendshipXp;
    volatile int friendshipDayXp;
    volatile long friendshipDay = -1L;
    volatile long lastGiftDay = -1L;
    volatile long lastRareGiftDay = -1L;
    volatile long friendshipNightDay = -1L;
    volatile long rareGiftActiveTicks;
    final Map<String, Long> friendshipCooldowns = new HashMap<>();

    private WorldSkills() {
    }

    private static WorldSkills newName() {
        WorldSkills p = new WorldSkills();
        p.setDirty();
        if (WALL) {
            p.opens2 = TOOL_ON_PREP_WALL;
        }

        return p;
    }

    public static WorldSkills get() {
        WorldSkills active = ACTIVE.get();
        if (active != null) return active;
        MinecraftServer running = server;
        if (running == null || !running.isSameThread()) return client;
        return !Companions.personal(running) ? legacy(running) : UNSCOPED.get();
    }

    private static WorldSkills legacy(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public static WorldSkills forOwner(MinecraftServer server, UUID owner) {
        // Keep the original NBT record as the migrated owner's record. The saved assignment is
        // the only migration operation, so a restart cannot repeat a copy or reset progress.
        if (!Companions.personal(server) || owner.equals(Companions.legacyOwner(server))) return legacy(server);
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME + "_" + owner);
    }

    static boolean clientView() {
        return ACTIVE.get() == null && (server == null || !server.isSameThread());
    }

    public static Scope activate(ServerPlayer player) {
        return new Scope(forOwner(player.serverLevel().getServer(), player.getUUID()));
    }

    public static Scope activate(BoryaEntity borya) {
        if (borya.level() instanceof ServerLevel level && borya.ownerId().isPresent()) {
            return new Scope(forOwner(level.getServer(), borya.ownerId().orElseThrow()));
        }
        return new Scope(get());
    }

    public static final class Scope implements AutoCloseable {
        private final WorldSkills previous = ACTIVE.get();

        private Scope(WorldSkills active) {
            ACTIVE.set(active);
        }

        @Override
        public void close() {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }
    }

    public static void register() {
        Platform.get().events().worldLoad((running, level) -> {
            if (level.dimension() == Level.OVERWORLD) server = running;
        });
        Platform.get().events().serverStopped(running -> {
            server = null;
            UNSCOPED.remove();
        });
        Platform.get().events().serverTickEnd(running -> {
            if (!Companions.personal(running)) BoryaProgress.tick(running.overworld());
        });
    }

    void changed() {
        setDirty();
    }

    static WorldSkills load(CompoundTag TAG, Provider registries) {
        WorldSkills p = new WorldSkills();
        if (TAG.hasUUID("PresentationId")) p.presentationId = TAG.getUUID("PresentationId");
        else p.setDirty();
        p.opens2 = lines2(TAG, "открытые");
        p.pointsFear = TAG.getInt("очкиБоя");
        p.levelNFear = TAG.getInt("уровеньБоя");
        p.experienceFear = TAG.getInt("опытБоя");
        p.wallShow = TAG.contains("стенкиПоказаны") ? numbers(TAG, "стенкиПоказаны") : null;
        p.nodeShow = TAG.contains("узлыПоказаны") ? lines2(TAG, "узлыПоказаны") : null;
        p.tierFearShow = TAG.contains("ступеньБояПоказана") ? TAG.getInt("ступеньБояПоказана") : null;
        p.lockFearBroke = TAG.getBoolean("замокБояСломан");
        p.livedThrough = TAG.contains("прожито") ? TAG.getLong("прожито") : -1L;
        p.clockWas = TAG.contains("часыБыли") ? TAG.getLong("часыБыли") : -1L;
        p.pointsBoryaTake = TAG.getInt("очкиБориВзято");
        p.pointsBoryaShow = TAG.getInt("очкиБориПоказано");
        p.tierBoryaShow = TAG.contains("ступеньБориПоказана") ? TAG.getInt("ступеньБориПоказана") : null;
        p.pointsMine = TAG.getInt("очкиШахты");
        p.levelNMine = TAG.getInt("уровеньШахты");
        p.experienceMine = TAG.getInt("опытШахты");
        p.wallMineShow = TAG.contains("стенкиШахтыПоказаны") ? numbers(TAG, "стенкиШахтыПоказаны") : null;
        p.nodeMineShow = TAG.contains("узлыШахтыПоказаны") ? lines2(TAG, "узлыШахтыПоказаны") : null;
        p.tierMineShow = TAG.contains("ступеньШахтыПоказана") ? TAG.getInt("ступеньШахтыПоказана") : null;
        p.pickaxeMineShow = TAG.getBoolean("киркаШахтыПоказана");
        p.inPlaceInMine = TAG.getLong("вместеВШахте");
        p.oreLearns = TAG.contains("рудыУчёбы") ? lines2(TAG, "рудыУчёбы") : List.of();
        p.firstCoal = TAG.getBoolean("первыйУголь");
        p.firstIron = TAG.getBoolean("первоеЖелезо");
        p.firstLapis = TAG.getBoolean("первыйЛазурит");
        p.firstOre = TAG.contains("первыеРуды") ? lines2(TAG, "первыеРуды") : List.of();
        p.firstDigWait = TAG.getBoolean("первоеКопаниеЖдёт");
        p.earnedGarden = TAG.getInt("заработаноСада");
        p.buildingPointsEarned = Math.max(0, Math.min(BuildingProgress.MAX_POINTS, TAG.getInt("buildingPointsEarned")));
        BuildingProgress.migrate(p);
        p.earnedHerd = TAG.getInt("заработаноСтада");
        p.tierGardenShow = TAG.contains("ступеньСадаПоказана") ? TAG.getInt("ступеньСадаПоказана") : null;
        p.tierHerdShow = TAG.contains("ступеньСтадаПоказана") ? TAG.getInt("ступеньСтадаПоказана") : null;
        p.pointsGardenAfter = TAG.getLong("очкоСадаПосле");
        p.pointsHerdAfter = TAG.getLong("очкоСтадаПосле");
        p.reactionGardenOpens = TAG.getBoolean("реакцияСадаОткрыт");
        p.reactionHerdOpens = TAG.getBoolean("реакцияСтадаОткрыт");
        p.reactionGardenTier = TAG.getInt("реакцияСадаСтупень");
        p.reactionHerdTier = TAG.getInt("реакцияСтадаСтупень");
        p.earnedFriendship = Math.max(0, Math.min(FriendshipRules.MAX_POINTS, TAG.getInt("earnedFriendship")));
        p.friendshipXp = Math.max(0, TAG.getInt("friendshipXp"));
        CompoundTag cooldowns = TAG.getCompound("friendshipCooldowns");
        for (String source : cooldowns.getAllKeys()) {
            p.friendshipCooldowns.put(source, cooldowns.getLong(source));
        }
        p.friendshipDayXp = Math.max(0, TAG.getInt("friendshipDayXp"));
        p.friendshipDay = TAG.contains("friendshipDay") ? TAG.getLong("friendshipDay") : -1L;
        p.lastGiftDay = TAG.contains("lastGiftDay") ? TAG.getLong("lastGiftDay") : -1L;
        p.lastRareGiftDay = TAG.contains("lastRareGiftDay") ? TAG.getLong("lastRareGiftDay") : -1L;
        p.friendshipNightDay = TAG.contains("friendshipNightDay") ? TAG.getLong("friendshipNightDay") : -1L;
        p.rareGiftActiveTicks = Math.max(0L, TAG.getLong("rareGiftActiveTicks"));
        return p;
    }

    public CompoundTag save(CompoundTag nbt, Provider registryLookup) {
        nbt.putUUID("PresentationId", presentationId);
        ListTag opens2 = new ListTag();
        this.opens2.forEach(s -> opens2.add(StringTag.valueOf(s)));
        nbt.put("открытые", opens2);
        nbt.putInt("очкиБоя", this.pointsFear);
        nbt.putInt("уровеньБоя", this.levelNFear);
        nbt.putInt("опытБоя", this.experienceFear);
        if (this.wallShow != null) {
            ListTag wall2 = new ListTag();
            this.wallShow.forEach(i -> wall2.add(IntTag.valueOf(i)));
            nbt.put("стенкиПоказаны", wall2);
        }

        if (this.nodeShow != null) {
            ListTag node = new ListTag();
            this.nodeShow.forEach(s -> node.add(StringTag.valueOf(s)));
            nbt.put("узлыПоказаны", node);
        }

        if (this.tierFearShow != null) {
            nbt.putInt("ступеньБояПоказана", this.tierFearShow);
        }

        nbt.putBoolean("замокБояСломан", this.lockFearBroke);
        nbt.putLong("прожито", this.livedThrough);
        nbt.putLong("часыБыли", this.clockWas);
        nbt.putInt("очкиБориВзято", this.pointsBoryaTake);
        nbt.putInt("очкиБориПоказано", this.pointsBoryaShow);
        if (this.tierBoryaShow != null) {
            nbt.putInt("ступеньБориПоказана", this.tierBoryaShow);
        }

        nbt.putInt("очкиШахты", this.pointsMine);
        nbt.putInt("уровеньШахты", this.levelNMine);
        nbt.putInt("опытШахты", this.experienceMine);
        if (this.wallMineShow != null) {
            ListTag wall2 = new ListTag();
            this.wallMineShow.forEach(i -> wall2.add(IntTag.valueOf(i)));
            nbt.put("стенкиШахтыПоказаны", wall2);
        }

        if (this.nodeMineShow != null) {
            ListTag node = new ListTag();
            this.nodeMineShow.forEach(s -> node.add(StringTag.valueOf(s)));
            nbt.put("узлыШахтыПоказаны", node);
        }

        if (this.tierMineShow != null) {
            nbt.putInt("ступеньШахтыПоказана", this.tierMineShow);
        }

        nbt.putBoolean("киркаШахтыПоказана", this.pickaxeMineShow);
        nbt.putLong("вместеВШахте", this.inPlaceInMine);
        ListTag ore = new ListTag();
        this.oreLearns.forEach(s -> ore.add(StringTag.valueOf(s)));
        nbt.put("рудыУчёбы", ore);
        nbt.putBoolean("первыйУголь", this.firstCoal);
        nbt.putBoolean("первоеЖелезо", this.firstIron);
        nbt.putBoolean("первыйЛазурит", this.firstLapis);
        ListTag FIRST = new ListTag();
        this.firstOre.forEach(s -> FIRST.add(StringTag.valueOf(s)));
        nbt.put("первыеРуды", FIRST);
        nbt.putBoolean("первоеКопаниеЖдёт", this.firstDigWait);
        nbt.putInt("заработаноСада", this.earnedGarden);
        nbt.putInt("buildingPointsEarned", this.buildingPointsEarned);
        nbt.putInt("заработаноСтада", this.earnedHerd);
        if (this.tierGardenShow != null) {
            nbt.putInt("ступеньСадаПоказана", this.tierGardenShow);
        }
        if (this.tierHerdShow != null) {
            nbt.putInt("ступеньСтадаПоказана", this.tierHerdShow);
        }
        nbt.putLong("очкоСадаПосле", this.pointsGardenAfter);
        nbt.putLong("очкоСтадаПосле", this.pointsHerdAfter);
        nbt.putBoolean("реакцияСадаОткрыт", this.reactionGardenOpens);
        nbt.putBoolean("реакцияСтадаОткрыт", this.reactionHerdOpens);
        nbt.putInt("реакцияСадаСтупень", this.reactionGardenTier);
        nbt.putInt("реакцияСтадаСтупень", this.reactionHerdTier);
        nbt.putInt("earnedFriendship", this.earnedFriendship);
        nbt.putInt("friendshipXp", this.friendshipXp);
        CompoundTag cooldowns = new CompoundTag();
        this.friendshipCooldowns.forEach(cooldowns::putLong);
        nbt.put("friendshipCooldowns", cooldowns);
        nbt.putInt("friendshipDayXp", this.friendshipDayXp);
        nbt.putLong("friendshipDay", this.friendshipDay);
        nbt.putLong("lastGiftDay", this.lastGiftDay);
        nbt.putLong("lastRareGiftDay", this.lastRareGiftDay);
        nbt.putLong("friendshipNightDay", this.friendshipNightDay);
        nbt.putLong("rareGiftActiveTicks", this.rareGiftActiveTicks);
        return nbt;
    }

    private static List<String> lines2(CompoundTag TAG, String key) {
        List<String> with = new ArrayList<>();
        ListTag list2 = TAG.getList(key, 8);

        for (int i = 0; i < list2.size(); i++) {
            with.add(list2.getString(i));
        }

        return List.copyOf(with);
    }

    private static List<Integer> numbers(CompoundTag TAG, String key) {
        List<Integer> with = new ArrayList<>();
        ListTag list2 = TAG.getList(key, 3);

        for (int i = 0; i < list2.size(); i++) {
            with.add(list2.getInt(i));
        }

        return List.copyOf(with);
    }

    static void substitute(WorldSkills snapshot) {
        client = snapshot;
    }

    static void resetClient() {
        client = new WorldSkills();
    }
}
