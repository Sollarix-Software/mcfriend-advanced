package net.donila.friend.skills;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/** Отдельные очки и прокачка веток «Садовничество» и «Животноводство». */
public final class BranchPoints {
    public static final int МАКС_ОЧКОВ = 5;
    static final long КУЛДАУН_ТИКОВ = 1200L;

    private BranchPoints() {
    }

    public static boolean своя(String ветка) {
        return OpenSkills.САД.equals(ветка) || OpenSkills.СТАДО.equals(ветка);
    }

    public static boolean открытаВетка(String ветка) {
        return switch (ветка) {
            case OpenSkills.САД -> OpenSkills.садовничество();
            case OpenSkills.СТАДО -> OpenSkills.животноводство();
            default -> false;
        };
    }

    public static int заработано(String ветка) {
        WorldSkills п = WorldSkills.get();
        int n = switch (ветка) {
            case OpenSkills.САД -> п.заработаноСада;
            case OpenSkills.СТАДО -> п.заработаноСтада;
            default -> 0;
        };
        return Math.max(0, Math.min(МАКС_ОЧКОВ, n));
    }

    public static int очки(String ветка) {
        if (!своя(ветка)) {
            return 0;
        }
        return Math.max(0, заработано(ветка) - OpenSkills.открытыхВВетке(ветка));
    }

    public static boolean естьЧтоВзять(String ветка) {
        List<String> узлы = BranchPerks.порядок(ветка);
        for (int i = 0; i < узлы.size(); i++) {
            String пред = i == 0 ? null : узлы.get(i - 1);
            if (доступен(ветка, узлы.get(i), пред)) {
                return true;
            }
        }
        return false;
    }

    public static boolean естьНаЧтоПотратить(String ветка) {
        return открытаВетка(ветка) && очки(ветка) > 0 && естьЧтоВзять(ветка);
    }

    public static boolean доступен(String ветка, String id, String пред) {
        if (!своя(ветка) || OpenSkills.открыт(ветка, id)) {
            return false;
        }
        return пред == null || пред.isEmpty() || OpenSkills.открыт(ветка, пред);
    }

    public static synchronized boolean взять(String ветка, String id, String пред) {
        if (!своя(ветка) || очки(ветка) <= 0 || !доступен(ветка, id, пред)) {
            return false;
        }
        OpenSkills.открыть(ветка, id);
        return true;
    }

