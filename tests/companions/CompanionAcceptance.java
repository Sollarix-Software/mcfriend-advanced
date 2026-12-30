package net.donila.friend.skills;

import java.util.UUID;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.diary.Diary;
import net.donila.friend.meter.Meters;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.note.Notes;
import net.donila.friend.face.Face;
import net.donila.friend.box.HomeStorage;
import net.donila.friend.box.StorageLedger;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMarkers;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.donila.friend.debug.BoryaCommand;
import net.donila.friend.platform.Events;
import net.donila.friend.platform.Platform;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.donila.friend.entity.CompanionStyle;
import net.donila.friend.entity.CompanionAi;
import net.donila.friend.entity.CompanionLooks;
import net.donila.friend.entity.CompanionMode.Choice;
import net.donila.friend.entity.CompanionRegistry;
import net.donila.friend.entity.Companions;

/** Run against each mapped game. Exercise the real persistent state and NBT adapters without a server. */
public final class CompanionAcceptance {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static CompanionRegistry registry(Companions state) throws Exception {
        var field = Companions.class.getSuperclass().getDeclaredField("registry");
        field.setAccessible(true);
        return (CompanionRegistry) field.get(state);
    }

    private static void roundTrip(boolean legacy, Object packet) throws Exception {
        Class<?> buffer = Class.forName(legacy ? "net.minecraft.network.PacketByteBuf" : "net.minecraft.network.FriendlyByteBuf");
        ByteBuf bytes = Unpooled.buffer();
        try {
            Object wire = buffer.getConstructor(ByteBuf.class).newInstance(bytes);
            packet.getClass().getMethod("write", buffer).invoke(packet, wire);
            var read = packet.getClass().getDeclaredMethod("read", buffer);
            read.setAccessible(true);
            check(packet.equals(read.invoke(null, wire)) && !bytes.isReadable(), "appearance packet " + packet);
        } finally {
            bytes.release();
        }
    }

    @SuppressWarnings("unchecked")
    private static void homes(boolean legacy, Class<?> tag) throws Exception {
        UUID owner = UUID.randomUUID();
        var home = new HomeMemory.Home(12, -6, 60, 67, new float[]{10, 14, 14, 10},
            new float[]{-8, -8, -4, -4}, HomeGuess.Tier.HOME, 1, true, 123, owner);
        HomeMemory memory = new HomeMemory();
        memory.setDown2(home);
        var save = HomeMemory.class.getMethod("save", tag);
        var load = HomeMemory.class.getMethod("load", tag);
        Object root = tag.getConstructor().newInstance();
        save.invoke(memory, root);
        tag.getMethod("remove", String.class).invoke(root, "ДомРучной");
        Object saved = tag.getMethod("getCompound", String.class).invoke(root, "Дом");
        check((legacy ? "HOME" : "ДОМ").equals(tag.getMethod("getString", String.class).invoke(saved, "ступень")),
            "native home tier format");
        tag.getMethod("putString", String.class, String.class).invoke(saved, "ступень", "HOME");
        memory.forgets();
        load.invoke(memory, root);
        check(!memory.manual() && owner.equals(memory.home().whose()) && memory.home().tier() == HomeGuess.Tier.HOME
            && java.util.Arrays.equals(home.cornerX(), memory.home().cornerX())
            && java.util.Arrays.equals(home.cornerZ(), memory.home().cornerZ())
            && memory.home().with() == 123 && memory.temporaryHome() == null, "pre-migration home");

        Object camp = tag.getMethod("copy").invoke(saved);
        tag.getMethod("putDouble", String.class, double.class).invoke(camp, "x", 220.0);
        tag.getMethod("putBoolean", String.class, boolean.class).invoke(root, "ДомРучной", true);
        Class<?> element = Class.forName(legacy ? "net.minecraft.nbt.NbtElement" : "net.minecraft.nbt.Tag");
        tag.getMethod("put", String.class, element).invoke(root, "Времянка", camp);
        load.invoke(memory, root);
        memory.old().add(new HomeMemory.OldHome(512, 0, 100));
        Object next = tag.getConstructor().newInstance();
        save.invoke(memory, next);
        memory.forgets();
        load.invoke(memory, next);
        var markers = HomeMarkers.from(memory).zones2();
        check(memory.manual() && memory.primaryHome().x() == 12 && memory.temporaryHome().x() == 220
            && memory.old().size() == 1 && markers.size() == 3 && markers.get(2).borya() == HomeMarkers.OLD_HOME_ROLE,
            "manual home, camp and history");

        Object pos = Class.forName(legacy ? "net.minecraft.util.math.BlockPos" : "net.minecraft.core.BlockPos")
            .getConstructor(int.class, int.class, int.class).newInstance(-8, 67, 55);
        var field = HomeStorage.class.getDeclaredField("ledger");
        field.setAccessible(true);
        var storage = new HomeStorage();
        var ledger = (StorageLedger<Object, Object, Object, Object>) field.get(storage);
        ledger.put(pos, owner, false);
        var write = HomeStorage.class.getDeclaredMethod(legacy ? "writeNbt" : "saveRules", tag);
        write.setAccessible(true);
        Object rules = write.invoke(storage, tag.getConstructor().newInstance());
        var read = HomeStorage.class.getDeclaredMethod(legacy ? "fromTag" : "loadRules", tag);
        read.setAccessible(true);
        HomeStorage restored = new HomeStorage();
        Object loaded = read.invoke(restored, rules);
        if (!legacy) restored = (HomeStorage) loaded;
        var decisions = (StorageLedger<Object, Object, Object, Object>) field.get(restored);
        check(!decisions.permits(pos, owner, false) && decisions.permits(pos, UUID.randomUUID(), false), "storage owner");
        System.out.println("CI_HOME_STORAGE_OK");
    }

