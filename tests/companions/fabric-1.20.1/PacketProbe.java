package net.donila.friend.skills;

import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.donila.friend.entity.CompanionStyle;
import net.donila.friend.entity.WorldLoaded;
import net.donila.friend.home.BoryaBeds;
import net.donila.friend.home.HomeZones;
import net.donila.friend.home.PlacedAsk;
import net.donila.friend.home.PlacedMarks;
import net.donila.friend.platform.Network;
import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import net.donila.friend.task.CraftingOrderRequest;
import net.donila.friend.task.CraftingTableShow;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

/** Golden bytes from the pre-migration 1.20.1 protocol, including unsigned counters. */
public final class PacketProbe {
    private PacketProbe() {}

    public static void verify() throws ReflectiveOperationException {
        check("world_loaded", "", new WorldLoaded());
        check("companion_style_update_v2", "02d0910509", new CompanionStyle.Update("Б", 5, 9));
        check("companion_style_v2", "014101ff02ff01", new CompanionStyle.State("A", true, -1, 2, -1, true));
        check("companion_style_update_v2", "02d091050919", new CompanionStyle.Update("Б", 5, 9, 25));
        check("companion_style_v2", "014101ff02ff0019", new CompanionStyle.State("A", true, -1, 2, -1, false, 25));
        check("borya_beds", "010102030405060708", new BoryaBeds(new long[] {0x0102030405060708L}));
        check("home_zones", "00", new HomeZones(List.of()));
        check("placed_ask", "ac02", new PlacedAsk(300));
        check("placed_marks", "01ffffffffffffffff", new PlacedMarks(new long[] {-1L}));
        check("skills_snapshot", "ac020a000000", new SkillSnapshot(300, new CompoundTag()));
        check("skill_buy", "046d696e6503d0ba31", new SkillRequests.Buy("mine", "к1"));
        check("skill_show_tier", "056669676874ac02", new SkillRequests.ShowTier("fight", 300));
        check("skill_show_tree", "046d696e650201ac020103d0ba31",
            new SkillRequests.ShowTree("mine", List.of(1, 300), List.of("к1")));
        check("skill_notice", "ff", new SkillRequests.Notice(255));
        check("mine_window_open", "", new MineWindow());
        check("friendship_buy", "fe", new FriendshipPackets.Buy(254));
        check("friendship_state", "8001ff020304fa01", new FriendshipPackets.State(32769, 65282, 3, 4, 250, true));
        check("home_skill_buy", "ff", new HomeSkillPackets.Buy(255));
        check("home_skill_state_v2", "fe8001ac02ff", new HomeSkillPackets.State(254, 32769, 300, 255));
        check("crafting_order", "0303617865ac02",
            new CraftingOrderRequest(CraftingOrderRequest.Action.COLLECT, "axe", 300));
        check("table_show", "0100", new CraftingTableShow(true, false));
    }

    private static void check(String path, String hex, WirePacket packet) throws ReflectiveOperationException {
        if (!packet.id().toString().equals("mcfriend:" + path)) throw new AssertionError(path + " id");
        var type = PacketKind.class.getDeclaredField("type");
        type.setAccessible(true);
        Network.Type<?> binding = (Network.Type<?>)type.get(packet.kind());
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            packet.write(buffer);
            if (!hex.equals(ByteBufUtil.hexDump(buffer))) throw new AssertionError(path + " encoding");
            Network.Payload decoded = binding.reader().read(buffer);
            if (buffer.isReadable() || decoded.getClass() != packet.getClass()) throw new AssertionError(path + " reader");
            if (packet instanceof BoryaBeds || packet instanceof PlacedMarks) {
                buffer.clear();
                decoded.write(buffer);
                if (!hex.equals(ByteBufUtil.hexDump(buffer))) throw new AssertionError(path + " positions");
            } else if (!decoded.equals(packet)) {
                throw new AssertionError(path + " decoding");
            }
        } finally {
            buffer.release();
        }
    }
}
