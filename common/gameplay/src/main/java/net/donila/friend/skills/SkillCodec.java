package net.donila.friend.skills;

import java.util.List;

/** Persistent keys shared by world saves and network mirrors. Runtime clocks stay local. */
final class SkillCodec {
    private SkillCodec() {}

    static void read(WorldSkills p, SkillTag tag) {
        p.opens2 = tag.strings("открытые");
        p.pointsFear = tag.getInt("очкиБоя");
        p.levelNFear = tag.getInt("уровеньБоя");
        p.experienceFear = tag.getInt("опытБоя");
        p.wallShow = tag.contains("стенкиПоказаны") ? tag.integers("стенкиПоказаны") : null;
        p.nodeShow = tag.contains("узлыПоказаны") ? tag.strings("узлыПоказаны") : null;
        p.tierFearShow = tag.contains("ступеньБояПоказана") ? tag.getInt("ступеньБояПоказана") : null;
        p.lockFearBroke = tag.getBoolean("замокБояСломан");
        p.livedThrough = tag.contains("прожито") ? tag.getLong("прожито") : -1L;
        p.clockWas = tag.contains("часыБыли") ? tag.getLong("часыБыли") : -1L;
        p.pointsBoryaTake = tag.getInt("очкиБориВзято");
        p.pointsBoryaShow = tag.getInt("очкиБориПоказано");
        p.tierBoryaShow = tag.contains("ступеньБориПоказана") ? tag.getInt("ступеньБориПоказана") : null;
        p.pointsMine = tag.getInt("очкиШахты");
        p.levelNMine = tag.getInt("уровеньШахты");
        p.experienceMine = tag.getInt("опытШахты");
        p.wallMineShow = tag.contains("стенкиШахтыПоказаны") ? tag.integers("стенкиШахтыПоказаны") : null;
        p.nodeMineShow = tag.contains("узлыШахтыПоказаны") ? tag.strings("узлыШахтыПоказаны") : null;
        p.tierMineShow = tag.contains("ступеньШахтыПоказана") ? tag.getInt("ступеньШахтыПоказана") : null;
        p.pickaxeMineShow = tag.getBoolean("киркаШахтыПоказана");
        p.inPlaceInMine = tag.getLong("вместеВШахте");
        p.oreLearns = tag.contains("рудыУчёбы") ? tag.strings("рудыУчёбы") : List.of();
        p.firstCoal = tag.getBoolean("первыйУголь");
        p.firstIron = tag.getBoolean("первоеЖелезо");
        p.firstLapis = tag.getBoolean("первыйЛазурит");
        p.firstOre = tag.contains("первыеРуды") ? tag.strings("первыеРуды") : List.of();
        p.firstDigWait = tag.getBoolean("первоеКопаниеЖдёт");
        p.earnedGarden = tag.getInt("заработаноСада");
        p.buildingPointsEarned = Math.max(0, Math.min(BuildingProgress.MAX_POINTS, tag.getInt("buildingPointsEarned")));
        BuildingProgress.migrate(p);
        p.earnedHerd = tag.getInt("заработаноСтада");
        p.tierGardenShow = tag.contains("ступеньСадаПоказана") ? tag.getInt("ступеньСадаПоказана") : null;
        p.tierHerdShow = tag.contains("ступеньСтадаПоказана") ? tag.getInt("ступеньСтадаПоказана") : null;
        p.pointsGardenAfter = tag.getLong("очкоСадаПосле");
        p.pointsHerdAfter = tag.getLong("очкоСтадаПосле");
        p.reactionGardenOpens = tag.getBoolean("реакцияСадаОткрыт");
        p.reactionHerdOpens = tag.getBoolean("реакцияСтадаОткрыт");
        p.reactionGardenTier = tag.getInt("реакцияСадаСтупень");
        p.reactionHerdTier = tag.getInt("реакцияСтадаСтупень");
        p.earnedFriendship = Math.max(0, Math.min(FriendshipRules.MAX_POINTS, tag.getInt("earnedFriendship")));
        p.friendshipXp = Math.max(0, tag.getInt("friendshipXp"));
        p.friendshipCooldowns.clear();
        p.friendshipCooldowns.putAll(tag.longs("friendshipCooldowns"));
        p.friendshipDayXp = Math.max(0, tag.getInt("friendshipDayXp"));
        p.friendshipDay = tag.contains("friendshipDay") ? tag.getLong("friendshipDay") : -1L;
        p.lastGiftDay = tag.contains("lastGiftDay") ? tag.getLong("lastGiftDay") : -1L;
        p.lastRareGiftDay = tag.contains("lastRareGiftDay") ? tag.getLong("lastRareGiftDay") : -1L;
        p.friendshipNightDay = tag.contains("friendshipNightDay") ? tag.getLong("friendshipNightDay") : -1L;
        p.rareGiftActiveTicks = Math.max(0L, tag.getLong("rareGiftActiveTicks"));
    }

