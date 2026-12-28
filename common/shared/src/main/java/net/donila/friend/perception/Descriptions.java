package net.donila.friend.perception;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class Descriptions {
    private static final Map<Block, OrePattern> PATTERNS = new HashMap<>();

    private Descriptions() {}

    public static String of(Block block) { return of(block, false); }

    public static String of(Block block, boolean english) {
        return PATTERNS.getOrDefault(block, OrePattern.UNKNOWN).describe(english);
    }

    static {
        PATTERNS.put(Blocks.COAL_ORE, OrePattern.COAL_ORE);
        PATTERNS.put(Blocks.DEEPSLATE_COAL_ORE, OrePattern.DEEPSLATE_COAL_ORE);
        PATTERNS.put(Blocks.IRON_ORE, OrePattern.IRON_ORE);
        PATTERNS.put(Blocks.DEEPSLATE_IRON_ORE, OrePattern.DEEPSLATE_IRON_ORE);
        PATTERNS.put(Blocks.COPPER_ORE, OrePattern.COPPER_ORE);
        PATTERNS.put(Blocks.DEEPSLATE_COPPER_ORE, OrePattern.DEEPSLATE_COPPER_ORE);
        PATTERNS.put(Blocks.GOLD_ORE, OrePattern.GOLD_ORE);
        PATTERNS.put(Blocks.DEEPSLATE_GOLD_ORE, OrePattern.DEEPSLATE_GOLD_ORE);
        PATTERNS.put(Blocks.REDSTONE_ORE, OrePattern.REDSTONE_ORE);
        PATTERNS.put(Blocks.DEEPSLATE_REDSTONE_ORE, OrePattern.DEEPSLATE_REDSTONE_ORE);
        PATTERNS.put(Blocks.LAPIS_ORE, OrePattern.LAPIS_ORE);
        PATTERNS.put(Blocks.DEEPSLATE_LAPIS_ORE, OrePattern.DEEPSLATE_LAPIS_ORE);
        PATTERNS.put(Blocks.EMERALD_ORE, OrePattern.EMERALD_ORE);
        PATTERNS.put(Blocks.DEEPSLATE_EMERALD_ORE, OrePattern.DEEPSLATE_EMERALD_ORE);
        PATTERNS.put(Blocks.DIAMOND_ORE, OrePattern.DIAMOND_ORE);
        PATTERNS.put(Blocks.DEEPSLATE_DIAMOND_ORE, OrePattern.DEEPSLATE_DIAMOND_ORE);
        PATTERNS.put(Blocks.NETHER_GOLD_ORE, OrePattern.NETHER_GOLD_ORE);
        PATTERNS.put(Blocks.NETHER_QUARTZ_ORE, OrePattern.NETHER_QUARTZ_ORE);
        PATTERNS.put(Blocks.ANCIENT_DEBRIS, OrePattern.ANCIENT_DEBRIS);
    }
}
