package net.donila.friend.skills;

import java.nio.file.Files;
import java.nio.file.Path;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.EarStyle;
import net.donila.friend.entity.StyleAccessProbe;
import net.donila.friend.entity.BoryaBag;
import net.donila.friend.entity.CompanionAi;
import net.donila.friend.entity.Companions;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.SharedAccess;
import net.donila.friend.glow.ActiveSearch;
import net.donila.friend.glow.SearchPlayer;
import net.donila.friend.okno.BoryaWindowServer;
import net.donila.friend.task.Inventory;
import net.donila.friend.wheel.Wheel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

public final class CompanionServerProbe {
    private static final String MODE = System.getenv("MCFRIEND_COMPANION_TEST");
    private static int stage;
    private static BoryaEntity legacy;
    private static int since;
    private static boolean played;
    private static boolean interrupted;

    private CompanionServerProbe() {}

    /** Embedded mod items do not have a parent entity schema in vanilla's data fixer. */
    private static void verifyEmbeddedItems(ServerLevel world) {
        var access = world.registryAccess();
        CompoundTag dirt = new CompoundTag();
        dirt.putString("id", "minecraft:dirt");
        dirt.putByte("Count", (byte)64);
        dirt.putByte("Место", (byte)35);
        ItemStack stack = StoredItems.read(access, dirt);
        require(stack.is(Items.DIRT) && stack.getCount() == 64, "legacy stack lost its count");
        require(dirt.getByte("Count") == 64 && dirt.getByte("Место") == 35, "legacy source was modified");

        CompoundTag old = new CompoundTag();
        old.putString("id", "minecraft:diamond_pickaxe");
        old.putByte("Count", (byte)1);
        CompoundTag tag = new CompoundTag();
        tag.putInt("Damage", 123);
        CompoundTag display = new CompoundTag();
        display.putString("Name", "{\"text\":\"Кирка\"}");
        tag.put("display", display);
        CompoundTag enchantment = new CompoundTag();
        enchantment.putString("id", "minecraft:efficiency");
        enchantment.putShort("lvl", (short)2);
        ListTag enchantments = new ListTag();
        enchantments.add(enchantment);
        tag.put("Enchantments", enchantments);
        old.put("tag", tag);
        CompoundTag original = old.copy();
        ItemStack pick = StoredItems.read(access, old);
        require(old.equals(original) && pick.is(Items.DIAMOND_PICKAXE) && pick.getDamageValue() == 123
            && pick.isEnchanted() && "Кирка".equals(pick.getHoverName().getString()), "legacy item lost components");
        CompoundTag saved = (CompoundTag) StoredItems.save(access, pick);
        require(ItemStack.matches(pick, StoredItems.read(access, saved)), "migrated item did not survive reloading");
        CompoundTag capabilities = new CompoundTag();
        capabilities.putInt("other:charge", 123);
        CompoundTag extended = old.copy();
        extended.put("ForgeCaps", capabilities);
        require(StoredItems.read(access, extended).isEmpty()
            && capabilities.equals(extended.getCompound("ForgeCaps")), "legacy capability data silently dropped");
        CompoundTag foreign = saved.copy();
        foreign.put("ForgeCaps", capabilities.copy());
        require(StoredItems.read(access, foreign).isEmpty()
            && capabilities.equals(foreign.getCompound("ForgeCaps")), "component stack discarded unknown root data");
        old.putString("id", "removed:tool");
        require(StoredItems.read(access, old).isEmpty(), "unknown item accepted as a usable stack");
    }