    public static synchronized boolean заработать(BoryaEntity who, String ветка, int сколько) {
        if (who == null || !(who.level() instanceof ServerLevel мир) || !своя(ветка) || сколько <= 0) {
            return false;
        }
        if (!открытаВетка(ветка)) {
            return false;
        }

        WorldSkills п = WorldSkills.get();
        int было = заработано(ветка);
        if (было >= МАКС_ОЧКОВ) {
            return false;
        }

        long сейчас = мир.getGameTime();
        long после = OpenSkills.САД.equals(ветка) ? п.очкоСадаПосле : п.очкоСтадаПосле;
        if (сейчас < после) {
            return false;
        }

        int стало = Math.min(МАКС_ОЧКОВ, было + сколько);
        if (OpenSkills.САД.equals(ветка)) {
            п.заработаноСада = стало;
            п.очкоСадаПосле = сейчас + КУЛДАУН_ТИКОВ;
        } else {
            п.заработаноСтада = стало;
            п.очкоСтадаПосле = сейчас + КУЛДАУН_ТИКОВ;
        }
        п.изменено();

        McFriend.LOGGER.info("Боря: новое очко ветки {}, заработано {}, свободно {}", ветка, стало, очки(ветка));
        мир.sendParticles(ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY() + 1.0, who.getZ(), 40, 0.5, 0.9, 0.5, 0.05);
        who.показалУровень();

        String ключ = OpenSkills.САД.equals(ветка) ? "mcfriend.garden.point" : "mcfriend.herd.point";
        String ключЧат = ключ + "_chat";
        for (Player игрок : мир.players()) {
            if (игрок.distanceTo(who) <= 32.0) {
                игрок.displayClientMessage(Component.translatable(ключ), true);
                игрок.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
                игрок.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8F, 1.0F);
                игрок.displayClientMessage(
                    Component.translatable(ключЧат, Component.keybind("key.mcfriend.skills")).withStyle(ChatFormatting.GREEN),
                    false
                );
            }
        }
        return true;
    }

    public static synchronized void плюсОчко(String ветка, int сколько) {
        if (!своя(ветка) || сколько <= 0) {
            return;
        }
        WorldSkills п = WorldSkills.get();
        int стало = Math.min(МАКС_ОЧКОВ, заработано(ветка) + сколько);
        if (OpenSkills.САД.equals(ветка)) {
            п.заработаноСада = стало;
        } else {
            п.заработаноСтада = стало;
        }
        п.изменено();
    }

    public static synchronized void поставитьСтупень(String ветка, int ступень) {
        if (!своя(ветка)) {
            return;
        }
        int цель = Math.max(0, Math.min(МАКС_ОЧКОВ, ступень));
        OpenSkills.закрытьВетку(ветка);
        List<String> узлы = BranchPerks.порядок(ветка);
        for (int i = 0; i < Math.min(цель, узлы.size()); i++) {
            OpenSkills.открыть(ветка, узлы.get(i));
        }
        WorldSkills п = WorldSkills.get();
        int нужноЗаработано = Math.max(заработано(ветка), цель);
        int пок = Math.max(1, цель);
        if (OpenSkills.САД.equals(ветка)) {
            п.заработаноСада = нужноЗаработано;
            п.ступеньСадаПоказана = пок;
        } else {
            п.заработаноСтада = нужноЗаработано;
            п.ступеньСтадаПоказана = пок;
        }
        п.изменено();
    }

    /** Реакции Бори при открытии веток и покупке новых перков садовничества/животноводства. */
    public static void тикРеакции(BoryaEntity who) {
        if (who == null || !(who.level() instanceof ServerLevel мир) || !who.isAlive() || who.isSleeping() || who.вОбмороке()) {
            return;
        }
        WorldSkills п = WorldSkills.get();
        if (OpenSkills.садовничество() && !п.реакцияСадаОткрыт) {
            п.реакцияСадаОткрыт = true;
            п.изменено();
            праздник(who, мир, Lines.САД_ОТКРЫТ);
            return;
        }
        if (OpenSkills.животноводство() && !п.реакцияСтадаОткрыт) {
            п.реакцияСтадаОткрыт = true;
            п.изменено();
            праздник(who, мир, Lines.СТАДО_ОТКРЫТ);
            return;
        }
        int сад = OpenSkills.открытыхВВетке(OpenSkills.САД);
        if (сад > п.реакцияСадаСтупень) {
            п.реакцияСадаСтупень = сад;
            п.изменено();
            праздник(who, мир, Lines.САД_СТУПЕНЬ);
            return;
        }
        int стадо = OpenSkills.открытыхВВетке(OpenSkills.СТАДО);
        if (стадо > п.реакцияСтадаСтупень) {
            п.реакцияСтадаСтупень = стадо;
            п.изменено();
            праздник(who, мир, Lines.СТАДО_СТУПЕНЬ);
        }
    }

    private static void праздник(BoryaEntity who, ServerLevel мир, ResourceLocation реплика) {
        мир.sendParticles(ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY() + 1.0, who.getZ(), 24, 0.45, 0.8, 0.45, 0.04);
        who.показалУровень();
        Remark.сказать(who, реплика, null);
    }

    public static synchronized void сброс(String ветка) {
        if (!своя(ветка)) {
            return;
        }
        OpenSkills.закрытьВетку(ветка);
        WorldSkills п = WorldSkills.get();
        if (OpenSkills.САД.equals(ветка)) {
            п.заработаноСада = 0;
            п.ступеньСадаПоказана = null;
            п.очкоСадаПосле = 0L;
            п.реакцияСадаСтупень = 0;
        } else {
            п.заработаноСтада = 0;
            п.ступеньСтадаПоказана = null;
            п.очкоСтадаПосле = 0L;
            п.реакцияСтадаСтупень = 0;
        }
        п.изменено();
    }
}
