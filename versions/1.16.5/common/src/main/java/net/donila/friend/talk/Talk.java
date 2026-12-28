/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.talk;
import net.minecraft.text.LiteralText;

import java.util.List;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class Talk {
    public static final String SILENT = "молчит";
    public static final String GAVE_THING = "дал вещь";
    public static final int LONGEST_WAIT = 600;
    static final String COMMAND = "mcfriend";
    static final int SILENCE = -1;
    private static final Conversation<Line> SESSION = new Conversation<>(Line::new);

    private Talk() {}

    public static Line begin(BoryaEntity who, ServerPlayerEntity to, String name, String task, List<String> answers,
                             boolean wait, int seconds, boolean llm, Object whose) {
        MinecraftServer server = to.server;
        return SESSION.begin(who, to.getUuid(), who.getUuid(), who.allowsControl(to),
            server.getTicks(), who.getEntityWorld().getTime(), name, task, answers, wait, seconds, llm, whose,
            notice -> to.sendMessage(new LiteralText(notice).formatted(Formatting.DARK_GRAY), false),
            line -> to.sendMessage(who.getName().shallowCopy().append(buttons(line, to)), false));
    }

    private static Text buttons(Line line, ServerPlayerEntity to) {
        MutableText row = new LiteralText("  ");
        Conversation.buttons(line, PlayerLanguage.code(to), (label, hint, command, silent) -> {
            row.append(new LiteralText(label).styled(style -> style.withColor(silent ? Formatting.GRAY : Formatting.YELLOW)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new LiteralText(hint)))));
            if (!silent) row.append(" ");
        });
        return row;
    }

    static Reply answer(long id, int index, ServerPlayerEntity from) {
        return SESSION.answer(id, index, from.getUuid());
    }

    public static void gift(BoryaEntity who, PlayerEntity from, ItemStack what) {
        if (from == null || what == null || what.isEmpty()) return;
        SESSION.gift(who.getUuid(), from.getUuid(), line -> {
            line.given = what.copy();
            line.giver = from;
        });
    }

    public static void cancel(Line line) { SESSION.cancel(line); }
    public static void hold(Line line) { SESSION.hold(line); }
    static void cancelFor(UUID player) { SESSION.cancelFor(player); }
    public static void tick(MinecraftServer server) { SESSION.tick(server.getTicks()); }

    public static final class Line extends Conversation.Exchange {
        ItemStack given = ItemStack.EMPTY;
        PlayerEntity giver;

        private Line(long id, UUID player, UUID asked, List<String> answers, boolean wantsGift, long until) {
            super(id, player, asked, answers, wantsGift, until);
        }

        public ItemStack given() { return given; }
        public PlayerEntity giver() { return giver; }
    }

    record Reply(boolean taken, String text) {
    }
}