    public static void tick(MinecraftServer server) {
        if (MODE == null || "shared-ui".equals(MODE)) return;
        Path evidence = Path.of(System.getenv("MCFRIEND_COMPANION_OUTPUT")).getParent();
        if (stage == 10) {
            if (server.isDedicatedServer() && Files.exists(evidence.resolve("stop"))) {
                // Loom keeps non-daemon threads after saving. Only exit this CI process
                // once the server has actually finished stopping, as in CraftingOrderAcceptance.
                if ("1".equals(System.getenv("MCFRIEND_COMPANION_FABRIC_SERVER"))) {
                    net.donila.friend.platform.Platform.get().events().serverStopped(stopped -> {
                        if (stopped == server) Runtime.getRuntime().halt(0);
                    });
                }
                server.halt(false);
            }
            return;
        }
        ServerLevel world = server.overworld();
        if ("household".equals(MODE)) {
            household(server, world);
            return;
        }
        if ("shared".equals(MODE) || "shared-restart".equals(MODE) || "upgrade".equals(MODE)) {
            shared(server, world);
            return;
        }
        if (stage == 0) {
            require(Companions.personal(server), "personal opt-in ignored");
            if (!"restart".equals(MODE)) {
                require(net.donila.friend.mind.Settings.get().companionMeetings, "meetings disabled by default");
                net.donila.friend.mind.Settings.get().companionMeetings = false;
            }
            require(!CompanionAi.enabled(server), "new world AI must be disabled");
            if ("dedicated".equals(MODE)) {
                verifyEmbeddedItems(world);
                CompoundTag data = new CompoundTag();
                data.putInt("уровеньБоя", 2);
                data.putLong("прожито", 6000L);
                world.getDataStorage().set("mcfriend_skills", WorldSkills.load(data, world.registryAccess()));
                legacy = ModEntities.BORYA.create(world);
                require(legacy != null, "legacy companion could not be created");
                BlockPos spawn = world.getSharedSpawnPos();
                legacy.moveTo(spawn.getX() + 2.5, spawn.getY() + 1.0, spawn.getZ() + 0.5, 0, 0);
                legacy.bag().setItem(35, new ItemStack(Items.DIRT, 7));
                legacy.setNoAi(true);
                require(world.addFreshEntity(legacy), "legacy companion could not be loaded");
            }
            stage++;
            System.out.println("CI_COMPANIONS_SERVER_READY " + MODE);
        }
        ServerPlayer alpha = server.getPlayerList().getPlayerByName("Alpha");
        ServerPlayer beta = server.getPlayerList().getPlayerByName("Beta");
        if (alpha == null || beta == null) return;
        if (stage == 1 && legacy != null) {
            require(Companions.ownedBy(alpha) == null && WorldSkills.forOwner(server, alpha.getUUID()).levelNFear == 0,
                "a login claimed the ambiguous legacy save");
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "borya assign_legacy Alpha");
            require(alpha.getUUID().equals(Companions.legacyOwner(server)), "operator could not assign legacy companion");
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "borya assign_legacy Beta");
            require(alpha.getUUID().equals(Companions.legacyOwner(server)), "legacy data can be assigned twice");
        }
        BoryaEntity first = Companions.ownedBy(alpha);
        BoryaEntity second = Companions.ownedBy(beta);
        if (first == null || second == null) {
            if (stage == 1 && legacy != null) {
                // Leave the claimed companion in the entity index until Beta's spawn tick.
                stage = 2;
            }
            return;
        }
        if (stage <= 2) {
            require(first != second && first.isOwnedBy(alpha) && second.isOwnedBy(beta), "wrong companion ownership");
            require(BoryaWindowServer.whose(alpha) == first && BoryaWindowServer.whose(beta) == second, "H uses a foreign companion");
            if ("restart".equals(MODE)) {
                require(WorldSkills.forOwner(server, alpha.getUUID()).experienceMine == 3
                    && WorldSkills.forOwner(server, beta.getUUID()).experienceMine == 0, "command progress lost after restart");
                require(first.getName().getString().equals("Maple") && second.getName().getString().equals("Spruce"), "names lost on restart");
                require("white".equals(first.scarf()) && "lime".equals(second.scarf()), "scarves lost on restart");
                require(first.coat() == -1 && second.coat() == -1 && first.baseSkin() == 1 && second.baseSkin() == 2, "wrong skins after restart");
                require(first.earStyle() == EarStyle.CLASSIC && second.earStyle() == EarStyle.SMALL,
                    "ear styles lost on restart");
                require(first.bag().getItem(35).getCount() == 7, "legacy bag changed after restart");
                require(first.bag().countItem(Items.AMETHYST_SHARD) == 3 && second.bag().countItem(Items.AMETHYST_SHARD) == 0,
                    "bag edit lost or transferred to another owner on restart");
                System.out.println("CI_BAG_EDIT_RESTART_OK");
                require(!Companions.assignLegacy(server, beta.getUUID()), "legacy assignment reset after restart");
                require(FightProgressFor.has(alpha, "м1") && !FightProgressFor.has(beta, "м1")
                    && FightProgressFor.has(beta, "б1"), "progress lost or shared after restart");
                finish();
                return;
            }
            require(legacy == null || first == legacy && first.bag().getItem(35).getCount() == 7,
                "legacy entity or inventory was replaced");
            require(WorldSkills.forOwner(server, alpha.getUUID()).levelNFear == (legacy == null ? 0 : 2),
                "legacy experience wasn't assigned to Alpha");
            require(WorldSkills.forOwner(server, beta.getUUID()).levelNFear == 0, "legacy experience leaked to Beta");

            server.getCommands().performPrefixedCommand(alpha.createCommandSourceStack().withPermission(2), "skills mine xp 3");
            require(WorldSkills.forOwner(server, alpha.getUUID()).experienceMine == 3
                && WorldSkills.forOwner(server, beta.getUUID()).experienceMine == 0, "skill command used wrong owner");
            System.out.println("CI_COMPANIONS_SKILL_COMMAND_OK");
            park(world, alpha, beta, first, second);
            require(Wheel.nearest2(alpha) == first && Wheel.nearest2(beta) == second, "R uses a foreign companion");
            net.donila.friend.wheel.WheelAcceptance.visit(alpha, first, second);
            require(!second.startRevival(alpha) && !second.sendTo(first.blockPosition(), alpha),
                "a guest can control somebody else's companion");
            try (var scope = WorldSkills.activate(alpha)) {
                OpenSkills.opens2("borya", "бой");
                FightProgress.addExperience(FightProgress.needExperience());
            }
            try (var scope = WorldSkills.activate(beta)) {
                OpenSkills.opens2("borya", "бой");
                FightProgress.addExperience(FightProgress.needExperience());
            }
            // Either client can open H as soon as its own purchase resolves.
            // Prepare both bags before sending points, independently of the other player's latency.
            first.bag().setItem(33, new ItemStack(Items.ARROW, 7));
            second.bag().setItem(33, new ItemStack(Items.ARROW, 13));
            SkillSync.send(alpha, true);
            SkillSync.send(beta, true);
            stage = 3;
            return;
        }
        if (stage == 3 && FightProgressFor.has(alpha, "м1") && FightProgressFor.has(beta, "б1")
                && "Maple".equals(first.getName().getString()) && "Spruce".equals(second.getName().getString())) {
            require(!FightProgressFor.has(beta, "м1") && !FightProgressFor.has(alpha, "б1"), "purchase leaked");
            require(WorldSkills.forOwner(server, alpha.getUUID()).pointsFear == 0
                && WorldSkills.forOwner(server, beta.getUUID()).pointsFear == 0, "purchase did not spend one earned point");
            lockedAppearance(alpha, first, second, "white", 1);
            lockedAppearance(beta, second, first, "lime", 2);
            require(first.earStyle() == EarStyle.CLASSIC && second.earStyle() == EarStyle.SMALL,
                "wrong account ear styles");
            StyleAccessProbe.denied(alpha, first);
            StyleAccessProbe.denied(alpha, second);
            StyleAccessProbe.denied(beta, first);
            stage++;
            System.out.println("CI_COMPANIONS_OWNER_ISOLATION_OK");
        }
        if (stage == 4 && Files.exists(evidence.resolve("alpha/ui-ready")) && Files.exists(evidence.resolve("beta/ui-ready"))) {
            park(world, alpha, beta, first, second);
            net.donila.friend.mind.Settings.get().companionMeetings = true;
            editBag(alpha, first, second);
            verifySearchGlow(alpha, first);
            // Start the encounter with both idle on the same flat floor, after both UIs closed.
            for (BoryaEntity actor : java.util.List.of(first, second)) {
                actor.tasks().interrupted(actor, "CI meeting setup");
                actor.stop();
                actor.greet(false);
                actor.bubble().fallSilent();
                actor.setDeltaMovement(Vec3.ZERO);
                actor.fallDistance = 0;
                actor.setOnGround(true);
                actor.setNoAi(false);
            }
            net.donila.friend.task.PastimeProbe.verify(alpha, beta, first, second);
            stage++;
            since = server.getTickCount();
        }
        if (stage == 5) {
            if (server.getTickCount() % 100 == 0) System.out.println("CI_MEETING " + first.onGround() + " " + second.onGround()
                    + " " + first.tasks().now() + " / " + second.tasks().now() + " " + first.distanceToSqr(second) + " " + first.bubble().text() + " / " + second.bubble().text());
            String words = first.bubble().text() + " " + second.bubble().text();
            if (words.contains("Привет, поиграем?")) System.out.println("CI_COMPANIONS_GREETING");
            if (words.contains("какой танец")) {
                played = true;
                if (server.getTickCount() > since + 90) {
                    first.cancelMeeting();
                    interrupted = !first.bubble().text().contains("какой танец") && !second.bubble().text().contains("недолго");
                    first.setNoAi(true);
                    second.setNoAi(true);
                    first.bubble().say2("Персональная проверка Альфы.");
                    stage++;
                    since = server.getTickCount();
                }
            }
            require(server.getTickCount() - since < 1500, "no social game started");
        }
        if (stage == 6 && server.getTickCount() - since >= 50) {
            require(played && interrupted, "social episode did not play or cancel");
            require(!CompanionAi.enabled(server), "guest changed external AI");
            require(Inventory.you(first) == alpha && Inventory.you(second) == beta, "task uses another owner");
            if (world.getGameTime() % 10 != 0) return;
            verifyRepair(world, alpha, beta);
            verifyDimension(server, alpha, first, beta, second);
            require(countCompanions(server) == 2, "dimension change duplicated a companion");
            finish();
        }
    }

    private static void verifySearchGlow(ServerPlayer player, BoryaEntity actor) {
        var search = new SearchPlayer(player);
        for (boolean before : new boolean[]{true, false}) {
            var external = new MobEffectInstance(MobEffects.GLOWING, 15, 1);
            if (before) actor.addEffect(external);
            require(ActiveSearch.choose(search, "актив"), "active search action rejected");
            require(actor.isCurrentlyGlowing(), "active search has no outline");
            if (!before) actor.addEffect(external);
            ActiveSearch.stop(search, false);
            require(actor.getEffect(MobEffects.GLOWING) == external && external.getDuration() == 15,
                "search changed an external glow");
            actor.removeEffect(MobEffects.GLOWING);
            require(!actor.isCurrentlyGlowing(), "outline after search and effect ended");
        }
        System.out.println("CI_SEARCH_GLOW_OK");
    }

    private static void verifyRepair(ServerLevel world, ServerPlayer owner, ServerPlayer visitor) {
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(world));
        who.setOwnerId(owner.getUUID());
        BlockPos at = owner.blockPosition().above(2);
        who.moveTo(owner.getX(), owner.getY(), owner.getZ(), 0, 0);
        who.home().setDown2(new net.donila.friend.home.HomeMemory.Home(at.getX(), at.getZ(), at.getY() - 2,
                at.getY() + 2, new float[0], new float[0], net.donila.friend.home.HomeGuess.Tier.HOME,
                1, true, 0, owner.getUUID()));
        require(!who.home().check(who, visitor) && owner.getUUID().equals(who.home().home().whose()),
                "visitor replaced home owner");
        var repair = who.homeRepair();
        var rule = world.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING);
        boolean original = rule.get(), shift = owner.isShiftKeyDown(), guestShift = visitor.isShiftKeyDown();
        try {
            owner.setShiftKeyDown(false);
            visitor.setShiftKeyDown(false);
            repair.recordBlast(who, world, java.util.Map.of(at, Blocks.COBBLESTONE.defaultBlockState()));
            rule.set(false, world.getServer());
            repair.offer(who);
            require(!repair.interact(who, owner), "mobGriefing disabled");
            rule.set(true, world.getServer());
            repair.offer(who);
            require(!repair.interact(who, visitor) && repair.interact(who, owner) && repair.claims(who), "accept");
            owner.setShiftKeyDown(true);
            require(repair.interact(who, owner) && !repair.claims(who), "pause");
            repair.recordBlast(who, world, java.util.Map.of(at, Blocks.BRICKS.defaultBlockState()));
            CompoundTag saved = new CompoundTag();
            repair.save(saved);
            repair.load(saved);
            require(!repair.interact(who, visitor), "guest resumed repair");
            visitor.setShiftKeyDown(true);
            require(!repair.interact(who, visitor), "guest cancelled repair");
            owner.setShiftKeyDown(false);
            require(repair.interact(who, owner) && repair.claims(who), "resume after load");
            owner.setShiftKeyDown(true);
            require(repair.interact(who, owner) && repair.interact(who, owner) && repair.remaining() == 0, "cancel");
            System.out.println("CI_REPAIR_REQUESTER_OK owner=" + owner.getUUID() + " visitor=" + visitor.getUUID()
                    + " saved=" + saved.getCompound("HomeRepair").getUUID("Who"));
        } finally {
            rule.set(original, world.getServer());
            owner.setShiftKeyDown(shift);
            visitor.setShiftKeyDown(guestShift);
        }
    }

    private static void editBag(ServerPlayer owner, BoryaEntity own, BoryaEntity foreign) {
        boolean creative = owner.getAbilities().instabuild;
        boolean shift = owner.isShiftKeyDown();
        try {
            owner.setShiftKeyDown(true);
            owner.getAbilities().instabuild = false;
            require(!BoryaBag.may(owner) && !BoryaBag.canEdit(owner, own), "survival can edit the creative bag");
            owner.getAbilities().instabuild = true;
            require(BoryaBag.may(owner) && BoryaBag.canEdit(owner, own), "creative owner cannot open bag");
            BoryaBag.opens2(owner, foreign);
            require(!(owner.containerMenu instanceof BoryaBag), "opened a foreign bag");
            require(owner.getInventory().getItem(9).isEmpty(), "expected a free player inventory slot");
            owner.getInventory().setItem(9, new ItemStack(Items.AMETHYST_SHARD, 3));
            BoryaBag.opens2(owner, own);
            require(owner.containerMenu instanceof BoryaBag, "owner bag did not open");
            var menu = (BoryaBag) owner.containerMenu;
            require(menu.quickMoveStack(owner, BoryaBag.BORYA).getCount() == 3
                && owner.getInventory().getItem(9).isEmpty(), "transfer into bag did not debit inventory");
            owner.closeContainer();
            BoryaBag.opens2(owner, own);
            require(owner.containerMenu instanceof BoryaBag reopened && reopened != menu
                && reopened.slots.stream().limit(27).filter(slot -> slot.getItem().is(Items.AMETHYST_SHARD))
                    .mapToInt(slot -> slot.getItem().getCount()).sum() == 3, "reopened bag has stale contents");
            owner.getAbilities().instabuild = false;
            require(!owner.containerMenu.stillValid(owner), "permission change left editable bag open");
            System.out.println("CI_BAG_EDIT_OK");
        } finally {
            owner.closeContainer();
            owner.getAbilities().instabuild = creative;
            owner.setShiftKeyDown(shift);
        }
    }

    private static void park(ServerLevel world, ServerPlayer alpha, ServerPlayer beta, BoryaEntity first, BoryaEntity second) {
        BlockPos at = world.getSharedSpawnPos().above(14);
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-10, -1, -10), at.offset(10, -1, 10))) {
            world.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            for (int y = 1; y <= 3; y++) world.setBlockAndUpdate(pos.above(y), Blocks.AIR.defaultBlockState());
        }
        alpha.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        beta.teleportTo(at.getX() + 5.5, at.getY(), at.getZ() + 0.5);
        first.teleportTo(at.getX() + 3.5, at.getY(), at.getZ() + 0.5);
        second.teleportTo(at.getX() + 2.5, at.getY(), at.getZ() + 0.5);
        first.setNoAi(true);
        second.setNoAi(true);
    }

    private static int countCompanions(MinecraftServer server) {
        int count = 0;
        for (ServerLevel level : server.getAllLevels()) {
            count += level.getEntities(ModEntities.BORYA, borya -> borya.ownerId().isPresent()).size();
        }
        return count;
    }

    private static void verifyDimension(MinecraftServer server, ServerPlayer owner, BoryaEntity companion,
                                        ServerPlayer other, BoryaEntity unaffected) {
        unaffected.otherWorld().follow(unaffected, other.getUUID());
        Vec3 before = unaffected.position();
        ServerLevel nether = server.getLevel(Level.NETHER);
        require(nether != null, "acceptance world has no Nether");
        Vec3 returnPos = owner.position();
        owner.changeDimension(new DimensionTransition(nether, Vec3.atBottomCenterOf(nether.getSharedSpawnPos()),
            Vec3.ZERO, 0, 0, DimensionTransition.DO_NOTHING));
        require(owner.level() == nether && Companions.ownedBy(owner) == companion
            && BoryaWindowServer.whose(owner) == companion && Wheel.nearest2(owner) == null, "ownership changed in the Nether");
        require(unaffected.switched("ходить за мной") && unaffected.position().equals(before)
                && !unaffected.otherWorld().homeOnFoot(), "foreign Nether trip stopped following");
        owner.changeDimension(new DimensionTransition(server.overworld(), returnPos, Vec3.ZERO, 0, 0, DimensionTransition.DO_NOTHING));
        require(owner.level() == server.overworld(), "owner did not return");
        require(unaffected.switched("ходить за мной") && unaffected.position().equals(before)
                && !unaffected.otherWorld().canFollow(owner.getUUID()), "foreign return stole following");
        unaffected.flip("ходить за мной", false);
        System.out.println("CI_COMPANIONS_DIMENSION_OK");
    }

    private static void lockedAppearance(ServerPlayer owner, BoryaEntity own, BoryaEntity foreign, String color, int skin) {
        String previous = foreign.scarf();
        require(color.equals(own.scarf()) && own.baseSkin() == skin && own.coat() == -1, "wrong account profile");
        owner.setShiftKeyDown(true);
        ItemStack before = owner.getMainHandItem();
        try {
            owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            foreign.interact(owner, InteractionHand.MAIN_HAND);
            own.interact(owner, InteractionHand.MAIN_HAND);
            require(previous.equals(foreign.scarf()) && color.equals(own.scarf()), "in-world scarf change");
            ItemStack dye = Items.RED_DYE.getDefaultInstance();
            owner.setItemInHand(InteractionHand.MAIN_HAND, dye);
            int foreignCoat = foreign.coat();
            foreign.interact(owner, InteractionHand.MAIN_HAND);
            require(dye.getCount() == 1 && foreign.coat() == foreignCoat, "foreign dye change");
            own.interact(owner, InteractionHand.MAIN_HAND);
            require(dye.getCount() == 1 && own.coat() == -1, "in-world dye change");
        } finally {
            owner.setItemInHand(InteractionHand.MAIN_HAND, before);
            owner.setShiftKeyDown(false);
        }
    }

    private static void household(MinecraftServer server, ServerLevel world) {
        if (stage == 0) {
            require(!Companions.personal(server), "expected a shared world");
            stage = 1;
            System.out.println("CI_HOUSEHOLD_READY");
        }
        var players = server.getPlayerList();
        var owner = players.getPlayerByName("Alpha");
        var trusted = players.getPlayerByName("Beta");
        var guest = players.getPlayerByName("Gamma");
        if (owner == null || trusted == null || guest == null) return;
        var at = world.getSharedSpawnPos().above(14);
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-4, -1, -4), at.offset(4, -1, 4))) {
            world.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        world.setBlockAndUpdate(at.north(), Blocks.CRAFTING_TABLE.defaultBlockState());
        var who = world.getEntities(ModEntities.BORYA, b -> b.isAlive()).stream().findFirst().orElse(null);
        if (who == null) {
            who = ModEntities.BORYA.create(world);
            who.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            require(world.addFreshEntity(who), "could not spawn the shared companion");
        }
        who.setNoAi(true);
        who.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        int x = -2;
        for (var player : java.util.List.of(owner, trusted, guest)) {
            player.connection.teleport(at.getX() + x + 0.5, at.getY(), at.getZ() + 2.5, 180, 0);
            x += 2;
        }
        var home = new net.donila.friend.wheel.WheelPick("наш_дом", Long.MIN_VALUE);
        require(Wheel.choice(owner, home) && !Wheel.choice(guest, home), "late manual claim accepted");
        require(Wheel.choice(owner, new net.donila.friend.wheel.WheelPick("access_trust_" + trusted.getUUID(), Long.MIN_VALUE))
            && SharedAccess.orders(who, trusted.getUUID()) && !SharedAccess.orders(who, guest.getUUID()),
            "trusted and visitor roles");
        net.donila.friend.wheel.WheelAcceptance.roles(owner, trusted, guest, who);
        net.donila.friend.task.PastimeProbe.shared(owner, guest, who);
        require(BoryaWindowServer.whose(guest) == null && BoryaWindowServer.whose(trusted) == who, "wrong H access");
        var pet = new net.donila.friend.wheel.WheelPick("life_pet", Long.MIN_VALUE);
        require(Wheel.choice(owner, pet) && Wheel.choice(trusted, pet) && !Wheel.choice(owner, pet),
            "petting cooldown must apply only to the same player");
        finish();
    }

    private static void shared(MinecraftServer server, ServerLevel world) {
        require(net.donila.friend.mind.Settings.get().personalCompanions == "upgrade".equals(MODE),
            "shared fixture did not read expected config");
        require(!Companions.personal(server), "shared world changed mode");
        var first = new ServerPlayer(server, world, new com.mojang.authlib.GameProfile(
            java.util.UUID.fromString("c777cec7-7824-4f4f-878d-37a284c4253c"), "Alpha"), net.minecraft.server.level.ClientInformation.createDefault());
        var second = new ServerPlayer(server, world, new com.mojang.authlib.GameProfile(
            java.util.UUID.fromString("b3cfba37-f12c-438f-866c-af205ad545ca"), "Beta"), net.minecraft.server.level.ClientInformation.createDefault());
        WorldSkills skills = WorldSkills.forOwner(server, first.getUUID());
        require(skills == WorldSkills.forOwner(server, second.getUUID()) && skills == WorldSkills.get(),
            "old skill record split by player");
        require(!Companions.assignLegacy(server, first.getUUID()), "shared progress assigned to one player");
        if ("shared".equals(MODE)) {
            OpenSkills.opens2(OpenSkills.BORYA, "бой");
            skills.pointsFear = 2;
            skills.livedThrough = BoryaProgress.need(1);
            try (var scope = WorldSkills.activate(first)) {
                require(SkillPurchases.buy("fight", "м1"), "first shared purchase failed");
                require(!SkillPurchases.buy("fight", "м1") && FightProgress.points() == 1, "duplicate charged");
                require(!SkillPurchases.buy("fight", "м2"), "tier requirement bypassed");
                require(!SkillPurchases.buy("borya", BoryaSkills.BAG_II)
                    && !SkillPurchases.buy("borya", BoryaSkills.FIRST_AID)
                    && !SkillPurchases.buy("building", BoryaSkills.BUILD_I)
                    && !SkillPurchases.buy("friendship", FriendshipRules.SHARE_SUPPLIES),
                    "ordinary request bypassed a protected branch");
                require(SkillPurchases.buy("borya", BoryaSkills.FRIENDSHIP_UNLOCK), "friendship unlock refused");
            }
            try (var scope = WorldSkills.activate(first)) {
                require(SkillPurchases.buy("fight", "б1"), "second shared purchase failed");
                require(!SkillPurchases.buy("fight", "м2"), "spent more points than available");
            }
            skills.levelNFear = 3;
            skills.changed();
            BoryaEntity borya = ModEntities.BORYA.create(world);
            BlockPos spawn = world.getSharedSpawnPos();
            borya.moveTo(spawn.getX() + 0.5, spawn.getY() + 4, spawn.getZ() + 0.5, 0, 0);
            borya.setNoAi(true);
            borya.bag().setItem(35, new ItemStack(Items.DIRT, 7));
            require(world.addFreshEntity(borya), "could not create shared companion");
        } else {
            require(skills.levelNFear == 3, "upgrade lost shared skills");
        }
        require(FightProgress.points() == 0 && FightProgress.take("м1") && FightProgress.take("б1")
            && FriendshipProgress.unlocked() && BoryaProgress.points() == 0, "shared purchases lost in " + MODE);
        System.out.println("CI_SHARED_PURCHASES_OK " + MODE);
        var all = world.getEntities(ModEntities.BORYA, b -> b.isAlive());
        if (all.isEmpty() && server.getTickCount() < 200) return;
        require(all.size() == 1, "wrong shared companion count");
        var borya = all.get(0);
        require(borya.ownerId().isEmpty() && borya.allowsControl(first) && borya.allowsControl(second)
            && borya.bag().getItem(35).getCount() == 7, "lost common access or inventory");
        var guest = new ServerPlayer(server, world, new com.mojang.authlib.GameProfile(
            java.util.UUID.randomUUID(), "Guest"), net.minecraft.server.level.ClientInformation.createDefault());
        for (var player : java.util.List.of(first, second, guest)) {
            player.moveTo(borya.getX() + 2, borya.getY(), borya.getZ(), 0, 0);
        }
        var owner = first.getUUID();
        var trusted = second.getUUID();
        if ("shared".equals(MODE)) {
            require(SharedAccess.unclaimed(borya) && !SharedAccess.orders(borya, owner)
                && !SharedAccess.skills(server, owner), "automatic access before manual home");
            StyleAccessProbe.denied(first, borya);
            BlockPos table = first.blockPosition().east();
            world.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
            require(Wheel.choice(first, new net.donila.friend.wheel.WheelPick("наш_дом", Long.MIN_VALUE))
                && !Wheel.choice(second, new net.donila.friend.wheel.WheelPick("наш_дом", Long.MIN_VALUE)),
                "manual home must have exactly one first claimant");
        } else if ("shared-restart".equals(MODE)) {
            require("Beta".equals(SharedAccess.trusted(borya).get(trusted))
                && SharedAccess.update(borya, owner, "revoke", trusted, "Beta")
                && !SharedAccess.orders(borya, trusted), "trusted role lost across restart or persisted after revoke");
        } else {
            // The harness removed mcfriend_companions.dat to simulate a pre-mode save.
            require(SharedAccess.trusted(borya).isEmpty(), "unrecorded trust survived legacy migration");
        }
        require(SharedAccess.manager(borya, owner) && owner.equals(borya.home().primaryHome().whose()),
            "primary owner was not retained");
        require(SharedAccess.update(borya, owner, "trust", trusted, "Beta")
            && !SharedAccess.update(borya, trusted, "trust", guest.getUUID(), "Guest"), "trust delegation");
        require(SharedAccess.skills(server, owner) && !SharedAccess.skills(server, trusted)
            && !SharedAccess.skills(server, guest.getUUID()), "shared skill purchase authority");
        StyleAccessProbe.denied(second, borya);
        StyleAccessProbe.denied(guest, borya);
        StyleAccessProbe.sharedOwner(first, borya);
        require(BoryaWindowServer.whose(first) == borya && BoryaWindowServer.whose(second) == borya
            && BoryaWindowServer.whose(guest) == null, "window exposed a shared companion to guests");
        net.donila.friend.wheel.WheelAcceptance.roles(first, second, guest, borya);
        require(SharedAccess.update(borya, owner, "invite", trusted, "Beta")
            && !SharedAccess.update(borya, guest.getUUID(), "accept", null, "")
            && SharedAccess.update(borya, trusted, "accept", null, "")
            && trusted.equals(borya.home().primaryHome().whose()) && !SharedAccess.orders(borya, owner)
            && SharedAccess.trusted(borya).isEmpty(), "handover confirmation or home bindings");
        require(SharedAccess.setManager(server, owner) && owner.equals(borya.home().primaryHome().whose()),
            "operator cannot recover the household");
        require(SharedAccess.update(borya, owner, "trust", trusted, "Beta"), "restore trust fixture");
        System.out.println("CI_SHARED_ROLES_OK " + MODE);
        net.donila.friend.wheel.WheelAcceptance.check(first, borya);
        finish();
    }

    private static void finish() {
        stage = 10;
        System.out.println("CI_COMPANIONS_SERVER_OK " + MODE);
    }

    private static void require(boolean passed, String reason) {
        if (!passed) throw new IllegalStateException(reason);
    }

    private static final class FightProgressFor {
        static boolean has(ServerPlayer owner, String node) {
            try (var scope = WorldSkills.activate(owner)) {
                return FightProgress.take(node);
            }
        }
    }
}
