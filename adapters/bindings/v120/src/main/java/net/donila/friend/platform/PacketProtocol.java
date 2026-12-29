package net.donila.friend.platform;

/** Wire identifiers and registration order for peers using this protocol. */
public final class PacketProtocol {
    private PacketProtocol() {}

    public static final int STYLE_NAME_LIMIT = 32767;
    public static final String HOME_BUY = "home_skill_buy";
    public static final String FRIENDSHIP_BUY = "friendship_buy";
    public static final boolean ORDERS_LAST = true;
}
