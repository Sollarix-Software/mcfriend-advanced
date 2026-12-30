package net.donila.friend.entity;
import java.util.Collections;
import net.donila.friend.diary.Diary;
import net.donila.friend.glow.ActiveSearch;
import net.donila.friend.glow.GlowSettings;
import java.util.function.BooleanSupplier;
import net.donila.friend.McFriend;
import net.donila.friend.debug.ActionLog;
import net.donila.friend.drop.Drops;
import net.donila.friend.module.emotecraft.BoryaGesture;
import net.donila.friend.module.emotecraft.EmotecraftModule;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.talk.Talk;
import net.donila.friend.task.Gear;
import net.donila.friend.task.Task;

/** Events common to Minecraft entities across versions. */
final class CompanionHooks {
    private CompanionHooks() {}

    static boolean pull(BoryaEntity who, BoryaEntity.Drop drop) {
        if (who.hasBagOverflow()) return false;
        boolean taken = false;
        for (Drops.Taken item : Drops.gather(who, drop.item.getBoundingBox(), who::stow, Drops.AGED.and(e -> e == drop.item))) {
            who.take(item);
            taken = true;
        }
        return taken;
    }

    static boolean wants(BoryaEntity who, BoryaEntity.Drop drop) {
        long now = who.behaviorTime();
        who.wants.values().removeIf(w -> w.to() < now);
        for (BoryaEntity.Wants want : who.wants.values()) if (want.what().test(drop.item)) return true;
        return false;
    }

    static boolean returning(BoryaEntity who, BoryaEntity.Drop drop) {
        BoryaEntity.Wants want = who.wants.get("обратно");
        return want != null && want.what().test(drop.item) && want.to() >= who.behaviorTime();
    }

    static void gift(BoryaEntity who, BoryaEntity.Gift gift) {
        if (gift.player == null || gift.stack.isEmpty()) return;
        if (who.serverSide() && !gift.player.isSpectator()) {
            who.relations().gift(CompanionWorld.id(gift.player), net.donila.friend.food.Food.edible(gift.stack), who.behaviorTime());
        }
        Task task = who.tasks().current();
        who.diary().write(who.behaviorTime(), BoryaEntity.GAVE, gift.name(), gift.id(), gift.stack.getCount(),
            task == null ? "" : task.name());
        Talk.gift(who, gift.player, gift.stack);
        EmotecraftModule.play(who, BoryaGesture.CHEER);
    }

    static boolean gesture(BoryaEntity who, byte event) {
        if (event == BoryaEntity.DYED) {
            who.looks.dyed(who.walkAge());
            return true;
        }
        BoryaGesture received = BoryaGesture.fromEvent(event);
        if (received == null) return false;
        who.gesture = received;
        who.gestureStartedAt = who.walkAge();
        who.gestureUntil = who.walkAge() + received.duration();
        return true;
    }

    static void broken(BoryaEntity who, Object item, boolean armor, boolean hand, Runnable tool) {
        if (who.clientWorld()) return;
        if (armor) {
            McFriend.LOGGER.info("Боря: сломалась броня — {}", item);
            Remark.say2(who, Lines.FIGHT_BROKE, null, Collections.singleton("броня"));
            Gear.wearIt(who);
        }
        if (hand) tool.run();
    }

    static void retaliate(BoryaEntity who, boolean canDamage, Runnable swing, BooleanSupplier damage, Runnable push) {
        who.changeDueWhomDat = null;
        swing.run();
        boolean wounded = canDamage && damage.getAsBoolean();
        if (!wounded) push.run();
        McFriend.LOGGER.info("Боря: третий удар во сне — дал сдачи{}", wounded ? "" : " (толчком, без урона)");
    }

    static void hurt(BoryaEntity who, boolean player, Runnable apply) {
        if (player) return;
        float before = who.getHealth();
        apply.run();
        if (who.getHealth() < before) who.sufferedIn = who.behaviorTime();
    }

    static void death(BoryaEntity who, boolean bypass, Runnable vanilla, Runnable collapse) {
        if (who.clientWorld() || bypass) {
            vanilla.run();
            return;
        }
        who.setHealth(1.0F);
        if (!who.perished()) collapse.run();
    }

    static boolean protectedFrom(BoryaEntity who, boolean bypass, BooleanSupplier vanilla) {
        return who.perished() && !bypass || vanilla.getAsBoolean();
    }

    static void hold(BoryaEntity who, BooleanSupplier removed, Runnable chunk) {
        if (!who.serverSide() || !who.isAlive() || removed.getAsBoolean()) return;
        chunk.run();
        OwnLoading.hold(who);
    }

    static void cleanup(BoryaEntity who, Runnable release, BooleanSupplier destroy) {
        if (who.meetings != null) who.cancelMeeting();
        ActionLog.forget(who.panelId(), who.clientWorld());
        if (!who.clientWorld()) {
            who.cancelRouteSearch();
            release.run();
            if (destroy.getAsBoolean()) who.otherWorld.release2(who);
        }
    }

    static void notifyOverflow(BoryaEntity who) {
        java.util.Optional.ofNullable(net.donila.friend.task.Inventory.you(who))
            .ifPresent(player -> who.answer2(McFriend.id("inventory_overflow"), player));
    }

    static void diary(boolean dynamite) {
        Diary.category2(BoryaEntity.WILL_SAY, Diary.Category.YOU_AND_HE);
        Diary.category2(BoryaEntity.WILL_SAY_BEAST_PLAYER, Diary.Category.YOU_AND_HE);
        Diary.category2(BoryaEntity.WILL_SAY_BEAST, Diary.Category.IMPRESSIONS);
        Diary.category2(BoryaEntity.WILL_SAY_ABOUT_IT_SKY, Diary.Category.IMPRESSIONS);
        Diary.category2(BoryaEntity.THROW_TALK, Diary.Category.DANGER);
        Diary.category2(BoryaEntity.WILL_SAY_ABOUT_IT_THUNDER, Diary.Category.DANGER);
        Diary.category2(BoryaEntity.FLINCH, Diary.Category.DANGER);
        Diary.category2(BoryaEntity.TNT_PLAYER, Diary.Category.YOU_AND_HE);
        if (dynamite) Diary.category2("заметил динамит", Diary.Category.DANGER);
        Diary.category2(BoryaEntity.PERISHED, Diary.Category.DANGER);
    }

    static boolean glowing(BoryaEntity who, boolean vanilla) {
        return vanilla || !who.clientWorld() && ActiveSearch.tracks(CompanionWorld.id(who));
    }

    static int glowColor(BoryaEntity who, int alpha, BooleanSupplier glowing, java.util.function.IntSupplier vanilla) {
        return who.clientWorld() && glowing.getAsBoolean() ? alpha | GlowSettings.glow() : vanilla.getAsInt();
    }

    static void arrival(BoryaEntity who) {
        BoryaEntity.Arrival message = who.arrivalMessage();
        who.youWillComeKind = null;
        who.youWillComeWhomDat = null;
        who.grumbling2(message.kind, Collections.emptySet(), message.player);
        McFriend.LOGGER.info("Боря: ты подошёл — «{}»", message.kind.getPath());
    }

    static void gaze(BoryaEntity who, Object owner, Runnable update) {
        if (who.lookWhose == owner && who.lookOnPrep != null) update.run();
    }

    static void dye(BoryaEntity.Click click, int color) {
        click.coat(color);
        if (!click.creative()) click.spendDye();
        click.dyed();
    }
}
