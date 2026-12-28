package net.donila.friend.task;

import java.util.UUID;
import java.util.Map;
import net.donila.friend.entity.BoryaEntity;

public final class Pickaxe {
    long oreYouDatIn = -1;
    UUID oreYouDatWhomDat;
    boolean released;
    static int tierPickaxe() { return 3; }
    void releaseVein() { released = true; }
    Map<String, Integer> own2(BoryaEntity who) { return who.cargo; }
}
