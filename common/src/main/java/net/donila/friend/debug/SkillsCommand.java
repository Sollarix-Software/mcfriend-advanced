package net.donila.friend.debug;

import net.donila.friend.talk.ЯзыкИгрока;
import net.donila.friend.platform.Platform;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.SkillTiers;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class SkillsCommand {
    private SkillsCommand() {
    }

    public static void register() {
        Platform.get().events().registerCommands(
                (dispatcher, registry, environment) -> dispatcher.register(
                    (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("навыки")
                                    .requires(кто -> кто.hasPermission(2)))
                                .then(
                                    ((LiteralArgumentBuilder)Commands.literal("уровень").executes(c -> уровни((CommandSourceStack)c.getSource(), 1)))
                                        .then(
                                            Commands.argument("сколько", IntegerArgumentType.integer(1, 100))
                                                .executes(c -> уровни((CommandSourceStack)c.getSource(), IntegerArgumentType.getInteger(c, "сколько")))
                                        )
                                ))
                            .then(Commands.literal("сброс").executes(c -> {
                                FightProgress.сброс();
                                return сказать((CommandSourceStack)c.getSource());
                            })))
                        .then(
                            ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("шахта")
                                        .then(
                                            ((LiteralArgumentBuilder)Commands.literal("уровень")
                                                    .executes(c -> уровниШахты((CommandSourceStack)c.getSource(), 1)))
                                                .then(
                                                    Commands.argument("сколько", IntegerArgumentType.integer(1, 100))
                                                        .executes(
                                                            c -> уровниШахты((CommandSourceStack)c.getSource(), IntegerArgumentType.getInteger(c, "сколько"))
                                                        )
                                                )
                                        ))
                                    .then(
                                        Commands.literal("опыт")
                                            .then(Commands.argument("сколько", IntegerArgumentType.integer(1, 100000)).executes(c -> {
                                                MineProgress.добавитьОпыт(IntegerArgumentType.getInteger(c, "сколько"));
                                                return сказатьШахта((CommandSourceStack)c.getSource());
                                            }))
                                    ))
                                .then(Commands.literal("сброс").executes(c -> {
                                    MineProgress.сброс();
                                    return сказатьШахта((CommandSourceStack)c.getSource());
                                }))
                        )
                        .then(веткаКоманда("садовничество", OpenSkills.САД, BoryaSkills.ГРЯДКА))
                        .then(веткаКоманда("животноводство", OpenSkills.СТАДО, BoryaSkills.ЗВЕРИ))
                )
            );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> веткаКоманда(String имя, String ветка, String узелБори) {
        return Commands.literal(имя)
            .then(
                Commands.literal("очко")
                    .executes(c -> очкоВетки(c.getSource(), ветка, узелБори, 1))
                    .then(
                        Commands.argument("сколько", IntegerArgumentType.integer(1, 5))
                            .executes(c -> очкоВетки(c.getSource(), ветка, узелБори, IntegerArgumentType.getInteger(c, "сколько")))
                    )
            )
            .then(
                Commands.literal("ступень")
                    .then(
                        Commands.argument("сколько", IntegerArgumentType.integer(0, 5))
                            .executes(c -> ступеньВетки(c.getSource(), ветка, узелБори, IntegerArgumentType.getInteger(c, "сколько")))
                    )
            )
            .then(Commands.literal("открыть").executes(c -> {
                OpenSkills.открыть(OpenSkills.БОРЯ, узелБори);
                return сказатьВетка(c.getSource(), ветка);
            }))
            .then(Commands.literal("сброс").executes(c -> {
                BranchPoints.сброс(ветка);
                return сказатьВетка(c.getSource(), ветка);
            }));
    }

    private static int очкоВетки(CommandSourceStack откуда, String ветка, String узелБори, int сколько) {
        OpenSkills.открыть(OpenSkills.БОРЯ, узелБори);
        BranchPoints.плюсОчко(ветка, сколько);
        return сказатьВетка(откуда, ветка);
    }

    private static int ступеньВетки(CommandSourceStack откуда, String ветка, String узелБори, int сколько) {
        if (сколько > 0) {
            OpenSkills.открыть(OpenSkills.БОРЯ, узелБори);
        }
        BranchPoints.поставитьСтупень(ветка, сколько);
        return сказатьВетка(откуда, ветка);
    }

    private static int сказатьВетка(CommandSourceStack откуда, String ветка) {
        String имя = OpenSkills.САД.equals(ветка) ? т(откуда, "Садовничество: ") : т(откуда, "Животноводство: ");
        откуда.sendSuccess(
            () -> Component.literal(
                имя
                    + т(откуда, "ступень ")
                    + SkillTiers.ступень(ветка)
                    + т(откуда, ", очков ")
                    + BranchPoints.очки(ветка)
                    + т(откуда, ", заработано ")
                    + BranchPoints.заработано(ветка)
            ),
            false
        );
        return 1;
    }

    private static int уровни(CommandSourceStack откуда, int сколько) {
        for (int i = 0; i < сколько; i++) {
            FightProgress.плюсУровень();
        }

        return сказать(откуда);
    }

    private static int сказать(CommandSourceStack откуда) {
        откуда.sendSuccess(() -> Component.literal(т(откуда, "Бой: уровень ") + FightProgress.уровень() + т(откуда, ", очков ") + FightProgress.очки()), false);
        return 1;
    }

    private static int уровниШахты(CommandSourceStack откуда, int сколько) {
        for (int i = 0; i < сколько; i++) {
            MineProgress.плюсУровень();
        }

        return сказатьШахта(откуда);
    }

    private static int сказатьШахта(CommandSourceStack откуда) {
        откуда.sendSuccess(
            () -> Component.literal(
                т(откуда, "Шахта: уровень ")
                    + MineProgress.уровень()
                    + т(откуда, ", очков ")
                    + MineProgress.очки()
                    + т(откуда, ", опыт ")
                    + MineProgress.опыт()
                    + т(откуда, " из ")
                    + MineProgress.нужноОпыта()
            ),
            false
        );
        return 1;
    }

    /** Ответ команды на языке того, кто её вызвал; из консоли — русский. */
    private static String т(CommandSourceStack откуда, String русский) {
        return ЯзыкИгрока.т(откуда.getPlayer(), русский);
    }
}
