/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend;
import net.donila.friend.module.FriendModules;
import net.donila.friend.platform.Platform;

import net.donila.friend.debug.BoryaCommand;
import net.donila.friend.debug.BoxReport;
import net.donila.friend.debug.ChiselMode;
import net.donila.friend.talk.CarrySpeech;
import net.donila.friend.talk.PrivateSpeech;
import net.donila.friend.glow.ActiveSearch;
import net.donila.friend.glow.TrackPayload;
import net.donila.friend.talk.ChatReply;
import net.donila.friend.debug.ChiselTest;
import net.donila.friend.debug.HoldKeys;
import net.donila.friend.debug.HomePlots;
import net.donila.friend.debug.HomeRepairCommand;
import net.donila.friend.debug.Panel;
import net.donila.friend.debug.PathReport;
import net.donila.friend.debug.PlayerTrace;
import net.donila.friend.debug.Replay;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.debug.SkillsCommand;
import net.donila.friend.debug.SkillsPanel;
import net.donila.friend.debug.TickMeter;
import net.donila.friend.debug.TraceMode;
import net.donila.friend.debug.VillagerInBed;
import net.donila.friend.debug.WeatherPanel;
import net.donila.friend.debug.BetaLog;
import net.donila.friend.entity.BoryaBag;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.OwnLoading;
import net.donila.friend.entity.HostilesAroundBorya;
import net.donila.friend.entity.Appearance;
import net.donila.friend.face.Peepers;
import net.donila.friend.home.BoryaBedSync;
import net.donila.friend.home.BoryaBeds;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeZones;
import net.donila.friend.home.Placed;
import net.donila.friend.home.PlacedAsk;
import net.donila.friend.home.PlacedMarks;
import net.donila.friend.home.Presence;
import net.donila.friend.item.ModItems;
import net.donila.friend.mind.Settings;
import net.donila.friend.okno.BoryaWindowServer;
import net.donila.friend.place.Watch;
import net.donila.friend.place.AimsAtBorya;
import net.donila.friend.skills.WorldSkills;
import net.donila.friend.skills.MineWindow;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Sounds;
import net.donila.friend.talk.PlayerLanguage;
import net.donila.friend.talk.TalkCommand;
import net.donila.friend.talk.TalkPanel;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.CraftingTableShow;
import net.donila.friend.task.MakesThings;
import net.donila.friend.task.OtherWorld;
import net.donila.friend.task.Pickaxe;
import net.donila.friend.task.Furnace;
import net.donila.friend.task.Underground;
import net.donila.friend.task.Buildings;
import net.donila.friend.task.Departure;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelAsk;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wheel.WheelShow;
import net.donila.friend.wood.Chops;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.donila.friend.net.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

public class McFriend {
    public static final String MOD_ID = "mcfriend";
    public static final Logger LOGGER = LogManager.getLogger((String)"mcfriend");
    private static long lastTickFault = 0L;