    private static void aiRoundTrip(boolean legacy, Class<?> tag) throws Exception {
        var save = CompanionAi.class.getMethod(legacy ? "writeNbt" : "save", tag);
        var read = CompanionAi.class.getSuperclass().getDeclaredMethod(legacy ? "fromTag" : "load", tag);
        read.setAccessible(true);
        var enabled = tag.getMethod("getBoolean", String.class);
        Object fresh = save.invoke(new CompanionAi(), tag.getConstructor().newInstance());
        check(Boolean.FALSE.equals(enabled.invoke(fresh, "Enabled")), "AI enabled by default");
        for (boolean choice : new boolean[]{true, false}) {
            Object value = tag.getConstructor().newInstance();
            tag.getMethod("putBoolean", String.class, boolean.class).invoke(value, "Enabled", choice);
            CompanionAi data = new CompanionAi();
            if (legacy) read.invoke(data, value);
            else data = (CompanionAi)read.invoke(null, value);
            Object saved = save.invoke(data, tag.getConstructor().newInstance());
            check(value.equals(saved), "lost AI choice on reload");
        }
        check(Boolean.FALSE.equals(enabled.invoke(fresh, "Enabled")), "AI leaked between worlds");
    }

    private static void commands() {
        var handler = new AtomicReference<Events.CommandHandler>();
        var loader = CompanionAcceptance.class.getClassLoader();
        var events = (Events)Proxy.newProxyInstance(loader, new Class<?>[]{Events.class}, (proxy, method, args) -> {
            if (method.getName().equals("registerCommands")) handler.set((Events.CommandHandler)args[0]);
            return null;
        });
        Platform.install((Platform)Proxy.newProxyInstance(loader, new Class<?>[]{Platform.class},
            (proxy, method, args) -> method.getName().equals("events") ? events : null));
        BoryaCommand.register();
        var borya = handler.get();
        net.donila.friend.debug.SkillsCommand.register();
        var skills = handler.get();
        var dispatcher = CommandProbe.register((commands, registry, environment) -> {
            borya.register(commands, registry, environment);
            skills.register(commands, registry, environment);
        });
        for (String path : List.of("skills level", "skills level amount", "skills reset", "skills mine xp amount",
                "skills mine reset", "skills mine level amount", "skills gardening point", "skills gardening tier amount",
                "skills husbandry unlock", "skills husbandry reset", "borya ai enabled", "borya assign_legacy owner", "borya wakeup",
                "borya mob entity", "borya mob entity blocks behind helmet", "borya mob entity home")) {
            var node = dispatcher.findNode(List.of(path.split(" ")));
            check(node != null && node.getCommand() != null, path);
        }
    }

