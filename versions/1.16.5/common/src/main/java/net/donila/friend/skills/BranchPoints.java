package net.donila.friend.skills;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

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
        if (OpenSkills.САД.equals(ветка)) {
            return OpenSkills.садовничество();
        }
        if (OpenSkills.СТАДО.equals(ветка)) {
            return OpenSkills.животноводство();
        }
        return false;
    }

    public static int заработано(String ветка) {
        WorldSkills п = WorldSkills.get();
        int n = OpenSkills.САД.equals(ветка)
            ? п.заработаноСада
            : (OpenSkills.СТАДО.equals(ветка) ? п.заработаноСтада : 0);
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
        if (who == null || !(who.getEntityWorld() instanceof ServerWorld) || !своя(ветка) || сколько <= 0) {
            return false;
        }
        if (!открытаВетка(ветка)) {
            return false;
        }

        ServerWorld мир = (ServerWorld)who.getEntityWorld();
        WorldSkills п = WorldSkills.get();
        int было = заработано(ветка);
        if (было >= МАКС_ОЧКОВ) {
            return false;
        }

        long сейчас = мир.getTime();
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
        мир.spawnParticles((ParticleEffect)ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY() + 1.0, who.getZ(), 40, 0.5, 0.9, 0.5, 0.05);
        who.показалУровень();

        String ключ = OpenSkills.САД.equals(ветка) ? "mcfriend.garden.point" : "mcfriend.herd.point";
        String ключЧат = ключ + "_chat";
        for (PlayerEntity игрок : мир.getPlayers()) {
            if ((double)игрок.distanceTo((Entity)who) <= 32.0) {
                игрок.sendMessage((Text)new TranslatableText(ключ), true);
                игрок.playSound(SoundEvents.BLOCK_GLASS_STEP, SoundCategory.PLAYERS, 1.0f, 1.0f);
                игрок.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL, SoundCategory.PLAYERS, 0.8f, 1.0f);
                игрок.sendMessage(
                    (Text)new TranslatableText(ключЧат, new Object[]{new TranslatableText("key.mcfriend.skills")}).formatted(Formatting.GREEN),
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
        Integer пок = Integer.valueOf(Math.max(1, цель));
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
        if (who == null || !(who.getEntityWorld() instanceof ServerWorld) || !who.isAlive() || who.isSleeping() || who.вОбмороке()) {
            return;
        }
        ServerWorld мир = (ServerWorld)who.getEntityWorld();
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

    private static void праздник(BoryaEntity who, ServerWorld мир, Identifier реплика) {
        мир.spawnParticles((ParticleEffect)ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY() + 1.0, who.getZ(), 24, 0.45, 0.8, 0.45, 0.04);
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