    public void onInitialize() {
        ModEntities.register();
        FriendModules.init(net.donila.friend.module.emotecraft.EmotecraftBridge::register);
        BoryaBag.register();
        Peepers.register();
        Sounds.register();
        boolean client = Platform.get().isClient();
        if (client) {
            // Отладочные HTTP-панели и браузер — только на клиенте:
            // на выделенном сервере нет Desktop и зачастую нет jdk.httpserver.
            WeatherPanel.register();
            SkillsPanel.register();
            TalkPanel.start();
        }
        OwnLoading.register();
        PlayerLanguage.register();
        PlayerTrace.register();
        BetaLog.underKey();
        Chops.register();
        VillagerInBed.register();
        SkillsCommand.register();
        BoryaCommand.register();
        HomeRepairCommand.register();
        Lines.load();
        Platform.get().network().s2c(PathReport.TYPE, PathReport.CODEC);
        Platform.get().network().s2c(RouteReport.TYPE, RouteReport.CODEC);
        Platform.get().network().s2c(HoldKeys.TYPE, HoldKeys.CODEC);
        Platform.get().network().s2c(ChiselMode.TYPE, ChiselMode.CODEC);
        Platform.get().network().s2c(CarrySpeech.TYPE, CarrySpeech.CODEC);
        Platform.get().network().s2c(PrivateSpeech.TYPE, PrivateSpeech.CODEC);
        Platform.get().network().s2c(ChatReply.TYPE, ChatReply.CODEC);
        Platform.get().network().s2c(TrackPayload.TYPE, TrackPayload.CODEC);
        Platform.get().events().serverTickEnd(ActiveSearch::tick);
        Platform.get().events().serverStopped(server -> ActiveSearch.clear());
        Platform.get().events().playerDisconnect((player, server) -> ActiveSearch.disconnect(player.getUuid()));
        Platform.get().network().s2c(TraceMode.TYPE, TraceMode.CODEC);
        Platform.get().network().s2c(BoxReport.TYPE, BoxReport.CODEC);
        Platform.get().network().s2c(CraftingTableShow.TYPE, CraftingTableShow.CODEC);
        Platform.get().network().c2s(PlacedAsk.TYPE, PlacedAsk.CODEC);
        Platform.get().network().s2c(PlacedMarks.TYPE, PlacedMarks.CODEC);
        Platform.get().network().s2c(HomeZones.TYPE, HomeZones.CODEC);
        Platform.get().network().onServer(PlacedAsk.TYPE, (ask, context) -> context.server().execute(() -> {
            ServerPlayerEntity player = context.player();
            int radius = CompanionEvents.radius(ask.radius());
            long[] cell2 = Placed.of(player.getServerWorld()).nearby(player.getBlockPos(), radius);
            Platform.get().sendToPlayer((ServerPlayerEntity)player, (CustomPayload)new PlacedMarks(cell2));
            BoryaEntity borya = CompanionEvents.nearest(
                player.getServerWorld().getNonSpectatingEntities(BoryaEntity.class, player.getBoundingBox().expand(64.0)),
                who -> net.donila.friend.entity.SharedAccess.orders(who, player.getUuid()), player::squaredDistanceTo);
            Platform.get().sendToPlayer((ServerPlayerEntity)player, (CustomPayload)HomeZones.from(HomeGuess.rate(player.getServerWorld(), player.getBlockPos(), radius, player), borya == null ? null : borya.home()));
        }));
        Platform.get().events().serverTickStart(server -> net.donila.friend.move.Snapshot.clearCopies());
        Platform.get().events().serverStopping(server -> net.donila.friend.move.RouteQueue.clear());
        Platform.get().events().serverStopped(server -> net.donila.friend.move.Snapshot.clearCopies());
        Platform.get().events().serverTickStart(server -> safeTick("разметка", () -> Placed.reset()));
        Platform.get().network().c2s(WheelAsk.TYPE, WheelAsk.CODEC);
        Platform.get().network().c2s(WheelPick.TYPE, WheelPick.CODEC);
        net.donila.friend.task.CraftingOrderRequest.register();
        Platform.get().network().s2c(WheelShow.TYPE, WheelShow.CODEC);
        Platform.get().network().onServer(WheelAsk.TYPE, (requestWord, context) -> context.server().execute(() -> Wheel.opens2(context.player(), requestWord)));
        Platform.get().network().onServer(WheelPick.TYPE, (choice, context) -> context.server().execute(() -> Wheel.chooseFromWindow(context.player(), choice)));
        BoryaWindowServer.register();
        net.donila.friend.skills.HomeSkillNetwork.register();
        Platform.get().events().serverStopped(server -> net.donila.friend.debug.ActionLog.close(false));
        Platform.get().network().s2c(BoryaBeds.TYPE, BoryaBeds.CODEC);
        Platform.get().events().serverTickEnd(server -> safeTick("кровати", () -> BoryaBedSync.tick(server)));
        Platform.get().events().playerDisconnect((player, server) -> BoryaBedSync.forgets(player));
        Platform.get().events().useBlock((player, world3, hand, whereTo) -> {
            if (world3.isClient || !(world3 instanceof ServerWorld)) {
                return ActionResult.PASS;
            }
            ServerWorld server = (ServerWorld)world3;
            BlockPos where = whereTo.getBlockPos();
            BlockState s = server.getBlockState(where);
            if (!(s.getBlock() instanceof BedBlock)) {
                return ActionResult.PASS;
            }
            BlockPos head = s.get((Property)BedBlock.PART) == BedPart.HEAD ? where : where.offset((Direction)s.get((Property)BedBlock.FACING));
            if (CompanionEvents.yieldBed(server.getNonSpectatingEntities(BoryaEntity.class, new Box(head).expand(2.0)),
                    who -> net.donila.friend.entity.SharedAccess.orders(who, player.getUuid()), who -> Sleep.yields3(who, head, player))) {
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });
        Platform.get().events().useBlock(MakesThings::click);
        Platform.get().events().serverTickEnd(server -> safeTick("присутствие", () -> Presence.tick(server)));
        Platform.get().events().worldTickEnd(world -> safeTick("злые вокруг Бори", () -> HostilesAroundBorya.tick(world)));
        Platform.get().events().serverTickStart(server -> safeTick("замер тиков", () -> TickMeter.begin()));
        TalkCommand.register();
        Fight.register();
        WorldSkills.register();
        net.donila.friend.entity.CompanionAi.register();
        Appearance.register();
        Platform.get().events().serverTickEnd(net.donila.friend.box.HomeStorage::tick);
        net.donila.friend.entity.CompanionStyle.register();
        Departure.register();
        Replay.register();
        HomePlots.register();
        Platform.get().events().serverTickEnd(server -> CompanionEvents.endTick(server, McFriend::safeTick));
        Platform.get().events().attackBlock((player, level, hand, pos, side) -> {
            ChiselTest.began(player, level, pos);
            return ActionResult.PASS;
        });
        Platform.get().events().blockBroken((level, player, pos, state, entity) -> {
            ChiselTest.broke(player, level, pos, state);
            Furnace.broke2(level, player, pos, state);
        });
        ModItems.register();
        Watch.register();
        AimsAtBorya.register();
        Underground.underKey();
        Buildings.underKey();
        OtherWorld.underKey();
        Pickaxe.underKey();
        Platform.get().network().s2c(MineWindow.TYPE, MineWindow.CODEC);
        if (client && Settings.get().panelOpen) {
            Panel.start(true);
        }
        LOGGER.info("Мод готов: environment={}", client ? "client" : "server");
    }

    public static Identifier id(String path) {
        return new Identifier((String)MOD_ID, (String)path);
    }

    // Сбой в одной вспомогательной системе не должен ронять серверный тик.
    static void safeTick(String what, Runnable job) {
        try {
            job.run();
        }
        catch (RuntimeException fault) {
            long now = System.currentTimeMillis();
            if (now - lastTickFault > 10000L) {
                lastTickFault = now;
                LOGGER.error("mcfriend: сбой в «{}» — тик продолжен", what, (Throwable)fault);
            }
        }
    }
}

