package net.donila.friend.perception;

enum OrePattern {
    UNKNOWN("какой-то незнакомый камень, внутри что-то есть", "some unfamiliar stone with something inside"),
    COAL_ORE("чёрные матовые пятна в сером камне", "dull black spots in gray stone"),
    DEEPSLATE_COAL_ORE("угольно-чёрные пятна в почти чёрном камне", "pitch-black spots in almost black stone"),
    IRON_ORE("бледно-рыжие продолговатые потёки в сером камне", "pale rusty-orange streaks in gray stone"),
    DEEPSLATE_IRON_ORE("бледно-рыжие потёки в тёмно-сером камне", "pale rusty-orange streaks in dark gray stone"),
    COPPER_ORE("оранжевые и зеленоватые пятна вперемешку в сером камне", "mixed orange and greenish spots in gray stone"),
    DEEPSLATE_COPPER_ORE("оранжевые и зеленоватые пятна в тёмно-сером камне", "orange and greenish spots in dark gray stone"),
    GOLD_ORE("крупные жёлтые блестящие капли в сером камне", "large shiny yellow drops in gray stone"),
    DEEPSLATE_GOLD_ORE("жёлтые блестящие капли в тёмно-сером камне", "shiny yellow drops in dark gray stone"),
    REDSTONE_ORE("ярко-красные округлые пятна в сером камне", "bright red rounded spots in gray stone"),
    DEEPSLATE_REDSTONE_ORE("ярко-красные пятна в тёмно-сером камне", "bright red spots in dark gray stone"),
    LAPIS_ORE("ярко-синие угловатые крапины в сером камне", "bright blue angular flecks in gray stone"),
    DEEPSLATE_LAPIS_ORE("ярко-синие крапины в тёмно-сером камне", "bright blue flecks in dark gray stone"),
    EMERALD_ORE("ярко-зелёные кристаллики в сером камне", "tiny bright green crystals in gray stone"),
    DEEPSLATE_EMERALD_ORE("ярко-зелёные кристаллики в тёмно-сером камне", "tiny bright green crystals in dark gray stone"),
    DIAMOND_ORE("бирюзовые угловатые кристаллы, светлые на изломе, в сером камне", "turquoise angular crystals, pale at the edges, in gray stone"),
    DEEPSLATE_DIAMOND_ORE("бирюзовые кристаллы в тёмно-сером камне", "turquoise crystals in dark gray stone"),
    NETHER_GOLD_ORE("мелкие жёлтые крапинки в тёмно-красной ноздреватой породе", "tiny yellow specks in dark red porous rock"),
    NETHER_QUARTZ_ORE("белые изогнутые полосы в тёмно-красной ноздреватой породе", "curved white stripes in dark red porous rock"),
    ANCIENT_DEBRIS("бурый металлический блок с тёмными разводами, без блеска", "a dull brown metallic block with dark swirls, no shine");

    private final String russian;
    private final String english;

    OrePattern(String russian, String english) {
        this.russian = russian;
        this.english = english;
    }

    String describe(boolean inEnglish) { return inEnglish ? english : russian; }
}