    private static void stateRoundTrip() {
        CompanionTag root = new CompanionTag();
        Diary diary = new Diary();
        diary.situation(() -> new Diary.Situation("дом", "утро"));
        diary.write(375, "еда", "", "", 1, "дома");
        diary.rememberWildlife("wolf");
        diary.save(root.value());
        Diary restored = new Diary();
        restored.load(root.value());
        check(restored.remembersWildlife("wolf"), "wildlife");
        check(restored.last("еда").when() == 375 && restored.last("еда").daytime().equals("утро"),
            "diary tick and label must coexist");
        CompanionTag old = new CompanionTag();
        old.putString("что", "сон");
        old.putString("когда", "вечер");
        root.putChildren("Журнал", List.of(old));
        restored.load(root.value());
        check(restored.last("сон").daytime().equals("вечер"), "legacy diary label");
        old.putLong("когда", 111);
        restored.load(root.value());
        check(restored.last("сон").when() == 111 && restored.last("сон").daytime().isEmpty(), "legacy diary tick");

        Meters meters = Meters.forBorya(0.5, 0.2);
        meters.set(Meters.ENERGY, 4.25);
        meters.save(root.value());
        meters = Meters.forBorya(0.5, 0.2);
        meters.load(root.value());
        check(meters.value(Meters.ENERGY) == 4.25, "energy");
        Tiredness tired = new Tiredness();
        tired.refusalBehindMe(true);
        tired.save(root.value());
        tired = new Tiredness();
        tired.load(root.value());
        check(tired.refusalBehindMe(), "rest refusal");

        Notes notes = new Notes();
        notes.flag("готов", true);
        notes.bump("шаг");
        notes.mark("след", 20, 2);
        notes.save(root.value());
        notes.load(root.value());
        check(notes.flag("готов") && !notes.mark("след", 3) && notes.count("шаг") == 0, "transient notes");

        Face face = Face.CALM.looking(3, -4, 5, true).withBlink(42);
        check(Face.load(face.save()).equals(face), "facial state");
        System.out.println("CI_COMPANION_STATE_ROUNDTRIP_OK");
    }

