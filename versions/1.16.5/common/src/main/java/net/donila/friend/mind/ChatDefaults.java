package net.donila.friend.mind;

/** The serialized opt-in flag and its default belong to the config format. */
public abstract class ChatDefaults {
    static final boolean MODERN = false;

    @com.google.gson.annotations.SerializedName("chatEnabled")
    public boolean enabled = MODERN;
}
