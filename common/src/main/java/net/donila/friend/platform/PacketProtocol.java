package net.donila.friend.platform;

/** Wire identifiers and registration order for peers using this protocol. */
public final class PacketProtocol {
    private PacketProtocol() {}

    public static final int STYLE_NAME_LIMIT = net.donila.friend.entity.CompanionLooks.MAX_NAME * 2;
    public static final String HOME_BUY = "home_skill_buy_v2";
    public static final String FRIENDSHIP_BUY = "friendship_buy_v2";
    public static final boolean ORDERS_LAST = false;
}
