package net.donila.friend.nodes;
import java.util.function.Predicate;

abstract class ItemRules {
    static final String EXCESS = "лишнее";
    static final String FOOD = "еда";
    static final String ATE_FOOD = "съедобная еда";
    static final String POISON = "отрава";
    static final String TOOL = "инструмент";
    static final String WHAT_SOME = "что-нибудь";

    static <S> Predicate<S> select(String name, Predicate<S> tool, Predicate<S> edible,
                                   Predicate<S> poisons, Predicate<S> empty) {
        switch (name) {
            case EXCESS: return stack -> !tool.test(stack) && !edible.test(stack);
            case FOOD: return edible;
            case ATE_FOOD: return stack -> edible.test(stack) && !poisons.test(stack);
            case POISON: return poisons;
            case TOOL: return tool;
            case WHAT_SOME: return empty.negate();
            default: throw new IllegalArgumentException("правила «" + name + "» мод не знает");
        }
    }
}
