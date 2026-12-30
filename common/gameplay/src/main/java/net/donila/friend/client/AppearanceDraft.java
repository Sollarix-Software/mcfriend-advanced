package net.donila.friend.client;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.EarStyle;
import net.donila.friend.platform.ClientOnly;

/** Edits stay on the detached preview until the user confirms the complete profile. */
@ClientOnly
final class AppearanceDraft {
    private static final String[] SCARVES = {
        "red", "orange", "yellow", "lime", "cyan", "blue", "purple", "pink", "white", "black"
    };
    String name = CompanionProfile.name();
    int shape = EarStyle.shape(CompanionProfile.ears());
    int scarf = CompanionProfile.scarf();
    boolean motion = EarStyle.moving(CompanionProfile.ears());
    boolean closeUp;
    int expression;

    enum Control { EARS, SCARF, ANIMATION, EXPRESSION, ZOOM }

    void change(Control control) {
        switch (control) {
            case EARS: shape = (shape + 1) % EarStyle.COUNT; break;
            case SCARF: scarf = (scarf + 2) % (SCARVES.length + 1) - 1; break;
            case ANIMATION: motion = !motion; break;
            case EXPRESSION: expression = (expression + 1) % (EarStyle.SLEEP + 1); break;
            case ZOOM: closeUp = !closeUp; break;
        }
    }

    String key(Control control) {
        switch (control) {
            case EARS: return "mcfriend.ears." + shape;
            case SCARF: return scarf < 0 ? "mcfriend.ears.no_scarf" : "color.minecraft." + SCARVES[scarf];
            case ANIMATION: return motion ? "mcfriend.ears.moving" : "mcfriend.ears.still";
            case EXPRESSION: return "mcfriend.ears.mood." + expression;
            case ZOOM: return closeUp ? "mcfriend.ears.full" : "mcfriend.ears.zoom";
            default: throw new AssertionError(control);
        }
    }

    String format(Control control) {
        if (control == Control.EARS) return "mcfriend.ears.shape";
        if (control == Control.SCARF) return "mcfriend.ears.scarf";
        return null;
    }

    void reset() {
        name = "";
        shape = EarStyle.AUTO;
        scarf = -1;
        motion = true;
        closeUp = false;
        expression = EarStyle.IDLE;
    }

    void show(BoryaEntity doll, int skin) {
        doll.previewCoat(CompanionProfile.coat(), skin);
        doll.previewStyle(EarStyle.encode(shape, motion), scarf, expression);
    }

    void save(int skin) {
        CompanionProfile.update(name, skin, EarStyle.options(EarStyle.encode(shape, motion), scarf));
    }
}
