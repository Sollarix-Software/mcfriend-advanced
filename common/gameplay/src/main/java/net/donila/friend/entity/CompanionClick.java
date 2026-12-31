package net.donila.friend.entity;

/** One dispatch order for recovery, returning gifts and home work. */
final class CompanionClick {
    enum Result { PASS, CONSUME, SUCCESS }

    static Result apply(BoryaEntity who, BoryaEntity.Click click) {
        boolean server = !who.clientWorld();
        boolean active = click.player.isAlive() && !click.player.isSpectator();
        if (!active) return Result.PASS;
        boolean manager = !server || SharedAccess.manager(who, CompanionWorld.id(click.player));
        if (who.perished()) {
            if (!click.main || click.immediate && !click.held.isEmpty()) return Result.PASS;
            if (server && !click.recover()) return Result.PASS;
            return Result.SUCCESS;
        }
        if (!click.main || !click.held.isEmpty()) return Result.PASS;
        if (server && click.gift()) return Result.CONSUME;
        if (!manager) return Result.PASS;
        if (server && (who.homeRepair().interact(who, click.player)
                || who.homeBuilding.interact(who, click.player))) return Result.CONSUME;
        return Result.PASS;
    }
}
