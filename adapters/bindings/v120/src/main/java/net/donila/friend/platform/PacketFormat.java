package net.donila.friend.platform;

/** Wire identifiers and registration order for peers using this protocol. */
abstract class PacketFormat {
    public static final String RECOVERY_BUY = "recovery_buy";
    public static final String SKILL_BUY = "skill_buy";
    public static final int SKILL_BRANCH_LIMIT = 32;
    public static final int SKILL_NODE_LIMIT = 32;

    static final PacketProtocol.Presentation PRESENTATION = PacketProtocol.Presentation.SERVER;

    public static final String HOME_BUY = "home_skill_buy";
    public static final String FRIENDSHIP_BUY = "friendship_buy";
    public static final boolean ORDERS_LAST = true;
}
