/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.item;

import net.donila.friend.platform.PositionText;
import net.donila.friend.platform.Platform;
import net.minecraft.text.LiteralText;

import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.debug.Slice;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.item.Call;
import net.donila.friend.item.Chisel;
import net.donila.friend.item.Exit;
import net.donila.friend.item.Frame;
import net.donila.friend.item.Gauge;
import net.donila.friend.item.Marker;
import net.donila.friend.item.Recorder;
import net.donila.friend.item.Stamp;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;
import net.donila.friend.move.Router;
import net.donila.friend.move.Terrain;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.donila.friend.net.CustomPayload;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class ModItems {
    public static final Item WAND = (Item)Platform.get().registry().register((Registry)Registry.ITEM, (Identifier)McFriend.id("wand"), (new Wand(new Item.Settings().maxCount(1))));
    private static final ItemGroup TOOLS = ItemGroup.TOOLS;
    public static final Item MARKER = (Item)Platform.get().registry().register((Registry)Registry.ITEM, (Identifier)McFriend.id("marker"), (new Marker(new Item.Settings().maxCount(1))));
    public static final Item GAUGE = (Item)Platform.get().registry().register((Registry)Registry.ITEM, (Identifier)McFriend.id("gauge"), (new Gauge(new Item.Settings().maxCount(1))));
    public static final Item CHISEL = (Item)Platform.get().registry().register((Registry)Registry.ITEM, (Identifier)McFriend.id("chisel"), (new Chisel(new Item.Settings().maxCount(1))));
    public static final Item FRAME = (Item)Platform.get().registry().register((Registry)Registry.ITEM, (Identifier)McFriend.id("frame"), (new Frame(new Item.Settings().maxCount(1))));
    public static final Item STAMP = (Item)Platform.get().registry().register((Registry)Registry.ITEM, (Identifier)McFriend.id("stamp"), (new Stamp(new Item.Settings().maxCount(1))));
    public static final Item CALL = (Item)Platform.get().registry().register((Registry)Registry.ITEM, (Identifier)McFriend.id("call"), (new Call(new Item.Settings().maxCount(1))));
    public static final Item EXIT = (Item)Platform.get().registry().register((Registry)Registry.ITEM, (Identifier)McFriend.id("exit"), (new Exit(new Item.Settings().maxCount(1))));
    public static final Item RECORDER = (Item)Platform.get().registry().register((Registry)Registry.ITEM, (Identifier)McFriend.id("recorder"), (new Recorder(new Item.Settings().maxCount(1))));

    public static void register() {
        Platform.get().registry().creativeTab(TOOLS, sink -> {
            sink.accept(WAND);
            sink.accept(MARKER);
            sink.accept(GAUGE);
            sink.accept(CHISEL);
            sink.accept(CALL);
            sink.accept(EXIT);
            sink.accept(RECORDER);
            sink.accept(STAMP);
            sink.accept(FRAME);
        });
    }

    public static class Wand
    extends Item {
        private static final RouteWand<BlockPos, PlayerEntity, Item> ROUTES = new RouteWand<BlockPos, PlayerEntity, Item>() {
            @Override UUID id(PlayerEntity player) { return player.getUuid(); }
            @Override Item tool(PlayerEntity player) { return player.getOffHandStack().getItem(); }
            @Override double mining(PlayerEntity player) { return 1.0; }
            @Override double distance(BlockPos from, BlockPos to) { return Math.sqrt(from.getSquaredDistance(to)); }
            @Override String label(BlockPos point) { return PositionText.format(point); }
            @Override String toolName(PlayerEntity player) {
                ItemStack tool = player.getOffHandStack();
                return tool.isEmpty() ? "рукой" : tool.getName().getString();
            }
            @Override void reply(PlayerEntity player, String text) { player.sendMessage(new LiteralText(text), true); }
            @Override void clear(PlayerEntity player) { Wand.clear(player); }
            @Override Moves.Body body(PlayerEntity player, boolean run) { return Wand.bodyOf(player, run); }
            @Override Route find(PlayerEntity player, BlockPos from, BlockPos to, Moves.Body body) {
                return Router.find(player.getEntityWorld(), from, to, body);
            }
            @Override void draw(PlayerEntity player, BlockPos from, BlockPos to, Route route, float millis) {
                Wand.draw(player, from, to, route, millis);
            }
            @Override void describe(PlayerEntity player, BlockPos from, BlockPos to, Route route, Moves.Body body, double ms) {
                ItemStack tool = body.digging().tool();
                report(label(from), label(to), route, body, ms, tool == null || tool.isEmpty() ? "РУКОЙ" : tool.getName().getString(),
                    move -> McFriend.LOGGER.info(Slice.overJump(player.getEntityWorld(), move.from(), move.to(), body)));
            }
        };

        public static BlockPos[] lastPair(PlayerEntity player) {
            return ROUTES.pair(player, new BlockPos[2]);
        }

        public static void watchTools(MinecraftServer server) {
            ROUTES.watch(server.getPlayerManager().getPlayerList());
        }

        public Wand(Item.Settings properties) {
            super(properties);
        }

        public ActionResult useOnBlock(ItemUsageContext context) {
            World level = context.getWorld();
            if (level.isClient) {
                return ActionResult.SUCCESS;
            }
            PlayerEntity player = context.getPlayer();
            BlockPos spot = Terrain.footing((BlockView)level, context.getBlockPos().offset(context.getSide()), 1.8);
            if (player != null && player.isSneaking()) {
                return this.plan(context, player, spot);
            }
            return this.send(context, player, spot);
        }

        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack held = user.getStackInHand(hand);
            if (world.isClient) {
                return TypedActionResult.success(held);
            }
            if (!user.isSneaking()) {
                return TypedActionResult.pass(held);
            }
            List<WalkerEntity> walkers = world.getNonSpectatingEntities(WalkerEntity.class, user.getBoundingBox().expand(256.0));
            boolean ok = WalkerControls.mode(walkers, user::squaredDistanceTo, text -> ROUTES.reply(user, text));
            return ok ? TypedActionResult.success(held) : TypedActionResult.fail(held);
        }

        private ActionResult plan(ItemUsageContext context, PlayerEntity player, BlockPos spot) {
            ROUTES.select(player, spot);
            return ActionResult.CONSUME;
        }

        private static void draw(PlayerEntity player, BlockPos start, BlockPos goal, Route route, float millis) {
            if (!(player instanceof ServerPlayerEntity)) {
                return;
            }
            ServerPlayerEntity server = (ServerPlayerEntity)player;
            List<BlockPos> steps = route.isEmpty() ? List.of(start) : route.positions();
            List<Integer> kinds = RouteWand.kinds(route);
            Platform.get().sendToPlayer((ServerPlayerEntity)server, (CustomPayload)new RouteReport(player.getEntityId(), steps, kinds, -1, goal, 1, millis, route.visited()));
        }

        private static void clear(PlayerEntity player) {
            if (player instanceof ServerPlayerEntity) {
                ServerPlayerEntity server = (ServerPlayerEntity)player;
                Platform.get().sendToPlayer((ServerPlayerEntity)server, (CustomPayload)new RouteReport(player.getEntityId(), List.of(), List.of(), -1, null, 1));
            }
        }

        public static Moves.Body bodyFor(PlayerEntity player, boolean run) {
            return Wand.bodyOf(player, run);
        }

        private static Moves.Body bodyOf(PlayerEntity player, boolean run) {
            List<WalkerEntity> walkers = player.getEntityWorld().getNonSpectatingEntities(WalkerEntity.class, player.getBoundingBox().expand(256.0));
            Moves.Digging digs = new Moves.Digging(true, player.getOffHandStack(), Breaking.mining((LivingEntity)player), Breaking.haste((LivingEntity)player));
            return RouteWand.body(walkers, run, digs);
        }

        private ActionResult send(ItemUsageContext context, PlayerEntity player, BlockPos destination) {
            Box around = player != null ? player.getBoundingBox().expand(256.0) : new Box(context.getBlockPos()).expand(256.0);
            List<WalkerEntity> walkers = context.getWorld().getNonSpectatingEntities(WalkerEntity.class, around);
            boolean ok = WalkerControls.dispatch(walkers, walker -> walker.getPos().squaredDistanceTo(Vec3d.ofBottomCenter(destination)),
                walker -> walker.WalkTo(destination, context.getPlayer()), PositionText.format(destination), text -> say(context, text));
            return ok ? ActionResult.CONSUME : ActionResult.FAIL;
        }

        private static void say(ItemUsageContext context, String text) {
            if (context.getPlayer() != null) {
                context.getPlayer().sendMessage((Text)new LiteralText((String)("[ходок] " + text)), true);
            }
        }
    }
}
