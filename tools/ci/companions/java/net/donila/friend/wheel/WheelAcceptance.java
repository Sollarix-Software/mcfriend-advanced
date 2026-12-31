package net.donila.friend.wheel;

import io.netty.buffer.Unpooled;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public final class WheelAcceptance {
    private WheelAcceptance() {}

    /** Exercise the request, reply and selection codecs without opening extra screens on the UI probes. */
    public static WheelShow open(ServerPlayer player) {
        var wire = new FriendlyByteBuf(Unpooled.buffer());
        try {
            new WheelAsk(WheelAsk.NOWHERE).write(wire);
            var menu = WheelMenu.show(new Wheel.Session(player, null), WheelAsk.read(wire));
            if (menu == null) throw new IllegalStateException("missing server menu for " + player.getName().getString());
            menu.write(wire);
            return WheelShow.read(wire);
        } finally {
            wire.release();
        }
    }

    public static boolean pick(ServerPlayer player, String id) {
        var wire = new FriendlyByteBuf(Unpooled.buffer());
        try {
            new WheelPick(id, WheelAsk.NOWHERE).write(wire);
            return Wheel.chooseFromWindow(player, WheelPick.read(wire));
        } finally {
            wire.release();
        }
    }

    public static void lobby(ServerPlayer host, BoryaEntity cat) {
        var session = new Wheel.Session(host, null);
        var menu = open(host);
        if (menu.answer().stream().noneMatch(a -> "fun_new_HIDE".equals(a.id()) && a.may())
                || Wheel.takeSelection(host) != cat
                || !WheelMenu.choose(session, new WheelPick("fun_new_HIDE", WheelAsk.NOWHERE), cat))
            throw new IllegalStateException("shared game unavailable: " + menu.answer());
        var lobby = WheelMenu.lobby(session, cat);
        for (String action : new String[]{"fun_start", "fun_refresh"}) {
            if (lobby == null || lobby.answer().stream().noneMatch(a ->
                    action.equals(a.id()) && a.folder().isEmpty() && a.may()))
                throw new IllegalStateException("missing " + action + " in multiplayer lobby");
        }
    }

    private static boolean offers(ServerPlayer player, BoryaEntity who, String id) {
        return Wheel.answer(player, who, null).stream().anyMatch(a -> id.equals(a.id()));
    }

    public static void visit(ServerPlayer player, BoryaEntity own, BoryaEntity other) {
        float oldX = player.getXRot(), oldY = player.getYRot(), head = player.getYHeadRot();
        try {
            // The test platform places both companions east of the viewer, the visitor's target first.
            double vertical = player.getEyeY() - other.getBoundingBox().getCenter().y;
            player.setYRot(-90);
            // LivingEntity.getViewYRot(1) uses head rotation even when the body has just teleported.
            player.setYHeadRot(-90);
            player.setXRot((float)Math.toDegrees(Math.atan2(vertical, other.getX() - player.getX())));
            if (Wheel.selectForWindow(player) != other) throw new IllegalStateException("visitor aim missed the companion");
            if (Wheel.nearest2(player) != own) throw new IllegalStateException("aim changed the default companion");
            var ids = Wheel.answer(player, other, null).stream().map(WheelShow.Answer::id).toList();
            if (!ids.contains("life_talk") || !ids.contains("life_gift")) {
                throw new IllegalStateException("missing guest social actions " + ids);
            }
            if (ids.contains("навыки") || ids.contains("life_room")) throw new IllegalStateException("owner actions in guest menu " + ids);
            if (Wheel.takeSelection(player) != null) throw new IllegalStateException("guest obtained a crafting target");
            if (Wheel.selectForWindow(player) != other) throw new IllegalStateException("visitor could not reselect");
            if (Wheel.chooseFromWindow(player, new WheelPick(Wheel.GO, Long.MIN_VALUE))) {
                throw new IllegalStateException("guest command accepted");
            }
            if (Wheel.chooseFromWindow(player, new WheelPick("life_pet", Long.MIN_VALUE))) {
                throw new IllegalStateException("guest selection replay accepted");
            }
        } finally {
            player.setXRot(oldX);
            player.setYRot(oldY);
            player.setYHeadRot(head);
        }
        System.out.println("CI_PERSONAL_VISIT_OK");
    }

    /** Exercise three real ServerPlayer instances against the same entity and server menu. */
    public static void roles(ServerPlayer owner, ServerPlayer trusted, ServerPlayer guest, BoryaEntity who) {
        if (!offers(owner, who, "навыки") || !offers(owner, who, "life_room")
                || !offers(trusted, who, "crafting_order") || offers(trusted, who, "life_room")
                || offers(trusted, who, "навыки") || !offers(guest, who, "life_talk")
                || !offers(guest, who, "life_gift") || offers(guest, who, "crafting_order")
                || offers(guest, who, Wheel.OUR_HOME) || !Wheel.canOrderMine(trusted, who)
                || Wheel.canOrderMine(guest, who)) throw new IllegalStateException("wrong role menu");
        for (String id : new String[]{Wheel.GO, "life_room", "crafting_order", "storage_add", "stock_deposit",
                "fun_fish_ten", "access_revoke_" + trusted.getUUID(), "queue_add_еды"}) {
            if (Wheel.choice(guest, new WheelPick(id, Long.MIN_VALUE))) {
                throw new IllegalStateException("accepted guest packet " + id);
            }
        }
        who.tasks().queue.farm(owner.getUUID());
        who.askedBed(1200);
        String stop = "queue_stop_" + owner.getUUID();
        if (!offers(owner, who, stop) || offers(trusted, who, stop)
                || Wheel.choice(trusted, new WheelPick(stop, Long.MIN_VALUE))
                || !offers(trusted, who, "queue_add_еды") || offers(guest, who, "queue_add_еды")
                || !Wheel.choice(owner, new WheelPick(stop, Long.MIN_VALUE)) || who.askedBed2()) {
            throw new IllegalStateException("wrong queue authority");
        }
        int coat = who.coat();
        for (var player : java.util.List.of(trusted, guest)) {
            var held = player.getMainHandItem();
            boolean creative = player.getAbilities().instabuild;
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.item.ItemStack(coat == 14 ? net.minecraft.world.item.Items.BLUE_DYE
                    : net.minecraft.world.item.Items.RED_DYE));
            who.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            if (who.coat() != coat || player.getMainHandItem().isEmpty()) throw new IllegalStateException("unauthorized dye");
            player.getAbilities().instabuild = true;
            if (net.donila.friend.entity.BoryaBag.canEdit(player, who)) throw new IllegalStateException("unauthorized bag edit");
            player.getAbilities().instabuild = creative;
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held);
        }
    }

    public static void check(ServerPlayer player, BoryaEntity first) {
        var world = player.serverLevel();
        var second = java.util.Objects.requireNonNull(ModEntities.BORYA.create(world));
        player.moveTo(first.getX() + 3, first.getY(), first.getZ(), 0, 0);
        second.moveTo(first.getX() + 9, first.getY(), first.getZ(), 0, 0);
        if (!world.addFreshEntity(second)) throw new IllegalStateException("second shared companion");
        try {
            if (Wheel.selectForWindow(player) != first) throw new IllegalStateException("wrong initial target");
            second.moveTo(player.getX(), player.getY(), player.getZ(), 0, 0);
            if (Wheel.nearest2(player) != second || Wheel.takeSelection(player) != first
                    || Wheel.takeSelection(player) != null) throw new IllegalStateException("selection changed or replayed");
            if (Wheel.selectForWindow(player) != second) throw new IllegalStateException("stale wheel");
            second.discard();
            if (Wheel.takeSelection(player) != null) throw new IllegalStateException("retargeted after unload");
            System.out.println("CI_WHEEL_TARGET_OK player=" + player.getUUID() + " selected=" + first.getUUID()
                    + " nearest=" + second.getUUID());
        } finally {
            if (!second.isRemoved()) second.discard();
        }
    }
}
