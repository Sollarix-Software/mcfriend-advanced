/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.perception;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;

public final class Descriptions {
    private static final Map<Block, OrePattern> PATTERNS = new HashMap<>();

    private Descriptions() {}

    public static String of(Block block) { return of(block, false); }

    public static String of(Block block, boolean english) {
        return PATTERNS.getOrDefault(block, OrePattern.UNKNOWN).describe(english);
    }

    static {
        PATTERNS.put(Blocks.COAL_ORE, OrePattern.COAL_ORE);
        PATTERNS.put(Blocks.IRON_ORE, OrePattern.IRON_ORE);
        PATTERNS.put(Blocks.GOLD_ORE, OrePattern.GOLD_ORE);
        PATTERNS.put(Blocks.REDSTONE_ORE, OrePattern.REDSTONE_ORE);
        PATTERNS.put(Blocks.LAPIS_ORE, OrePattern.LAPIS_ORE);
        PATTERNS.put(Blocks.EMERALD_ORE, OrePattern.EMERALD_ORE);
        PATTERNS.put(Blocks.DIAMOND_ORE, OrePattern.DIAMOND_ORE);
        PATTERNS.put(Blocks.NETHER_GOLD_ORE, OrePattern.NETHER_GOLD_ORE);
        PATTERNS.put(Blocks.NETHER_QUARTZ_ORE, OrePattern.NETHER_QUARTZ_ORE);
        PATTERNS.put(Blocks.ANCIENT_DEBRIS, OrePattern.ANCIENT_DEBRIS);
    }
}
