package net.donila.friend.client;

import java.util.function.IntConsumer;
import net.donila.friend.module.impostor.ImpostorModule;
import net.donila.friend.module.impostor.ImpostorStory.*;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.settings.SettingsFile;

/** Page actions and confirmation live here. The native screens only draw translated text/widgets. */
@ClientOnly
final class StoryMenu {
    private static final String FLAG = "impostor.enabled";
    final ImpostorScreen screen;
    final IntConsumer create;
    final ImpostorModule.View story;
    String page;
    int difficulty = 2;

    StoryMenu(ImpostorScreen screen, IntConsumer create, String page) {
        this.screen = screen;
        this.create = create;
        this.page = page;
        story = ImpostorModule.view();
    }

    static boolean offer() { return Boolean.parseBoolean(SettingsFile.client().get(FLAG, "false")); }

    private void go(String next) { page = next; screen.refresh(); }
    private void link(String key) { screen.button(key, () -> go(key)); }
    private void action(String key, String id, Object... args) {
        screen.button(key, () -> {
            ImpostorModule.submit(story, id);
            screen.onClose();
        }, args);
    }
    private void ending(String suffix, Object... args) {
        screen.button("final." + suffix, () -> go("final." + suffix), args);
    }
    private void back() { screen.button("back", () -> go("journal")); }

    void init() {
        if (page.equals("settings")) {
            if (screen.inWorld()) {
                screen.text(screen.locked() ? "locked" : "ordinary");
                screen.disabled(screen.locked() ? "permanent" : "off");
            } else {
                screen.text("offer");
                screen.button(offer() ? "on" : "off", () -> {
                    SettingsFile.client().set(FLAG, Boolean.toString(!offer()));
                    screen.refresh();
                });
            }
        } else if (page.equals("confirmation")) {
            screen.text("warning");
            screen.button("difficulty." + difficulty, () -> {
                difficulty = difficulty % 4 + 1;
                screen.refresh();
            });
            screen.button("yes", () -> create.accept(difficulty));
            screen.button("no", () -> create.accept(0));
        } else if (story != null) {
            journal();
        }
        screen.button(page.equals("confirmation") ? "back" : "close", screen::onClose);
    }

    private void journal() {
        if (page.startsWith("final.")) {
            screen.text("confirm", screen.tr(page, page.equals("final.0") ? story.left : story.right));
            action("commit", page);
            link("choose");
        } else if (page.equals("choose")) {
            screen.text("choice");
            ending("0", story.left);
            ending("1", story.right);
            ending("both");
            if (story.attacks == 3) ending("alone");
            if (story.merge) ending("merge");
            back();
        } else if (page.equals("words")) {
            screen.text("secret");
            for (int i = 1; i <= 3; i++) action("word." + i, "word." + i);
            back();
        } else if (page.equals("questions")) {
            screen.text("memory", story.memory);
            action("remember", "remember");
            action("ask", "ask.0", 1, story.left);
            action("ask", "ask.1", 2, story.right);
            if (story.word > 0) {
                action("test", "test.0", 1);
                action("test", "test.1", 2);
            }
            back();
        } else if (page.equals("partner")) {
            screen.text("status", screen.tr("name." + story.name), screen.tr("trait." + story.nature),
                    story.hp, story.bond, screen.tr("order." + story.order));
            for (Order order : Order.values()) action("order." + order, order.name());
            action("name", "name");
            back();
        } else if (page.startsWith("read.")) {
            int number = Integer.parseInt(page.substring(5));
            screen.text("page." + number);
            screen.button("back", () -> go("pages"));
        } else if (page.equals("pages")) {
            screen.text(story.found ? "found" : story.first.isEmpty() ? "unknown" : "site", story.first);
            for (int i = 0; i < 6; i++) {
                final int number = i;
                if ((story.clues & (1 << i)) != 0) screen.button("page", () -> go("read." + number), i + 1);
                else screen.disabled("hint." + i);
            }
        } else {
            if (story.epilogue) screen.text("late");
            else if (story.phase == Phase.END && (story.ending == Ending.ALONE || story.ending == Ending.WRONG)) screen.text("together");
            else if (story.ending != Ending.NONE) screen.text("end." + story.ending.ordinal());
            else screen.text("investigate", Integer.bitCount(story.clues));
            link("pages");
            if (story.ending == Ending.NONE) {
                link("questions");
                link("words");
                if (story.phase == Phase.CHOOSE) link("choose");
            }
            if (story.phase == Phase.AFTER) action("meet", "meet");
            if (story.companion) link("partner");
            if (story.phase == Phase.REPLACE || (story.phase == Phase.AFTER && story.ending == Ending.WRONG)) {
                action(story.tracking ? "unstable" : "track", "track");
            }
        }
    }
}
