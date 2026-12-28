package net.donila.friend.client;

import net.donila.friend.McFriend;
import net.donila.friend.debug.DepartureWorld;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;

import java.io.IOException;
import java.nio.file.Path;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

@ClientOnly
final class ClientScenario {
    static final String WORLD = "Проверка";
    static final String DEPARTURE = "Боря: проверка ухода";
    static final long SEED = 20261031L;

    private int enteredTick = -1;
    private boolean deleteDeparture;
    private int deleteAcrossPrep;

    void open(boolean departure, Path saves, Consumer<String> create, BooleanSupplier exists,
              Runnable resume, Runnable fresh) {
        if (departure) {
            try {
                String name = DepartureWorld.create(saves).getFileName().toString();
                enteredTick = 0;
                create.accept(name);
            } catch (IOException e) {
                McFriend.LOGGER.warn("Не удалось создать временный мир", e);
            }
        } else {
            enteredTick = 0;
            if (exists.getAsBoolean()) resume.run();
            else fresh.run();
        }
    }

    void tick(boolean trash, boolean atTitle, BooleanSupplier delete, BooleanSupplier pressed,
              boolean playing, boolean shift, Consumer<Boolean> activate) {
        if (trash) deleteDeparture = true;
        if (deleteDeparture && atTitle && --deleteAcrossPrep <= 0) {
            deleteAcrossPrep = 20;
            deleteDeparture = !delete.getAsBoolean();
        }
        while (pressed.getAsBoolean()) {
            if (playing) activate.accept(shift);
        }
        if (enteredTick >= 0 && playing && ++enteredTick >= 40) {
            enteredTick = -1;
            activate.accept(false);
        }
    }

    interface WorldAccess {
        boolean remove(String name, Path target) throws IOException;
    }

    boolean delete(Path saves, WorldAccess access) {
        Path folder = DepartureWorld.current();
        if (folder == null) return true;
        String name = folder.getFileName().toString();
        Path target = saves.resolve(name);
        if (!Platform.get().isDevelopment() || !DepartureWorld.owns(target)) {
            DepartureWorld.forget();
            return true;
        }
        try {
            if (!access.remove(name, target)) DepartureWorld.forget();
            return true;
        } catch (IOException | RuntimeException trouble) {
            McFriend.LOGGER.warn("Не удалось удалить временный мир {}", name, trouble);
            return false;
        }
    }
}
