package net.donila.friend.move;

/** Copy a movement profile while changing one ability. */
public interface MovementProfile {
    double walkCost();
    double stepHeight();
    double height();
    boolean canJump();
    double width();
    boolean honest();
    double airKeep();
    Moves.Digging digging();
    Moves.Laying laying();
    boolean fearsWater();
    boolean hops();
    Danger danger();

    default Moves.Body danger(Danger with) {
        return new Moves.Body(
            walkCost(),
            stepHeight(),
            height(),
            canJump(),
            width(),
            honest(),
            airKeep(),
            digging(),
            laying(),
            fearsWater(),
            hops(),
            with
        );
    }

    default Moves.Body digging(Moves.Digging with) {
        return new Moves.Body(
            walkCost(),
            stepHeight(),
            height(),
            canJump(),
            width(),
            honest(),
            airKeep(),
            with,
            laying(),
            fearsWater(),
            hops(),
            danger()
        );
    }

    default Moves.Body laying(Moves.Laying with) {
        return new Moves.Body(
            walkCost(),
            stepHeight(),
            height(),
            canJump(),
            width(),
            honest(),
            airKeep(),
            digging(),
            with,
            fearsWater(),
            hops(),
            danger()
        );
    }

    default Moves.Body jumping() {
        return new Moves.Body(
            walkCost(),
            stepHeight(),
            height(),
            true,
            width(),
            honest(),
            airKeep(),
            digging(),
            laying(),
            fearsWater(),
            hops(),
            danger()
        );
    }

    default Moves.Body afraidOfWater() {
        return new Moves.Body(
            walkCost(),
            stepHeight(),
            height(),
            canJump(),
            width(),
            honest(),
            airKeep(),
            digging(),
            laying(),
            true,
            hops(),
            danger()
        );
    }

    default Moves.Body hopping() {
        return new Moves.Body(
            walkCost(),
            stepHeight(),
            height(),
            canJump(),
            width(),
            honest(),
            airKeep(),
            digging(),
            laying(),
            fearsWater(),
            true,
            danger()
        );
    }

    default Moves.Body honestly() {
        return new Moves.Body(
            walkCost(),
            stepHeight(),
            height(),
            canJump(),
            width(),
            true,
            airKeep(),
            digging(),
            laying(),
            fearsWater(),
            hops(),
            danger()
        );
    }

    default double jumpCost() {
        return 3.0;
    }

    default double diagonalCost() {
        return walkCost() * 1.4142;
    }
}
