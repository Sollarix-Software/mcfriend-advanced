package net.donila.friend.talk;

import java.util.Map;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.resources.ResourceLocation;

public final class Remark extends RemarkRules<ResourceLocation> {
    private static final Remark RULES = new Remark();

    @Override boolean available(BoryaEntity who, ResourceLocation kind, long now) {
        return Lines.know(kind) && who.said().may(kind, now);
    }

    @Override Lines.Phrase choose(BoryaEntity who, ResourceLocation kind, Set<String> exists, Set<String> need) {
        return Lines.aboutIt(kind, who, who.met(), who.getRandom(), exists, need);
    }

    @Override void remember(BoryaEntity who, ResourceLocation kind, long now) {
        who.said().willSay(kind, now);
        who.met().met(kind);
    }

    private Remark() {
    }

    public static boolean say2(BoryaEntity who, ResourceLocation kind, Object whose) {
        return say2(who, kind, whose, Set.of());
    }

    public static boolean say2(BoryaEntity who, ResourceLocation kind, Object whose, Set<String> exists) {
        return say2(who, kind, whose, exists, Set.of());
    }

    public static boolean say2(BoryaEntity who, ResourceLocation kind, Object whose, Set<String> exists, Set<String> need) {
        return say2(who, kind, whose, exists, need, Map.of());
    }

    public static boolean say2(BoryaEntity who, ResourceLocation kind, Object whose, Set<String> exists, Set<String> need, Map<String, String> word) {
        return say2(who, kind, whose, exists, need, word, null, null);
    }

    public static boolean say2(
        BoryaEntity who, ResourceLocation kind, Object whose, Set<String> exists, Set<String> need, Map<String, String> word, String gaze, String voice
    ) {
        return RULES.speak(who, kind, whose, exists, need, word, gaze, voice,
            who.level().getGameTime(), kind.getPath());
    }
}
