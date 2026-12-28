package net.donila.friend.item;

import java.util.List;
import java.util.UUID;
import net.donila.friend.platform.Platform;
import net.donila.friend.McFriend;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.debug.Slice;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;
import net.donila.friend.move.Router;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class ModItems {
    public static final Item WAND = (Item)Platform.get().registry().register(BuiltInRegistries.ITEM, McFriend.id("wand"), new ModItems.Wand(new Properties().stacksTo(1)));
    private static final ResourceKey<CreativeModeTab> TOOLS = ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.withDefaultNamespace("tools_and_utilities"));
    public static final Item MARKER = (Item)Platform.get().registry().register(BuiltInRegistries.ITEM, McFriend.id("marker"), new Marker(new Properties().stacksTo(1)));
    public static final Item GAUGE = (Item)Platform.get().registry().register(BuiltInRegistries.ITEM, McFriend.id("gauge"), new Gauge(new Properties().stacksTo(1)));
    public static final Item CHISEL = (Item)Platform.get().registry().register(BuiltInRegistries.ITEM, McFriend.id("chisel"), new Chisel(new Properties().stacksTo(1)));
    public static final Item FRAME = (Item)Platform.get().registry().register(BuiltInRegistries.ITEM, McFriend.id("frame"), new Frame(new Properties().stacksTo(1)));
    public static final Item STAMP = (Item)Platform.get().registry().register(BuiltInRegistries.ITEM, McFriend.id("stamp"), new Stamp(new Properties().stacksTo(1)));
    public static final Item CALL = (Item)Platform.get().registry().register(BuiltInRegistries.ITEM, McFriend.id("call"), new Call(new Properties().stacksTo(1)));
    public static final Item EXIT = (Item)Platform.get().registry().register(BuiltInRegistries.ITEM, McFriend.id("exit"), new Exit(new Properties().stacksTo(1)));
    public static final Item RECORDER = (Item)Platform.get().registry().register(BuiltInRegistries.ITEM, McFriend.id("recorder"), new Recorder(new Properties().stacksTo(1)));

    public static void register() {
        Platform.get().registry().creativeTab(TOOLS, entries -> {
            entries.accept(WAND);
            entries.accept(MARKER);
            entries.accept(GAUGE);
            entries.accept(CHISEL);
            entries.accept(CALL);
            entries.accept(EXIT);
            entries.accept(RECORDER);
            entries.accept(STAMP);
            entries.accept(FRAME);
        });
    }

    public static class Wand extends Item {
        private static final RouteWand<BlockPos, Player, Item> ROUTES = new RouteWand<BlockPos, Player, Item>() {
            @Override UUID id(Player player) { return player.getUUID(); }
            @Override Item tool(Player player) { return player.getOffhandItem().getItem(); }
            @Override double mining(Player player) { return player.getAttributeValue(Attributes.MINING_EFFICIENCY); }
            @Override double distance(BlockPos from, BlockPos to) { return Math.sqrt(from.distSqr(to)); }
            @Override String label(BlockPos point) { return point.toShortString(); }
            @Override String toolName(Player player) {
                ItemStack tool = player.getOffhandItem();
                return tool.isEmpty() ? "рукой" : tool.getHoverName().getString();
            }
            @Override void reply(Player player, String text) { player.displayClientMessage(Component.literal(text), true); }
            @Override void clear(Player player) { Wand.clear(player); }
            @Override Moves.Body body(Player player, boolean run) { return Wand.bodyOf(player, run); }
            @Override Route find(Player player, BlockPos from, BlockPos to, Moves.Body body) {
                return Router.find(player.level(), from, to, body);
            }
            @Override void draw(Player player, BlockPos from, BlockPos to, Route route, float millis) {
                Wand.draw(player, from, to, route, millis);
            }
            @Override void describe(Player player, BlockPos from, BlockPos to, Route route, Moves.Body body, double ms) {
                ItemStack tool = body.digging().tool();
                report(label(from), label(to), route, body, ms, tool == null || tool.isEmpty() ? "РУКОЙ" : tool.getHoverName().getString(),
                    move -> McFriend.LOGGER.info(Slice.overJump(player.level(), move.from(), move.to(), body)));
            }
        };

        public static BlockPos[] lastPair(Player player) {
            return ROUTES.pair(player, new BlockPos[2]);
        }

        public static void watchTools(MinecraftServer server) {
            ROUTES.watch(server.getPlayerList().getPlayers());
        }

        public Wand(Properties properties) {
            super(properties);
        }

        public InteractionResult useOn(UseOnContext context) {
            Level level = context.getLevel();
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }

            Player player = context.getPlayer();
            BlockPos spot = Terrain.footing(level, context.getClickedPos().relative(context.getClickedFace()), 1.8);
            return player != null && player.isShiftKeyDown() ? this.plan(context, player, spot) : this.send(context, player, spot);
        }

        public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
            ItemStack held = user.getItemInHand(hand);
            if (world.isClientSide) {
                return InteractionResultHolder.success(held);
            } else if (!user.isShiftKeyDown()) {
                return InteractionResultHolder.pass(held);
            } else {
                List<WalkerEntity> walkers = world.getEntitiesOfClass(WalkerEntity.class, user.getBoundingBox().inflate(256.0));
                boolean ok = WalkerControls.mode(walkers, user::distanceToSqr, text -> ROUTES.reply(user, text));
                return ok ? InteractionResultHolder.success(held) : InteractionResultHolder.fail(held);
            }
        }

        private InteractionResult plan(UseOnContext context, Player player, BlockPos spot) {
            ROUTES.select(player, spot);
            return InteractionResult.CONSUME;
        }

        private static void draw(Player player, BlockPos start, BlockPos goal, Route route, float millis) {
            if (player instanceof ServerPlayer server) {
                List<BlockPos> steps = route.isEmpty() ? List.of(start) : route.positions();
                List<Integer> kinds = RouteWand.kinds(route);
                Platform.get().sendToPlayer(server, new RouteReport(player.getId(), steps, kinds, -1, goal, 1, millis, route.visited()));
            }
        }

        private static void clear(Player player) {
            if (player instanceof ServerPlayer server) {
                Platform.get().sendToPlayer(server, new RouteReport(player.getId(), List.of(), List.of(), -1, null, 1));
            }
        }

        public static Moves.Body bodyFor(Player player, boolean run) {
            return bodyOf(player, run);
        }

        private static Moves.Body bodyOf(Player player, boolean run) {
            List<WalkerEntity> walkers = player.level().getEntitiesOfClass(WalkerEntity.class, player.getBoundingBox().inflate(256.0));
            Moves.Digging digs = new Moves.Digging(true, player.getOffhandItem(), Breaking.mining(player), Breaking.haste(player));
            return RouteWand.body(walkers, run, digs);
        }

        private InteractionResult send(UseOnContext context, Player player, BlockPos destination) {
            AABB around = player != null ? player.getBoundingBox().inflate(256.0) : new AABB(context.getClickedPos()).inflate(256.0);
            List<WalkerEntity> walkers = context.getLevel().getEntitiesOfClass(WalkerEntity.class, around);
            boolean ok = WalkerControls.dispatch(walkers, walker -> walker.distanceToSqr(destination.getX(), destination.getY(), destination.getZ()),
                walker -> walker.sendTo(destination, context.getPlayer()), destination.toShortString(), text -> say(context, text));
            return ok ? InteractionResult.CONSUME : InteractionResult.FAIL;
        }

        private static void say(UseOnContext context, String text) {
            if (context.getPlayer() != null) {
                context.getPlayer().displayClientMessage(Component.literal("[ходок] " + text), true);
            }
        }
    }
}
