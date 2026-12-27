package net.donila.friend.entity;

/** Transient creation options. Loaded worlds use their saved companion registry instead. */
public interface CompanionMode {
    enum Choice { EXISTING, SHARED, PERSONAL }

    Choice mcfriend$choice();
    void mcfriend$choose(Choice choice);
}
