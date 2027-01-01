package net.donila.friend.forge.hub;

import java.net.IDN;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

/** Discovery data stays local. Only the directed, per-epoch tag goes to the service. */
final class PresenceTags {
    static final String PROTOCOL = "borya.presence.v1";

    private PresenceTags() {}

    static String endpoint(String host, int port) {
        if (port == -1) port = 25565;
        if (host == null || host.isBlank() || port < 1 || port > 65535) throw new IllegalArgumentException();
        if (host.startsWith("[") && host.endsWith("]")) {
            host = host.substring(1, host.length() - 1);
            if (!host.contains(":")) throw new IllegalArgumentException();
        }
        if (host.contains(":")) {
            // Restrict parsing to numeric literals. Never resolve a player's server name.
            if (!host.matches("[0-9A-Fa-f:.]{2,45}")) throw new IllegalArgumentException();
            try {
                byte[] bytes = InetAddress.getByName(host).getAddress();
                if (bytes.length == 16) return "[" + ipv6(bytes) + "]:" + port;
                return InetAddress.getByAddress(bytes).getHostAddress() + ":" + port;
            } catch (UnknownHostException invalid) {
                throw new IllegalArgumentException();
            }
        }
        String ascii = IDN.toASCII(host, IDN.USE_STD3_ASCII_RULES).toLowerCase(Locale.ROOT);
        if (ascii.endsWith(".")) ascii = ascii.substring(0, ascii.length() - 1);
        if (ascii.isEmpty() || ascii.length() > 253) throw new IllegalArgumentException();
        if (ascii.matches("[0-9]+(?:\\.[0-9]+){3}")) {
            String[] parts = ascii.split("\\.");
            for (int i = 0; i < parts.length; i++) {
                int value = Integer.parseInt(parts[i]);
                if (value > 255) throw new IllegalArgumentException();
                parts[i] = Integer.toString(value);
            }
            ascii = String.join(".", parts);
        }
        return ascii + ":" + port;
    }

    private static String ipv6(byte[] bytes) {
        int[] words = new int[8];
        int start = -1, longest = 1, run = 0;
        for (int i = 0; i < 8; i++) {
            words[i] = (bytes[2 * i] & 255) << 8 | (bytes[2 * i + 1] & 255);
            run = words[i] == 0 ? run + 1 : 0;
            if (run > longest) {
                start = i - run + 1;
                longest = run;
            }
        }
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            if (i == start) {
                text.append("::");
                i += longest - 1;
            } else {
                if (i > 0 && text.charAt(text.length() - 1) != ':') text.append(':');
                text.append(Integer.toHexString(words[i]));
            }
        }
        return text.toString();
    }

    static String tag(long epoch, byte[] salt, String endpoint, UUID owner, UUID viewer) {
        try {
            MessageDigest hash = MessageDigest.getInstance("SHA-256");
            field(hash, PROTOCOL.getBytes(StandardCharsets.UTF_8));
            field(hash, Long.toString(epoch).getBytes(StandardCharsets.UTF_8));
            field(hash, salt);
            field(hash, endpoint.getBytes(StandardCharsets.UTF_8));
            field(hash, bytes(owner));
            field(hash, bytes(viewer));
            return HexFormat.of().formatHex(hash.digest());
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static void field(MessageDigest hash, byte[] value) {
        hash.update(ByteBuffer.allocate(4).putInt(value.length).array());
        hash.update(value);
    }

    private static byte[] bytes(UUID profile) {
        return ByteBuffer.allocate(16).putLong(profile.getMostSignificantBits())
                .putLong(profile.getLeastSignificantBits()).array();
    }
}
