package net.donila.friend.platform;

/** Wire identifiers and registration order for peers using this protocol. */
public final class PacketProtocol {
    private PacketProtocol() {}

    public static final String RECOVERY_BUY = "recovery_buy_v2";
    public static final String SKILL_BUY = "skill_purchase";
    public static final int SKILL_BRANCH_LIMIT = 16;
    public static final int SKILL_NODE_LIMIT = 48;

    public static final boolean LIVE_RECORD = false;
    public static final boolean LOCAL_PRESENTATION = !LIVE_RECORD;
    public static final boolean SEND_TREE = false;
    public static final boolean NOTIFY_EVERY_MINE_OPEN = false;

    public static final String HOME_BUY = "home_skill_buy_v2";
    public static final String FRIENDSHIP_BUY = "friendship_buy_v2";
    public static final boolean ORDERS_LAST = false;
}
