package net.donila.friend.platform;

/** Wire identifiers and registration order for peers using this protocol. */
public final class PacketProtocol {
    private PacketProtocol() {}

    public static final String RECOVERY_BUY = "recovery_buy";
    public static final String SKILL_BUY = "skill_buy";
    public static final int SKILL_BRANCH_LIMIT = 32;
    public static final int SKILL_NODE_LIMIT = 32;

    public static final boolean LIVE_RECORD = true;
    public static final boolean LOCAL_PRESENTATION = !LIVE_RECORD;
    public static final boolean SEND_TREE = true;
    public static final boolean NOTIFY_EVERY_MINE_OPEN = true;

    public static final String HOME_BUY = "home_skill_buy";
    public static final String FRIENDSHIP_BUY = "friendship_buy";
    public static final boolean ORDERS_LAST = true;
}
