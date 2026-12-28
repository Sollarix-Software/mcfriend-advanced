package net.donila.friend.client.skills;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.ToIntFunction;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.BranchPerks;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.skills.BuildingProgress;
import net.donila.friend.skills.FriendshipProgress;
import net.donila.friend.skills.FriendshipRules;
import net.donila.friend.skills.HomeSkillNetwork;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Language;

/** A tooltip and its click target must use the same source of unlock and prerequisite information. */
@ClientOnly
final class BranchHints {
    private final Branches.Branch branch;

    BranchHints(Branches.Branch branch) {
        this.branch = branch;
    }

    boolean recovery(Branches.Node n) {
        return OpenSkills.BORYA.equals(branch.id()) && BoryaSkills.bit(n.id()) != 0 && BranchScreen.supportsRecovery();
    }

    Branches.Kind kind(Branches.Node n) {
        if (BoryaSkills.homeSkillIndex(n.id()) >= 0) {
            return HomeSkillNetwork.learned(n.id()) ? Branches.Kind.EXISTS : Branches.Kind.MAY;
        }
        if (n.kind() == Branches.Kind.EMPTY) return Branches.Kind.EMPTY;
        boolean learned = recovery(n) ? BranchScreen.recoveryLearned(n.id())
            : FriendshipProgress.BRANCH.equals(branch.id()) ? BranchScreen.friendshipLearned(n.id())
            : OpenSkills.opens(branch.id(), n.id());
        return learned ? Branches.Kind.EXISTS : Branches.Kind.MAY;
    }

    private String previous(Branches.Node n) {
        String required = null;
        if (BoryaSkills.BAG_III.equals(n.id())) required = BoryaSkills.BAG_II;
        if (BoryaSkills.BUILD_II.equals(n.id())) required = BoryaSkills.BUILD_I;
        if (BoryaSkills.TACZ_RELOAD.equals(n.id())) required = BoryaSkills.TACZ_SINGLE;
        if (BoryaSkills.TACZ_SEQUENCE.equals(n.id())) required = BoryaSkills.TACZ_RELOAD;
        if (this.branch == Branches.FRIENDSHIP) {
            List<String> alternatives = new ArrayList<>();
            for (String id : FriendshipRules.alternatives(n.id())) {
                String name = prerequisiteName(id);
                if (name.isEmpty()) return "";
                alternatives.add(name);
            }
            return String.join(" / ", alternatives);
        }
        if (BranchPoints.own2(this.branch.id())) {
            required = BranchPerks.prerequisite(this.branch.id(), n.id());
        } else if (n.id().matches("и[2-5]")) {
            required = "и" + (n.id().charAt(1) - '1');
        }
        return prerequisiteName(required);
    }

    private String prerequisiteName(String id) {
        if (id == null) return "";
        for (Branches.Node node : this.branch.node()) {
            if (id.equals(node.id()) && this.kind(node) != Branches.Kind.EXISTS) {
                return node.name().toLowerCase(Locale.ROOT);
            }
        }
        return "";
    }

    boolean may(Branches.Node n) {
        if (BoryaSkills.homeSkillIndex(n.id()) >= 0) return HomeSkillNetwork.reachable(n.id());
        if (this.recovery(n)) return BranchScreen.recoveryAvailable(n.id());
        if (BranchPoints.own2(this.branch.id())) {
            return BranchPoints.reachable(this.branch.id(), n.id(), BranchPerks.prerequisite(this.branch.id(), n.id()));
        }
        if (FriendshipProgress.BRANCH.equals(this.branch.id())) {
            return BranchScreen.friendshipReachable(n.id());
        }
        return BoryaProgress.reachable(n.id());
    }

    static List<String> wrap(String text, int limit, ToIntFunction<String> width) {
        List<String> rows = new ArrayList<>();
        if (text == null || text.isEmpty()) return rows;
        String line = "";
        for (String word : text.split(" ")) {
            String trial = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && width.applyAsInt(trial) > limit) {
                rows.add(line);
                line = word;
            } else {
                line = trial;
            }
        }
        if (!line.isEmpty()) rows.add(line);
        return rows;
    }

    static String pointHint(String id) {
        if (SkillOverview.friendship(id)) return "проведи время вместе с Борей";
        switch (id) {
            case BuildingProgress.BRANCH: return "дай Боре закончить ремонт";
            case OpenSkills.GARDEN: return "поработай на грядках";
            case OpenSkills.HERD: return "покорми зверей";
            default: return "заработай его делом ветки";
        }
    }

    List<FightScreen.TextRow> rows(Branches.Node n, ToIntFunction<String> width) {
        if (n.kind() == Branches.Kind.EMPTY) {
            return List.of(
                new FightScreen.TextRow(Language.tr(this.branch.row().get(n.row())) + Language.tr(" — ступень ") + n.st(), 16777215),
                new FightScreen.TextRow("Что здесь будет — решим.", 11184810)
            );
        }

        FightScreen.TextRow how;
        if (this.recovery(n) && !BranchScreen.recoveryAvailable(n.id())) {
            String key = BoryaSkills.FIRST_AID.equals(n.id())
                ? "mcfriend.recovery.unavailable.first_aid" : "mcfriend.recovery.unavailable.return_items";
            how = new FightScreen.TextRow(BranchScreen.translate(key), 9079434);
        } else if (this.kind(n) == Branches.Kind.EXISTS) {
            how = new FightScreen.TextRow("Взято", 5635925);
        } else if (!this.may(n)) {
            String prerequisite = this.previous(n);
            how = new FightScreen.TextRow(prerequisite.isEmpty() ? Language.tr("Недоступно") : Language.tr("Сначала: ") + prerequisite, 9079434);
        } else {
            boolean building = this.branch == Branches.BUILDING;
            boolean friendship = this.branch == Branches.FRIENDSHIP;
            if ((building || friendship || BranchPoints.own2(branch.id())) && SkillOverview.points(branch.id()) <= 0) {
                String than = Language.tr(pointHint(branch.id()));
                how = new FightScreen.TextRow(Language.tr("Нужно очко — ") + than, 16755200);
            } else {
                how = new FightScreen.TextRow("Можно взять — нужно очко", 16755200);
                how.tail = Language.tr(FightScreen.EASTER_EGG);
                how.tail2 = Language.tr(FightScreen.EASTER_EGG_2);
            }
        }

        List<FightScreen.TextRow> line = new ArrayList<>();
        line.add(new FightScreen.TextRow(n.name(), 16777215));
        for (String piece3 : wrap(n.what(), 220, width)) {
            line.add(new FightScreen.TextRow(piece3, 11184810));
        }
        if ("borya".equals(this.branch.id())) {
            for (String piece3 : wrap(Language.tr("Ряды независимы — любой можно начинать первым."), 220, width)) {
                line.add(new FightScreen.TextRow(piece3, 8026746));
            }
        }
        if (Branches.BUGGED2.contains(n.id())) {
            line.add(new FightScreen.TextRow("Пока очень забаговано", 16733525));
        }

        if (!n.place3()) {
            line.add(new FightScreen.TextRow("Место в древе — не решено", 9079434));
        }

        line.add(how);
        return line;
    }
}