    public static void main(String[] args) throws Exception {
        stateRoundTrip();
        net.donila.friend.task.TaskAcceptance.verify();
        net.donila.friend.client.wheel.WheelAcceptance.verify();
        net.donila.friend.client.SpeechProbe.verify();
        check(CompanionLooks.valid("", 0) && CompanionLooks.valid("🐈".repeat(24), 5), "valid appearance");
        check(!CompanionLooks.valid("я".repeat(25), 0) && !CompanionLooks.valid("Боря", 6), "appearance limits");
        for (String invalid : new String[]{"§4Красный", "а\nб", "а\u202eб", "\ud800"}) {
            check(!CompanionLooks.valid(invalid, 0), "invalid name");
        }
        check(CompanionLooks.skin(-1) == -1 && CompanionLooks.skin(6) == -1, "local skin fallback");
        check(CompanionLooks.coat(-1) == -1 && CompanionLooks.coat(15) == 15
            && CompanionLooks.coat(16) == -1, "coat bounds");
        check(CompanionLooks.tint(0) == 0.25f && CompanionLooks.tint(1) == 1, "tint");
        boolean legacy = args[0].equals("fabric-1.16.5");
        roundTrip(legacy, new net.donila.friend.talk.ChatReply("Мурзик", "🐈".repeat(360) + "…"));
        System.out.println("CI_CHAT_REPLY_PACKET_OK");
        for (int action = 0; action <= net.donila.friend.glow.TrackPayload.POS; action++)
            roundTrip(legacy, new net.donila.friend.glow.TrackPayload(action));
        roundTrip(legacy, new net.donila.friend.glow.TrackPayload(net.donila.friend.glow.TrackPayload.POS, -45.5, 48, 304.25, true));
        System.out.println("CI_TRACK_PACKET_OK");
        net.donila.friend.client.glow.TrackingProbe.verify();
        roundTrip(legacy, new CompanionStyle.Update("🐈".repeat(24), 5, -1));
        roundTrip(legacy, new CompanionStyle.State("", false, -1, -1, -1, false));
        roundTrip(legacy, new CompanionStyle.State("Мурзик", true, 15, 0, 0, true));
        roundTrip(legacy, new CompanionStyle.Update("Три", 3, 9, 25));
        roundTrip(legacy, new CompanionStyle.State("Мур", true, 6, 3, 9, false, 25));
        Class<?> tag = Class.forName(legacy ? "net.minecraft.nbt.NbtCompound" : "net.minecraft.nbt.CompoundTag");
        aiRoundTrip(legacy, tag);
        homes(legacy, tag);
        var save = Companions.class.getMethod(legacy ? "writeNbt" : "save", tag);
        var read = Companions.class.getSuperclass().getDeclaredMethod(legacy ? "fromTag" : "read", tag);
        read.setAccessible(true);
        Companions data = new Companions();
        CompanionRegistry owners = registry(data);
        UUID first = UUID.randomUUID(), second = UUID.randomUUID();
        UUID one = UUID.randomUUID(), two = UUID.randomUUID();

        owners.create(Choice.EXISTING, true, true);
        check(!owners.personal(), "dedicated setting changed an existing save");
        owners.create(Choice.SHARED, false, true);
        check(!owners.personal(), "shared LAN world inherited server config");
        check(!owners.register(first, one), "claimed a shared companion");
        Object shared = save.invoke(data, tag.getConstructor().newInstance());
        owners.create(Choice.SHARED, true, true);
        check(owners.personal(), "dedicated opt-in ignored");
        read.invoke(data, shared);
        check(!owners.personal(), "shared save changed after restart");
        owners.create(Choice.PERSONAL, false, false);
        check(owners.register(first, one) && owners.register(second, two), "independent spawns");
        Object snapshot = save.invoke(data, tag.getConstructor().newInstance());
        Companions restarted = new Companions();
        read.invoke(restarted, snapshot);
        CompanionRegistry restored = registry(restarted);
        check(restored.personal() && one.equals(restored.entity(first)) && two.equals(restored.entity(second)), "lost UUIDs");
        check(restored.register(first, one) && !restored.register(first, UUID.randomUUID()), "duplicate on reload");
        check(!restored.register(UUID.randomUUID(), two), "entity claimed by a second player");
        check(snapshot.equals(save.invoke(restarted, tag.getConstructor().newInstance())), "unstable registry");

        check(!restored.observeLegacy(UUID.randomUUID()), "unexpected extra companion became legacy");
        read.invoke(restarted, shared);
        check(!restored.observeLegacy(one) && !restored.assignLegacy(first), "converted shared world");
        restored.create(Choice.PERSONAL, false, false);
        check(!restored.assignLegacy(first), "assigned absent companion");
        check(restored.observeLegacy(one) && !restored.observeLegacy(two), "lost legacy candidate");
        Object pending = save.invoke(restarted, tag.getConstructor().newInstance());
        read.invoke(restarted, pending);
        check(restored.pendingLegacy() && restored.assignLegacy(first), "legacy assignment after unload");
        check(!restored.pendingLegacy() && !restored.assignLegacy(second), "legacy reassigned");
        check(restored.register(second, two), "other companion blocked");
        Object assigned = save.invoke(restarted, tag.getConstructor().newInstance());
        read.invoke(restarted, assigned);
        check(first.equals(restored.legacyOwner()) && first.equals(restored.ownerOf(one))
            && second.equals(restored.ownerOf(two)), "legacy progress or identity lost");
        check(!restored.assignLegacy(second), "legacy reassigned on restart");
        System.out.println("CI_WORLD_AI_LEGACY_OK " + args[0]);

        WorldSkills original = WorldSkills.get();
        var scope = WorldSkills.Scope.class.getDeclaredConstructor(WorldSkills.class);
        scope.setAccessible(true);
        WorldSkills a = new WorldSkills(), b = new WorldSkills();
        if (legacy) {
            var named = WorldSkills.class.getDeclaredConstructor(String.class);
            named.setAccessible(true);
            a = named.newInstance("mcfriend_skills_" + first);
            b = named.newInstance("mcfriend_skills_" + second);
            var id = WorldSkills.class.getMethod("getId");
            check(!id.invoke(a).equals(id.invoke(b)) && "mcfriend_skills".equals(id.invoke(original)), "file collision");
        }
        try (var outer = scope.newInstance(a)) {
            WorldSkills.get().pointsFear = 8;
            try (var inner = scope.newInstance(b)) {
                check(WorldSkills.get().pointsFear == 0, "progress leaked");
                WorldSkills.get().pointsFear = 2;
            }
            check(WorldSkills.get().pointsFear == 8, "wrong owner after nested event");
        }
        check(WorldSkills.get() == original && original.pointsFear == 0, "modified shared save");
        commands();
        net.donila.friend.task.StockProbe.verify();
        net.donila.friend.task.StockAcceptance.verify();
        net.donila.friend.task.BattleAcceptance.verify();
        net.donila.friend.task.ThreatAcceptance.verify();
        net.donila.friend.task.LoggingAcceptance.verify();
        net.donila.friend.task.FoodAcceptance.verify();
        net.donila.friend.task.RestAcceptance.verify();
        net.donila.friend.task.MineWorkAcceptance.verify();
        net.donila.friend.task.HouseholdAcceptance.verify();
        net.donila.friend.talk.InteractionAcceptance.verify();
        net.donila.friend.client.skills.SkillScreenAcceptance.verify();
        net.donila.friend.entity.MovementAcceptance.verify();
        net.donila.friend.entity.WalkerMotionAcceptance.verify();
        net.donila.friend.entity.CompanionBodyAcceptance.verify();
        net.donila.friend.task.MiningBindingsAcceptance.verify();
        net.donila.friend.task.BedChoiceAcceptance.verify();
        net.donila.friend.task.LandmarkAcceptance.verify();
        net.donila.friend.client.okno.OrbitAcceptance.verify();
        net.donila.friend.client.skills.SkillPaintingAcceptance.verify();
        System.out.println("CI_COMPANION_ADAPTERS_OK");
        net.donila.friend.entity.CompanionLifecycleAcceptance.verify();
        net.donila.friend.skills.BondAcceptance.verify();
        net.donila.friend.task.SurvivalAcceptance.verify();
        net.donila.friend.move.HeatAcceptance.verify();
        net.donila.friend.client.skills.SkillTreeAcceptance.verify();
        net.donila.friend.talk.SpeechSequenceAcceptance.verify();
        net.donila.friend.task.ExpeditionProbe.verify();
        net.donila.friend.task.ExpeditionProbe.verifyTrip(tag, args[0].equals("fabric-1.16.5"));

        UUID requester = UUID.randomUUID();
        var expedition = new net.donila.friend.task.OwnMine();
        expedition.afterRain(requester, 42, net.donila.friend.task.OwnMine.Goal.TOP);
        Object order = tag.getConstructor().newInstance();
        expedition.getClass().getMethod("save", tag).invoke(expedition, order);
        expedition.waitForPickaxe(UUID.randomUUID(), 43, net.donila.friend.task.OwnMine.Goal.DIAMOND);
        expedition.getClass().getMethod("load", tag, long.class).invoke(expedition, order, 50L);
        check(expedition.waitRain() && expedition.canFinish(requester) && !expedition.awaitingPickaxe()
                && !expedition.canFinish(UUID.randomUUID()) && expedition.status().contains("За углём и железом"),
                "expedition owner and goal after reload");
        expedition.cancelAfterRain();
        check(!expedition.preparing() && !expedition.canFinish(requester), "cancel after reload");
        System.out.println("CI_EXPEDITION_RAIN_OK");
        System.out.println("CI_COMPANIONS_OK " + args[0]);
    }
}
