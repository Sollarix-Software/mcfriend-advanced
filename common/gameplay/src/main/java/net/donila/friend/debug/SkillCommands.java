package net.donila.friend.debug;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.function.IntSupplier;
import net.donila.friend.skills.*;

/** The platform supplies permissions, the active player's scope and translated feedback. */
abstract class SkillCommands<S> {
    // The game must be able to serialize this argument when sending the command tree.
    abstract ArgumentType<Integer> amountType(int min, int max);
    abstract int scoped(S source, IntSupplier command) throws CommandSyntaxException;
    abstract String tr(S source, String text);
    abstract void reply(S source, String text);

    final LiteralArgumentBuilder<S> tree(LiteralArgumentBuilder<S> root) {
        return root.then(level(false)).then(reset(false))
            .then(LiteralArgumentBuilder.<S>literal("mine")
                .then(level(true)).then(reset(true))
                .then(amount("xp", 1, 100000, false, (source, value) -> {
                    MineProgress.addExperience(value);
                    report(source, true);
                })))
            .then(branch("gardening", OpenSkills.GARDEN, BoryaSkills.BED))
            .then(branch("husbandry", OpenSkills.HERD, BoryaSkills.BEAST));
    }

    private LiteralArgumentBuilder<S> level(boolean mine) {
        return amount("level", 1, 100, true, (source, count) -> {
            for (int i = 0; i < count; i++) {
                if (mine) MineProgress.plusLevelN();
                else FightProgress.plusLevelN();
            }
            report(source, mine);
        });
    }

    private LiteralArgumentBuilder<S> reset(boolean mine) {
        return LiteralArgumentBuilder.<S>literal("reset").executes(c -> scoped(c.getSource(), () -> {
            if (mine) MineProgress.reset();
            else FightProgress.reset();
            report(c.getSource(), mine);
            return 1;
        }));
    }

    private void report(S source, boolean mine) {
        reply(source, mine
            ? tr(source, "Шахта: уровень ") + MineProgress.levelN() + tr(source, ", очков ") + MineProgress.points()
                + tr(source, ", опыт ") + MineProgress.experience() + tr(source, " из ") + MineProgress.needExperience()
            : tr(source, "Бой: уровень ") + FightProgress.levelN() + tr(source, ", очков ") + FightProgress.points());
    }

    private LiteralArgumentBuilder<S> branch(String name, String branch, String node) {
        return LiteralArgumentBuilder.<S>literal(name)
            .then(amount("point", 1, 5, true, (source, count) -> {
                OpenSkills.opens2(OpenSkills.BORYA, node);
                BranchPoints.plusPoints(branch, count);
                reportBranch(source, branch);
            }))
            .then(amount("tier", 0, 5, false, (source, tier) -> {
                if (tier > 0) OpenSkills.opens2(OpenSkills.BORYA, node);
                BranchPoints.setDownTier(branch, tier);
                reportBranch(source, branch);
            }))
            .then(LiteralArgumentBuilder.<S>literal("unlock").executes(c -> scoped(c.getSource(), () -> {
                OpenSkills.opens2(OpenSkills.BORYA, node);
                return reportBranch(c.getSource(), branch);
            })))
            .then(LiteralArgumentBuilder.<S>literal("reset").executes(c -> scoped(c.getSource(), () -> {
                BranchPoints.reset(branch);
                return reportBranch(c.getSource(), branch);
            })));
    }

    private int reportBranch(S source, String branch) {
        reply(source, tr(source, OpenSkills.GARDEN.equals(branch) ? "Садовничество: " : "Животноводство: ")
            + tr(source, "ступень ") + SkillTiers.tier(branch) + tr(source, ", очков ") + BranchPoints.points(branch)
            + tr(source, ", заработано ") + BranchPoints.earned(branch));
        return 1;
    }

    private LiteralArgumentBuilder<S> amount(String name, int min, int max, boolean defaultOne,
            java.util.function.ObjIntConsumer<S> action) {
        LiteralArgumentBuilder<S> literal = LiteralArgumentBuilder.literal(name);
        if (defaultOne) literal.executes(c -> scoped(c.getSource(), () -> {
            action.accept(c.getSource(), 1);
            return 1;
        }));
        return literal.then(RequiredArgumentBuilder.<S, Integer>argument("amount", amountType(min, max))
            .executes(c -> scoped(c.getSource(), () -> {
                action.accept(c.getSource(), c.getArgument("amount", Integer.class));
                return 1;
            })));
    }
}
