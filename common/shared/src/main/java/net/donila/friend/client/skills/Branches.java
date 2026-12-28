package net.donila.friend.client.skills;

import net.donila.friend.talk.Language;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.skills.BoryaSkills;

import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

@ClientOnly
final class Branches {
    static final Set<String> BUGGED2 = BranchCatalog.BUGGED2;
    static final String BUGGED = BranchCatalog.BUGGED;
    static final int BUGGED_COLOR = BranchCatalog.BUGGED_COLOR;
    static final Branch BORYA = BranchCatalog.borya(true);
    static final Branch FRIENDSHIP = BranchCatalog.friendship();
    static final Branch BUILDING = BranchCatalog.building();
    static final Branch TACZ = BranchCatalog.tacz();

    private Branches() {}

    static ItemStack icon(String id) {
        if (id == null) return ItemStack.EMPTY;
        return new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.donila.friend.platform.ResourceIds.vanilla(id)));
    }

    @ClientOnly
    record Fan(ItemStack what, float corner2) {
    }

    @ClientOnly
    record Branch(String id, String name, ResourceLocation window, List<Branches.Node> node, List<String> row, Set<Integer> withoutLinkN) {
        public String name() {
            return Language.tr(this.name);
        }
    }

    @ClientOnly
    enum Kind {
        EXISTS,
        MAY,
        EMPTY;
    }

    @ClientOnly
    enum Sign {
        NOTHING,
        CRIT,
        SWING;
    }

    @ClientOnly
    record Node(
        String id,
        int row,
        int st,
        Branches.Kind kind,
        ItemStack icon,
        float sx,
        float sy,
        float handX,
        float handY,
        List<Branches.Fan> fan,
        boolean place3,
        Branches.Sign sign,
        String name,
        String what
    ) {
        public String name() {
            return translated(this.id) ? Component.translatable(this.name).getString() : Language.tr(this.name);
        }

        public String what() {
            return translated(this.id) ? Component.translatable(this.what).getString() : Language.tr(this.what);
        }

        private static boolean translated(String id) {
            return BoryaSkills.bit(id) != 0 || id.startsWith("tacz_") || id.startsWith("friendship")
                || net.donila.friend.skills.FriendshipRules.NODES.contains(id);
        }
    }
}
