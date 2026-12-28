package net.donila.friend.net;

/** Loader-neutral packet codec (1.16.5 has no vanilla StreamCodec). */
public interface PacketCodec<B, V> {
    /** VarInt length followed by packed BlockPos values. The vanilla reader is client-only. */
    static long[] readPositions(net.minecraft.network.PacketByteBuf buf) {
        int count = buf.readVarInt();
        if (count < 0 || count > buf.readableBytes() / Long.BYTES) {
            throw new IllegalArgumentException("Invalid block position count " + count);
        }
        long[] result = new long[count];
        for (int i = 0; i < count; i++) result[i] = buf.readLong();
        return result;
    }

    V decode(B buf);

    void encode(B buf, V value);

    static <B, V> PacketCodec<B, V> ofStatic(Encoder<B, V> encoder, Decoder<B, V> decoder) {
        return new PacketCodec<B, V>() {
            @Override
            public V decode(B buf) {
                return decoder.decode(buf);
            }

            @Override
            public void encode(B buf, V value) {
                encoder.encode(buf, value);
            }
        };
    }

    static <B, V> PacketCodec<B, V> unit(V value) {
        return new PacketCodec<B, V>() {
            @Override
            public V decode(B buf) {
                return value;
            }

            @Override
            public void encode(B buf, V ignored) {
            }
        };
    }

    interface Encoder<B, V> {
        void encode(B buf, V value);
    }

    interface Decoder<B, V> {
        /** VarInt length followed by packed BlockPos values. The vanilla reader is client-only. */
    static long[] readPositions(net.minecraft.network.PacketByteBuf buf) {
        int count = buf.readVarInt();
        if (count < 0 || count > buf.readableBytes() / Long.BYTES) {
            throw new IllegalArgumentException("Invalid block position count " + count);
        }
        long[] result = new long[count];
        for (int i = 0; i < count; i++) result[i] = buf.readLong();
        return result;
    }

    V decode(B buf);
    }
}