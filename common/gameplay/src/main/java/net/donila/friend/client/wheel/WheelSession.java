package net.donila.friend.client.wheel;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import net.donila.friend.client.wheel.WheelLayout.Body;
import net.donila.friend.client.wheel.WheelLayout.Button;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.talk.Language;
import net.donila.friend.wheel.WheelShow;

/** One menu lifecycle. Native screens provide text measurements, input and rendering. */
@ClientOnly
final class WheelSession {
    static final String BACK_TEXT = "‹ назад";

    interface Controls {
        void playClick();
        void openSkills();
        void openOrder();
        void openPortrait();
        void pick(WheelShow.Answer answer);
    }

    private final boolean portrait;
    final Integer visitorTarget;
    private ToIntFunction<String> measure;
    private int width;
    private int height;
    private final WheelShow wheel;
    final List<Button> button = new ArrayList<>();
    String folder = "";
    final List<Button> outgoing = new ArrayList<>();
    private long folderReadyAt = -1L;
    boolean showBack;
    private boolean began;
    final Body question = new Body();
    List<String> questionLines = List.of();
    float centerW;
    float centerH;
    float radius;
    float scale = 1.0F;
    float cx;
    float cy;
    private boolean closing;
    private long chosenAt = -1L;

    private static boolean waitingForRelease;
    private boolean released;

    WheelSession(WheelShow wheel, boolean portrait, boolean keyDown) {
        this.released = !keyDown;
        this.wheel = wheel;
        this.portrait = portrait;
        this.visitorTarget = wheel == null ? null : visitorTarget(wheel);
    }

    private static Integer visitorTarget(WheelShow wheel) {
        for (WheelShow.Answer option : wheel.answer()) {
            if (!"visitor_menu".equals(option.id())) continue;
            try {
                return Integer.valueOf(option.text());
            } catch (NumberFormatException missing) {
                return -1;
            }
        }
        return null;
    }

    interface Caption {
        void draw(float x, float y, float scale, String text, int offset, int color);
    }

    interface Portrait {
        boolean draw(int scale);
    }

    void drawCenter(Portrait preview, Caption caption) {
        float opacity = Math.max(0.0F, Math.min(1.0F, question.o));
        if (opacity < 0.1F) return;
        float zoom = question.m * scale;
        if (portrait && folder.isEmpty() && preview.draw(Math.max(12, Math.round(25.0F * zoom)))) return;
        float top = cy - (showBack ? 5.0F * zoom : 0.0F);
        float spacing = 15.0F / 1.3333334F;
        for (int i = 0; i < questionLines.size(); i++) {
            int offset = Math.round((i - questionLines.size() / 2.0F) * spacing + 1.625F);
            caption.draw(cx, top, 1.3333334F * zoom, questionLines.get(i), offset, WheelLines.argbColor(opacity, 0xFFFFFF));
        }
        if (showBack) {
            caption.draw(cx, cy + questionLines.size() * 7.5F * zoom, 0.8888889F * zoom,
                Language.tr(BACK_TEXT), -4, WheelLines.argbColor(opacity, 0xA0A0A0));
        }
    }

    static boolean mayOpen(java.util.function.BooleanSupplier keyDown) {
        if (waitingForRelease && !keyDown.getAsBoolean()) waitingForRelease = false;
        return !waitingForRelease;
    }

    void pressKey(long now) {
        if (released) {
            waitingForRelease = true;
            leave(now);
        }
    }

    void releaseKey() {
        released = true;
    }

    void init(int width, int height, ToIntFunction<String> measure, long now) {
        this.width = width;
        this.height = height;
        this.measure = measure;
        this.cx = width / 2.0F;
        this.cy = height / 2.0F;
        if (!began) {
            began = true;
            if (!wheel.answer().removeIf(a -> "visitor_menu".equals(a.id()))) TrackingWheel.add(wheel.answer());
            for (WheelShow.Answer answer : WheelShow.inFolder(wheel.answer(), folder)) {
                button.add(new Button(answer));
            }
            arrangeFolder(now);
        } else if (folderReadyAt >= 0L) {
            arrangeFolder(now);
        } else {
            layOut();
            question.x = cx;
            question.y = cy;
            for (Button entry : button) {
                entry.body.x = entry.placeX;
                entry.body.y = entry.placeY;
            }
        }
    }

    private void layOut() {
        this.showBack = !this.folder.isEmpty();
        this.questionLines = WheelLayout.wrap(this.showBack ? Language.tr(WheelShow.nameFolder(this.folder)) : Language.tr(this.wheel.question()), measure);
        this.centerW = this.showBack ? measure.applyAsInt(Language.tr(BACK_TEXT)) * 0.8888889F : 0.0F;

        for (String with : this.questionLines) {
            this.centerW = Math.max(this.centerW, measure.applyAsInt(with) * 1.3333334F);
        }

        this.centerH = this.questionLines.size() * 15 + (this.showBack ? 10 : 0);
        if (portrait && this.folder.isEmpty()) {
            this.centerW = Math.max(this.centerW, 56.0F);
            this.centerH = Math.max(this.centerH, 68.0F);
        }
        this.radius = Math.max(this.centerW, this.centerH) / 2.0F + 6.0F;
        this.scale = WheelLayout.arrange(button, cx, cy, radius, width, height,
            this::labelWidth);
    }

