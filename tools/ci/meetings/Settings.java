package net.donila.friend.mind;

public final class Settings {
    private static final Settings INSTANCE = new Settings();
    public static Settings get() { return INSTANCE; }
    public boolean companionMeetings;
}
