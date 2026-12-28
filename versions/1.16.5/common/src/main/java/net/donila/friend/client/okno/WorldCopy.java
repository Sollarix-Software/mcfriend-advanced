/*
 * Decompiled with CFR 0.152.
 * Порт 1.21.1 -> 1.16.5 (yarn), сверено javap:
 * - ChunkSection(Registry<Biome>) (1.21) -> ChunkSection(int yOffset); readDataPacket -> fromPacket.
 *   В 1.16.5 секции НЕ хранят биомы (биомы на уровне чанка, BiomeArray); пакет секции = только блоки.
 *   место(): биом берётся из клиентского мира (getBiomeAccess) — отклонение, помечено в отчёте.
 * - ChunkNibbleArray(int) в 1.16.5 protected и принимает РАЗМЕР, не значение заполнения;
 *   заполнение нибблом делается вручную byte[2048].
 * - BlockView 1.16.5 без getBottomY; ColorResolver = net.minecraft.world.level.ColorResolver.
 * - blocksMovement() в 1.16.5 на Material, не на BlockState.
 * - MatchException (Java 21) не компилируется под release 16 -> обычный switch.
 * - RegistryKeys.BIOME (1.21) -> Registry.BIOME_KEY.
 */
package net.donila.friend.client.okno;

import net.donila.friend.platform.ClientOnly;

import io.netty.buffer.Unpooled;
import java.util.Arrays;
import net.donila.friend.okno.BoryaWindowWorld;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.fluid.FluidState;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockRenderView;
import net.minecraft.world.LightType;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.ChunkNibbleArray;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.light.LightingProvider;
import net.minecraft.world.level.ColorResolver;

@ClientOnly
public final class WorldCopy extends WindowSections
implements BlockRenderView {
    public static final WorldCopy HE = new WorldCopy();

    private WorldCopy() {
    }

    static void accepted2(BoryaWindowWorld m) {
        MinecraftClient game = MinecraftClient.getInstance();
        if (game.world == null || !(game.currentScreen instanceof BoryaWindowScreen)) {
            return;
        }
        HE.take2(m, (Registry<Biome>)game.world.getRegistryManager().get(Registry.BIOME_KEY));
    }

    /*
     * Параметр места сохранён для совместимости формы; в 1.16.5 ChunkSection биомов не содержит,
     * биом для место() читается из клиентского мира (та же карта вокруг Бори).
     */
    void take2(BoryaWindowWorld m, Registry<Biome> place2) {
        apply(m, toward -> {
            ChunkSection section = new ChunkSection(ChunkSectionPos.unpackY(toward.where()));
            section.fromPacket(new PacketByteBuf(Unpooled.wrappedBuffer(toward.block2())));
            return new Piece(section, layer2(toward.sky()), layer2(toward.lightN()));
        });
    }

    @Override long sectionKey(int x, int y, int z) { return ChunkSectionPos.asLong(x, y, z); }
    @Override int sectionX(long key) { return ChunkSectionPos.unpackX(key); }
    @Override int sectionY(long key) { return ChunkSectionPos.unpackY(key); }
    @Override int sectionZ(long key) { return ChunkSectionPos.unpackZ(key); }

    @Override boolean solid(Piece piece, int x, int y, int z) {
        BlockState block = piece.block2.getBlockState(x, y, z);
        return block.getMaterial().blocksMovement() || !block.getFluidState().isEmpty();
    }

    /*
     * 1.16.5: ChunkNibbleArray(byte[2048]) публичный; заполняющий конструктор protected и про размер.
     * Семантика 1.21 (заполнить нибблом значения) воспроизводится вручную.
     */
    private static ChunkNibbleArray layer2(byte[] b) {
        if (b.length == 2048) {
            return new ChunkNibbleArray(b);
        }
        int v = b.length > 0 ? b[0] & 0xF : 0;
        byte[] full = new byte[2048];
        Arrays.fill(full, (byte)((v << 4) | v));
        return new ChunkNibbleArray(full);
    }

    ChunkSection section(long where) {
        Piece toward = (Piece)this.piece2.get(where);
        return toward == null ? null : toward.block2;
    }

    /*
     * Отклонение 1.16.5: биомов в пакете секций нет (секции 1.16.5 хранят только блоки);
     * биом читается из клиентского мира в той же точке. Для другого измерения Бори биом
     * может не совпасть с серверным (влияет только на цвет неба/воды/осадки в окне).
     */
    Biome place3(int x, int y, int z) {
        Piece toward = this.piece3(x, y, z);
        if (toward == null) {
            return null;
        }
        MinecraftClient game = MinecraftClient.getInstance();
        if (game.world == null) {
            return null;
        }
        return game.world.getBiomeAccess().getBiome(new BlockPos(x, y, z));
    }

    public boolean exists(BlockPos p) {
        return this.piece3(p.getX(), p.getY(), p.getZ()) != null;
    }

    public BlockState getBlockState(BlockPos pos) {
        Piece toward = this.piece3(pos.getX(), pos.getY(), pos.getZ());
        return toward == null ? Blocks.AIR.getDefaultState() : toward.block2.getBlockState(pos.getX() & 0xF, pos.getY() & 0xF, pos.getZ() & 0xF);
    }

    public FluidState getFluidState(BlockPos pos) {
        return this.getBlockState(pos).getFluidState();
    }

    public BlockEntity getBlockEntity(BlockPos pos) {
        return null;
    }

    public int getHeight() {
        return 4096;
    }

    public float getBrightness(Direction direction, boolean shaded) {
        if (!shaded) {
            return 1.0f;
        }
        switch (direction) {
            case DOWN: return 0.5f;
            case UP: return 1.0f;
            case NORTH:
            case SOUTH: return 0.8f;
            case WEST:
            case EAST: return 0.6f;
            default: throw new IllegalStateException("неизвестное направление: " + direction);
        }
    }

    public LightingProvider getLightingProvider() {
        MinecraftClient game = MinecraftClient.getInstance();
        return game.world != null ? game.world.getLightingProvider() : null;
    }

    public int getLightLevel(LightType type, BlockPos pos) {
        Piece toward = this.piece3(pos.getX(), pos.getY(), pos.getZ());
        if (toward == null) {
            return type == LightType.SKY ? 15 : 0;
        }
        return (type == LightType.SKY ? toward.sky : toward.lightN).get(pos.getX() & 0xF, pos.getY() & 0xF, pos.getZ() & 0xF);
    }

    public int getBaseLightLevel(BlockPos pos, int ambientDarkness) {
        return Math.max(this.getLightLevel(LightType.BLOCK, pos), this.getLightLevel(LightType.SKY, pos) - ambientDarkness);
    }

    public int getColor(BlockPos pos, ColorResolver colorResolver) {
        int r = 0;
        int g = 0;
        int b = 0;
        int n = 0;
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                Biome place3 = this.place3(pos.getX() + dx, pos.getY(), pos.getZ() + dz);
                if (place3 == null) continue;
                int c = colorResolver.getColor(place3, (double)(pos.getX() + dx), (double)(pos.getZ() + dz));
                r += c >> 16 & 0xFF;
                g += c >> 8 & 0xFF;
                b += c & 0xFF;
                ++n;
            }
        }
        if (n == 0) {
            return 0xFFFFFF;
        }
        return r / n << 16 | g / n << 8 | b / n;
    }

    @ClientOnly
    record Piece(ChunkSection block2, ChunkNibbleArray sky, ChunkNibbleArray lightN) {
    }
}