    // Подпись переключателя отслеживания. Колесо после выбора ещё около 0.3 с остаётся на экране и гаснет, а сервер
    // за это время уже ответил: подпись берётся из текущего состояния, а не из того, что было при открытии колеса.
    private int labelWidth(WheelShow.Answer answer) {
        return measure.applyAsInt(Language.tr(TrackingWheel.widest(answer)));
    }

    void frame(long now2, int mouseX, int mouseY) {
        if (this.folderReadyAt >= 0L && now2 >= this.folderReadyAt) {
            this.arrangeFolder(now2);
        }

        this.question.step2(now2);

        for (Button toward : this.outgoing) {
            toward.body.step2(now2);
            WheelLayout.pointAt(toward, false, now2);
            WheelLayout.stepAim(toward, now2);
        }

        this.outgoing.removeIf(kx -> kx.body.bendPath < 0 && kx.body.o <= 0.01F);

        for (Button toward : this.button) {
            toward.body.step2(now2);
            boolean above = !this.closing && this.folderReadyAt < 0L && WheelLayout.under(scale, toward, mouseX, mouseY);
            WheelLayout.pointAt(toward, above || toward.pressed, now2);
            WheelLayout.stepAim(toward, now2);
        }
    }

    String tooltip(double mouseX, double mouseY) {
        if (!closing) {
            for (Button target : button) {
                if (!target.answer.may() && !target.answer.whySo().isEmpty()
                    && WheelLayout.under(scale, target, mouseX, mouseY)) {
                    return Language.tr(target.answer.whySo());
                }
            }
        }
        return null;
    }

    void click(double mouseX, double mouseY, boolean left, boolean right, long now, Controls controls) {
        if (closing || chosenAt >= 0L || folderReadyAt >= 0L) return;
        if (right) {
            if (!folder.isEmpty()) openFolder(WheelShow.higher(folder), now, controls);
            return;
        }
        if (!left) return;
        for (Button target : button) {
            if (!WheelLayout.under(scale, target, mouseX, mouseY) || !target.answer.may()) continue;
            if (target.answer.folderWhether()) {
                openFolder(target.answer.opens(), now, controls);
            } else {
                controls.playClick();
                String id = target.answer.id();
                if ("навыки".equals(id)) {
                    controls.openSkills();
                } else if ("crafting_order".equals(id)) {
                    controls.openOrder();
                } else {
                    target.pressed = true;
                    chosenAt = now;
                    controls.pick(target.answer);
                }
            }
            return;
        }
        if (Math.hypot(mouseX - cx, mouseY - cy) <= radius * scale) {
            if (!folder.isEmpty()) {
                openFolder(WheelShow.higher(folder), now, controls);
            } else if (portrait) {
                controls.playClick();
                controls.openPortrait();
            }
        }
    }

    private void openFolder(String path, long now2, Controls controls) {
        controls.playClick();

        for (Button toward : this.button) {
            toward.body.alongLead(this.cx, this.cy, 0.0F, 0.55F, 140, 0, 1, now2);
            this.outgoing.add(toward);
        }

        this.button.clear();
        this.question.alongLead(this.cx, this.cy, 0.0F, 0.85F, 120, 0, 1, now2);
        this.folder = path;

        for (WheelShow.Answer o : WheelShow.inFolder(this.wheel.answer(), path)) {
            Button toward = new Button(o);
            toward.body.x = this.cx;
            toward.body.y = this.cy;
            toward.body.o = 0.0F;
            toward.body.m = 0.55F;
            this.button.add(toward);
        }

        this.folderReadyAt = now2 + 120L;
    }

    private void arrangeFolder(long now2) {
        this.folderReadyAt = -1L;
        this.layOut();
        this.question.x = this.cx;
        this.question.y = this.cy;
        this.question.o = 0.0F;
        this.question.m = 0.85F;
        this.question.alongLead(this.cx, this.cy, 1.0F, 1.0F, 180, 0, 0, now2);

        for (int i = 0; i < this.button.size(); i++) {
            Button toward = this.button.get(i);
            toward.body.x = this.cx;
            toward.body.y = this.cy;
            toward.body.o = 0.0F;
            toward.body.m = 0.55F;
            toward.body.alongLead(toward.placeX, toward.placeY, 1.0F, 1.0F, 260, i * 32, 0, now2);
        }
    }

    boolean tick(long now2) {
        if (chosenAt >= 0L && !closing && now2 - chosenAt >= 140L) leave(now2);
        return closing && question.bendPath < 0
            && button.stream().allMatch(target -> target.body.bendPath < 0)
            && outgoing.stream().allMatch(target -> target.body.bendPath < 0);
    }

    void leave(long now2) {
        if (!this.closing) {
            this.closing = true;
            this.folderReadyAt = -1L;
            this.question.alongLead(this.cx, this.cy, 0.0F, 0.85F, 150, 0, 1, now2);

            for (Button toward : this.button) {
                toward.body.alongLead(this.cx, this.cy, 0.0F, 0.55F, 150, 0, 1, now2);
            }
        }
    }
}
