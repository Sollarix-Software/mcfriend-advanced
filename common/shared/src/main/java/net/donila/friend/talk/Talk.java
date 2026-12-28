package net.donila.friend.talk;

import java.util.List;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class Talk {
    public static final String SILENT = "молчит";
    public static final String GAVE_THING = "дал вещь";
    public static final int LONGEST_WAIT = 600;
    static final String COMMAND = "mcfriend";
    static final int SILENCE = -1;
    private static final Conversation<Line> SESSION = new Conversation<>(Line::new);

    private Talk() {}

    public static Line begin(BoryaEntity who, ServerPlayer to, String name, String task, List<String> answers,
                             boolean wait, int seconds, boolean llm, Object whose) {
        MinecraftServer server = to.server;
        return SESSION.begin(who, to.getUUID(), who.getUUID(), who.allowsControl(to),
            server.getTickCount(), who.level().getGameTime(), name, task, answers, wait, seconds, llm, whose,
            notice -> to.sendSystemMessage(Component.literal(notice).withStyle(ChatFormatting.DARK_GRAY)),
            line -> to.sendSystemMessage(who.getName().copy().append(buttons(line, to))));
    }

    private static Component buttons(Line line, ServerPlayer to) {
        MutableComponent row = Component.literal("  ");
        Conversation.buttons(line, PlayerLanguage.code(to), (label, hint, command, silent) -> {
            row.append(Component.literal(label).withStyle(style -> style.withColor(silent ? ChatFormatting.GRAY : ChatFormatting.YELLOW)
                .withClickEvent(new ClickEvent(Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal(hint)))));
            if (!silent) row.append(" ");
        });
        return row;
    }

    static Reply answer(long id, int index, ServerPlayer from) {
        return SESSION.answer(id, index, from.getUUID());
    }

    public static void gift(BoryaEntity who, Player from, ItemStack what) {
        if (from == null || what == null || what.isEmpty()) return;
        SESSION.gift(who.getUUID(), from.getUUID(), line -> {
            line.given = what.copy();
            line.giver = from;
        });
    }

    public static void cancel(Line line) { SESSION.cancel(line); }
    public static void hold(Line line) { SESSION.hold(line); }
    static void cancelFor(UUID player) { SESSION.cancelFor(player); }
    public static void tick(MinecraftServer server) { SESSION.tick(server.getTickCount()); }

    public static final class Line extends Conversation.Exchange {
        ItemStack given = ItemStack.EMPTY;
        Player giver;

        private Line(long id, UUID player, UUID asked, List<String> answers, boolean wantsGift, long until) {
            super(id, player, asked, answers, wantsGift, until);
        }

        public ItemStack given() { return given; }
        public Player giver() { return giver; }
    }

    record Reply(boolean taken, String text) {
    }
}
