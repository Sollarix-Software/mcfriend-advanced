package net.donila.friend.skills;

import net.donila.friend.platform.Platform;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class СинхронНавыков {
    private static int тиков;
    private static CompoundTag послано;
    private static volatile boolean грязноКлиент;
    private static int клиентТиков;
    private static CompoundTag последнийСнимок;

    private СинхронНавыков() {}

    public static void register() {
        Platform.get().network().s2c(СнимокНавыков.TYPE, СнимокНавыков.CODEC);
        Platform.get().network().c2s(ПравкаНавыков.TYPE, ПравкаНавыков.CODEC);

        Platform.get().network().onServer(ПравкаНавыков.TYPE, (п, context) ->
                context.server().execute(() -> {
                    слить(п.данные(), context.server().registryAccess());
                    разослать(context.server(), true);
                }));

        Platform.get().events().playerJoin((игрок, сервер) -> отправить(игрок, сервер));
        Platform.get().events().serverTickEnd(сервер -> {
            if (++тиков % 20 == 0) разослать(сервер, false);
        });
        Platform.get().events().serverStopped(сервер -> послано = null);
    }

    private static CompoundTag снимок(MinecraftServer с) {
        return WorldSkills.get().save(new CompoundTag(), с.registryAccess());
    }

    private static void отправить(ServerPlayer игрок, MinecraftServer с) {
        if (Platform.get().canSend(игрок, СнимокНавыков.TYPE)) {
            Platform.get().sendToPlayer(игрок, new СнимокНавыков(снимок(с)));
        }
    }

    static void разослать(MinecraftServer с, boolean форс) {
        CompoundTag т = снимок(с);
        if (!форс && т.equals(послано)) return;
        послано = т;
        for (ServerPlayer игрок : с.getPlayerList().getPlayers()) {
            if (Platform.get().canSend(игрок, СнимокНавыков.TYPE)) {
                Platform.get().sendToPlayer(игрок, new СнимокНавыков(т));
            }
        }
    }

    static void слить(CompoundTag данные, HolderLookup.Provider р) {
        WorldSkills к = WorldSkills.load(данные, р);
        WorldSkills с = WorldSkills.get();
        с.открытые = к.открытые;
        с.очкиБоя = Math.min(с.очкиБоя, к.очкиБоя);
        с.очкиШахты = Math.min(с.очкиШахты, к.очкиШахты);
        с.очкиБориВзято = Math.max(с.очкиБориВзято, к.очкиБориВзято);
        с.очкиБориПоказано = Math.max(с.очкиБориПоказано, к.очкиБориПоказано);
        с.стенкиПоказаны = к.стенкиПоказаны;
        с.узлыПоказаны = к.узлыПоказаны;
        с.ступеньБояПоказана = к.ступеньБояПоказана;
        с.ступеньБориПоказана = к.ступеньБориПоказана;
        с.стенкиШахтыПоказаны = к.стенкиШахтыПоказаны;
        с.узлыШахтыПоказаны = к.узлыШахтыПоказаны;
        с.ступеньШахтыПоказана = к.ступеньШахтыПоказана;
        с.замокБояСломан |= к.замокБояСломан;
        с.киркаШахтыПоказана |= к.киркаШахтыПоказана;
        с.вместеВШахте = Math.max(с.вместеВШахте, к.вместеВШахте);
        с.рудыУчёбы = к.рудыУчёбы;
        с.первыйУголь |= к.первыйУголь;
        с.первоеЖелезо |= к.первоеЖелезо;
        с.первыйЛазурит |= к.первыйЛазурит;
        с.первыеРуды = к.первыеРуды;
        с.первоеКопаниеЖдёт = к.первоеКопаниеЖдёт;
        if (к.ступеньСадаПоказана != null) {
            с.ступеньСадаПоказана = к.ступеньСадаПоказана;
        }
        if (к.ступеньСтадаПоказана != null) {
            с.ступеньСтадаПоказана = к.ступеньСтадаПоказана;
        }
        с.изменено();
    }

    public static void принять(CompoundTag данные, HolderLookup.Provider р) {
        // В одиночной игре клиент и сервер делят одну JVM и один WorldSkills: подменять нечего.
        if (!WorldSkills.клиентУдалённого()) return;
        WorldSkills старый = WorldSkills.get();
        WorldSkills н = WorldSkills.load(данные, р);
        н.окноШахтыОткрылосьМс = старый.окноШахтыОткрылосьМс;
        н.вернулсяВИгру = старый.вернулсяВИгру;
        н.первоеКопаниеЖдётСМс = старый.первоеКопаниеЖдётСМс;
        WorldSkills.подменить(н);
        последнийСнимок = данные;
        грязноКлиент = false;
    }

    public static void забыть() {
        if (WorldSkills.клиентУдалённого()) WorldSkills.сбросКлиента();
        последнийСнимок = null;
        грязноКлиент = false;
    }

    static void клиентИзменил() {
        грязноКлиент = true;
    }

    public static boolean пораСлать() {
        if (!грязноКлиент) return false;
        if (++клиентТиков < 5) return false;
        клиентТиков = 0;
        return Platform.get().canSendToServer(ПравкаНавыков.TYPE);
    }

    public static void слатьСнимок(HolderLookup.Provider р) {
        грязноКлиент = false;
        CompoundTag т = WorldSkills.get().save(new CompoundTag(), р);
        if (т.equals(последнийСнимок)) return;
        последнийСнимок = т;
        Platform.get().sendToServer(new ПравкаНавыков(т));
    }
}
