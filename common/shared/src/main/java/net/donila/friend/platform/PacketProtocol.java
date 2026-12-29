package net.donila.friend.platform;

/** A protocol selects a presentation policy without changing channel IDs or registration order. */
public final class PacketProtocol extends PacketFormat {
    private PacketProtocol() {}

    enum Presentation {
        SERVER(true, true, true),
        LOCAL(false, false, false);

        final boolean liveRecord;
        final boolean sendTree;
        final boolean notifyEveryMineOpen;

        Presentation(boolean liveRecord, boolean sendTree, boolean notifyEveryMineOpen) {
            this.liveRecord = liveRecord;
            this.sendTree = sendTree;
            this.notifyEveryMineOpen = notifyEveryMineOpen;
        }
    }

    public static final boolean LIVE_RECORD = PRESENTATION.liveRecord;
    public static final boolean LOCAL_PRESENTATION = !LIVE_RECORD;
    public static final boolean SEND_TREE = PRESENTATION.sendTree;
    public static final boolean NOTIFY_EVERY_MINE_OPEN = PRESENTATION.notifyEveryMineOpen;
}
