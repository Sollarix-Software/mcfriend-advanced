package net.donila.friend.skills;

import net.minecraft.nbt.NbtCompound;

/** Exercise the remote mirror before the integrated server takes over WorldSkills. */
public final class SkillMirrorAcceptance {
    private SkillMirrorAcceptance() {}

    public static void check() {
        NbtCompound data = new NbtCompound();
        data.putLong("прожито", BoryaProgress.need(2));
        data.putInt("очкиБоя", 2);
        WorldSkills.receive(data);
        try {
            require(BoryaProgress.points() == 2, "fresh mirror has wrong balance");
            require(SkillRules.buy("borya", "бой"), "ordinary purchase failed");
            require(!SkillRules.buy("borya", BoryaSkills.BAG_III) && BoryaProgress.points() == 1,
                "bag prerequisite bypassed or rejected request charged");
            require(SkillRules.buy("borya", BoryaSkills.BAG_II), "home purchase failed");
            require(!SkillRules.buy("borya", "и1"), "overspent Borya points");
            require(SkillRules.buy("fight", "м1") && !SkillRules.buy("fight", "м1")
                && FightProgress.points() == 1, "duplicate fight purchase charged");
            require(SkillRules.buy("fight", "б1"), "second fight purchase failed");
            var save = WorldSkills.get().writeNbt(new NbtCompound());
            WorldSkills.receive(null);
            require(!OpenSkills.fight(), "disconnect kept previous skills");
            WorldSkills.receive(save);
            require(OpenSkills.fight() && BoryaSkills.bagSlots() == 18 && BoryaProgress.points() == 0,
                "Borya balance or bag lost on reconnect");
            require(FightProgress.points() == 0 && FightProgress.take("м1") && FightProgress.take("б1"),
                "fight progress lost on reconnect");
            System.out.println("CI_LEGACY_SKILLS_OK");
        } finally {
            WorldSkills.receive(null);
        }
    }

    private static void require(boolean passed, String message) {
        if (!passed) throw new IllegalStateException(message);
    }
}
