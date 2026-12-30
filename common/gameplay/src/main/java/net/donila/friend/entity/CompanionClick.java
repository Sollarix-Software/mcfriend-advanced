package net.donila.friend.entity;

/** One dispatch order for dyes, recovery, returning gifts, home work and scarves. */
final class CompanionClick {
    enum Result { PASS, CONSUME, SUCCESS }

    static Result apply(BoryaEntity who, BoryaEntity.Click click) {
        boolean server = !who.clientWorld();
        boolean active = click.player.isAlive() && !click.player.isSpectator();
        boolean manager = !server || SharedAccess.manager(who, CompanionWorld.id(click.player));
        if (who.perished()) {
            if (!click.main || click.immediate && !click.held.isEmpty()) return Result.PASS;
            if (server && !click.recover()) return Result.PASS;
            return Result.SUCCESS;
        }
        int dye = active ? click.dye() : -1;
        if (dye >= 0) {
            if (!manager || dye == who.coat()) return Result.PASS;
            if (who.inServerLevel()) click.color(dye);
            return Result.SUCCESS;
        }
        if (!click.main || !click.held.isEmpty()) return Result.PASS;
        if (server && click.gift()) return Result.CONSUME;
        if (!manager) return Result.PASS;
        if (server && (who.homeRepair().interact(who, click.player)
                || who.homeBuilding.interact(who, click.player))) return Result.CONSUME;
        if (!active || !click.sneaking()) return Result.PASS;
        if (server) click.scarf(nextScarf(click.scarf()));
        return Result.SUCCESS;
    }

    static int nextScarf(int current) {
        return current + 1 < BoryaEntity.SCARVES.length ? current + 1 : -1;
    }
}