    static void write(WorldSkills p, SkillTag tag) {
        tag.putStrings("открытые", p.opens2);
        tag.putInt("очкиБоя", p.pointsFear);
        tag.putInt("уровеньБоя", p.levelNFear);
        tag.putInt("опытБоя", p.experienceFear);
        if (p.wallShow != null) {
            tag.putIntegers("стенкиПоказаны", p.wallShow);
        }

        if (p.nodeShow != null) {
            tag.putStrings("узлыПоказаны", p.nodeShow);
        }

        if (p.tierFearShow != null) {
            tag.putInt("ступеньБояПоказана", p.tierFearShow);
        }

        tag.putBoolean("замокБояСломан", p.lockFearBroke);
        tag.putLong("прожито", p.livedThrough);
        tag.putLong("часыБыли", p.clockWas);
        tag.putInt("очкиБориВзято", p.pointsBoryaTake);
        tag.putInt("очкиБориПоказано", p.pointsBoryaShow);
        if (p.tierBoryaShow != null) {
            tag.putInt("ступеньБориПоказана", p.tierBoryaShow);
        }

        tag.putInt("очкиШахты", p.pointsMine);
        tag.putInt("уровеньШахты", p.levelNMine);
        tag.putInt("опытШахты", p.experienceMine);
        if (p.wallMineShow != null) {
            tag.putIntegers("стенкиШахтыПоказаны", p.wallMineShow);
        }

        if (p.nodeMineShow != null) {
            tag.putStrings("узлыШахтыПоказаны", p.nodeMineShow);
        }

        if (p.tierMineShow != null) {
            tag.putInt("ступеньШахтыПоказана", p.tierMineShow);
        }

        tag.putBoolean("киркаШахтыПоказана", p.pickaxeMineShow);
        tag.putLong("вместеВШахте", p.inPlaceInMine);
        tag.putStrings("рудыУчёбы", p.oreLearns);
        tag.putBoolean("первыйУголь", p.firstCoal);
        tag.putBoolean("первоеЖелезо", p.firstIron);
        tag.putBoolean("первыйЛазурит", p.firstLapis);
        tag.putStrings("первыеРуды", p.firstOre);
        tag.putBoolean("первоеКопаниеЖдёт", p.firstDigWait);
        tag.putInt("заработаноСада", p.earnedGarden);
        tag.putInt("buildingPointsEarned", p.buildingPointsEarned);
        tag.putInt("заработаноСтада", p.earnedHerd);
        if (p.tierGardenShow != null) {
            tag.putInt("ступеньСадаПоказана", p.tierGardenShow);
        }
        if (p.tierHerdShow != null) {
            tag.putInt("ступеньСтадаПоказана", p.tierHerdShow);
        }
        tag.putLong("очкоСадаПосле", p.pointsGardenAfter);
        tag.putLong("очкоСтадаПосле", p.pointsHerdAfter);
        tag.putBoolean("реакцияСадаОткрыт", p.reactionGardenOpens);
        tag.putBoolean("реакцияСтадаОткрыт", p.reactionHerdOpens);
        tag.putInt("реакцияСадаСтупень", p.reactionGardenTier);
        tag.putInt("реакцияСтадаСтупень", p.reactionHerdTier);
        tag.putInt("earnedFriendship", p.earnedFriendship);
        tag.putInt("friendshipXp", p.friendshipXp);
        tag.putLongs("friendshipCooldowns", p.friendshipCooldowns);
        tag.putInt("friendshipDayXp", p.friendshipDayXp);
        tag.putLong("friendshipDay", p.friendshipDay);
        tag.putLong("lastGiftDay", p.lastGiftDay);
        tag.putLong("lastRareGiftDay", p.lastRareGiftDay);
        tag.putLong("friendshipNightDay", p.friendshipNightDay);
        tag.putLong("rareGiftActiveTicks", p.rareGiftActiveTicks);
    }
}
