package net.donila.friend.entity;

/** Transient creation options. Loaded worlds use their saved companion registry instead. */
public interface CompanionMode {
    enum Choice { EXISTING, SHARED, PERSONAL }

    /** Zero for ordinary worlds, 1..4 for an explicitly confirmed story. */
    int mcfriend$story();
    void mcfriend$story(int difficulty);

    Choice mcfriend$choice();
    void mcfriend$choose(Choice choice);
}
