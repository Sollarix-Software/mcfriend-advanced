/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client.skills;

import net.donila.friend.talk.Language;
import net.donila.friend.platform.ClientOnly;

import java.util.List;
import java.util.Set;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

@ClientOnly
final class Branches {
    static final Set<String> BUGGED2 = BranchCatalog.BUGGED2;
    static final String BUGGED = BranchCatalog.BUGGED;
    static final int BUGGED_COLOR = BranchCatalog.BUGGED_COLOR;
    static final Branch BORYA = BranchCatalog.borya(false);
    static final Branch FRIENDSHIP = BranchCatalog.friendship();
    static final Branch BUILDING = BranchCatalog.building();

    private Branches() {}

    static ItemStack icon(String id) {
        if (id == null) return ItemStack.EMPTY;
        if ("spyglass".equals(id)) return new ItemStack(Items.COMPASS);
        return new ItemStack(net.minecraft.util.registry.Registry.ITEM.get(new Identifier(id)));
    }

    @ClientOnly
    record Node(String id, int row, int st, Kind kind, ItemStack icon, float sx, float sy, float handX, float handY, List<Fan> fan, boolean place3, Sign sign, String name, String what) {
        public String name() {
            return this.name.startsWith("mcfriend.friendship.") ? BranchScreen.translate(this.name) : Language.tr(this.name);
        }

        public String what() {
            return this.what.startsWith("mcfriend.friendship.") ? BranchScreen.translate(this.what) : Language.tr(this.what);
        }
    }

    @ClientOnly
    static enum Kind {
        EXISTS,
        MAY,
        EMPTY;

    }

    @ClientOnly
    record Fan(ItemStack what, float corner2) {
    }

    @ClientOnly
    static enum Sign {
        NOTHING,
        CRIT,
        SWING;

    }

    @ClientOnly
    record Branch(String id, String name, Identifier window, List<Node> node, List<String> row, Set<Integer> withoutLinkN) {
        public String name() {
            return this.name.startsWith("mcfriend.friendship.") ? BranchScreen.translate(this.name) : Language.tr(this.name);
        }
    }
}

