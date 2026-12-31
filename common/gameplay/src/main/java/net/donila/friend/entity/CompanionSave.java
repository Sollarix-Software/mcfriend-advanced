package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.task.Flower;
import net.donila.friend.task.HoldsFish;
import net.donila.friend.task.Received;
import net.donila.friend.task.SeasonalWork;
import net.donila.friend.wood.Request;

/** Preserve the on-disk keys and restore dependent components in their original order. */
final class CompanionSave {
    private CompanionSave() {}

    static long timer(CompanionTag tag, String key, long maximum) {
        return tag.contains(key) ? Math.min(tag.getLong(key), maximum) : -1L;
    }

    static BoryaEntity.SeeOff conduct(int index) {
        BoryaEntity.SeeOff[] values = BoryaEntity.SeeOff.values();
        return index >= 0 && index < values.length ? values[index] : BoryaEntity.SeeOff.NO;
    }

    static void readRelations(PlayerRelations relations, CompanionTag nbt, long now) {
        relations.clear();
        for (CompanionTag entry : nbt.children("PlayerRelations")) {
            if (!entry.contains("Trust")) continue;
            relations.restore(entry.uuid("Player"), entry.getDouble("Trust"),
                entry.getLong("LastSeen"), entry.getLong("NextGift"), now);
        }
    }

    static void writeRelations(PlayerRelations relations, CompanionTag nbt) {
        List<CompanionTag> players = new ArrayList<>();
        relations.forEach((id, memory) -> {
            CompanionTag entry = new CompanionTag();
            entry.putUuid("Player", id);
            entry.putDouble("Trust", memory.trust.value());
            entry.putLong("LastSeen", memory.lastSeen);
            entry.putLong("NextGift", memory.nextGift);
            players.add(entry);
        });
        nbt.putChildren("PlayerRelations", players);
    }

    static void read(BoryaEntity who, CompanionTag nbt) {
        long now = who.behaviorTime();
        UUID owner = nbt.uuid("CompanionOwner");
        if (owner != null) who.setOwnerId(owner);
        who.looks.named(nbt.getBoolean("CompanionNamed"));
        who.restoreAppearance(nbt.getString("CompanionScarf"),
            nbt.contains("CompanionCoat") ? CompanionLooks.coat(nbt.getInt("CompanionCoat")) : null,
            nbt.contains("CompanionSkin") ? CompanionLooks.skin(nbt.getInt("CompanionSkin")) : null);
        who.earStyle(nbt.contains("CompanionEars") ? nbt.getInt("CompanionEars") : EarStyle.NONE);
        who.readOrders(nbt.value());
        who.life.read(nbt);

        SeasonalWork.load(who, nbt.value());
        who.bubble().readHistory(nbt.value());

        who.foundFood = nbt.uuid("НайдиЕды");
        who.foundFoodWith = nbt.getLong("НайдиЕдыС");
        who.foundFoodBehindMe = nbt.getBoolean("НайдиЕдыЗаМной");
        Flower.byTakeFromHand(who);
        HoldsFish.byTakeFromHand(who);
        Received.byTakeFromHand(who);
        who.flowers().load(nbt.value());
        who.fish().load(nbt.value());
        who.meters().load(nbt.value());
        who.tired().load(nbt.value());
        who.faintSaved = nbt.getBoolean("Обморок");
        who.restoreDeath(nbt.getBoolean("Погиб"));
        who.conduct = conduct(nbt.getInt("Проводы"));
        who.refusalConduct = nbt.getBoolean("ПроводыОтказ");
        who.throwName = nbt.getBoolean("ПроводыБросили");
        who.walled = nbt.contains("Замуровал") ? BoryaEntity.unpackPosition(nbt.getLong("Замуровал")) : null;
        who.walledWho = nbt.uuid("ЗамуровалКто");

        who.gear().readIt(nbt.value());
        who.stockBlock().readIt(nbt.value());
        who.stockTree().readIt(nbt.value(), now);
        who.stockIron().readIt(nbt.value());
        who.grove().readIt(nbt.value(), now);
        who.behindMePlace = nbt.contains("ЗаМнойМесто") ? BoryaEntity.unpackPosition(nbt.getLong("ЗаМнойМесто")) : null;
        who.behindMeWith = nbt.getLong("ЗаМнойС");
        who.wokeHimIn = timer(nbt, "РазбудилиВ", now);
        who.wokeHimToMorning = nbt.getBoolean("РазбудилиДоУтра");
        who.wokeHimWithoutStrength = nbt.getBoolean("РазбудилиБезСил");
        who.hurtTo = timer(nbt, "ОбиделсяДо", now + 1200L);
        who.hurtBehindWallTo = nbt.getBoolean("ОбидаЗаСтену") ? who.hurtTo : -1L;
        who.hitInSleep2 = nbt.getInt("УдаровВоСне");
        who.hitInSleepWith = timer(nbt, "УдарыВоСнеС", now);
        who.burrowOpens(Arrays.stream(nbt.getLongArray("НораОткрыть"))
            .mapToObj(BoryaEntity::unpackPosition).collect(Collectors.toList()));
        who.burrowBlocks.clear();
        who.burrowOpens().forEach(pos -> {
            String state = nbt.getString("BurrowBlock_" + pos.asLong());
            if (!state.isEmpty() && who.burrowBlocks.size() < 64) who.burrowBlocks.put(pos, state);
        });
        who.burrowStands = nbt.getBoolean("НораСтоя") && !who.burrowOpens().isEmpty();
        if (!who.burrowOpens().isEmpty()) {
            who.burrowEntrance(Arrays.stream(nbt.getLongArray("НораВход"))
                .mapToObj(BoryaEntity::unpackPosition).collect(Collectors.toList()));
        }

        who.notes().load(nbt.value());
        who.diary().load(nbt.value());
        who.home().load(nbt.value());
        who.tasks().queue.read(nbt);
        who.bed().load(nbt.value());
        who.eventHome().load(nbt.value(), now);
        who.met().load(nbt.value());
        who.said().load(nbt.value(), now);
        who.firewood = nbt.contains("Дрова") ? Request.load(nbt.child("Дрова").value()) : null;
        who.inventory().load(nbt.child("Инвентарь").value());
        who.byHome = nbt.getBoolean("УДома");
        who.homeAlongButton = nbt.getBoolean("ДомойПоКнопке");
        who.homeParted = nbt.getBoolean("ДомойРазошлись");
        who.greet = nbt.getBoolean("Поздороваться");
        who.wasNearby = nbt.getBoolean("БылРядом");
        who.behindMeFar = nbt.getBoolean("ЗаМнойДалеко");
        who.onFootAfterDeaths = nbt.getBoolean("ПешкомПослеСмерти");
        who.yourDeaths = nbt.contains("ТвоихСмертей") ? nbt.getInt("ТвоихСмертей") : -1;

        who.mine().load(nbt.value());
        who.ownMine().load(nbt.value(), now);
        who.parting().load(nbt.value());
        who.longRun().load(nbt.value());
        who.underGround().load(nbt.value());
        who.pickaxe().load(nbt.value());
        who.building22().load(nbt.value());
        who.otherWorld().load(nbt.value());
        who.fromWritten = true;
        who.hunger().load(nbt.value(), now);
        who.building2().load(nbt.value());
        who.homeRepair().load(nbt.value());

        java.util.Map<UUID, Long> hitRefusals = new java.util.HashMap<>();
        for (CompanionTag entry : nbt.children("PlayerHitRefusals")) {
            UUID player = entry.uuid("Player");
            if (player != null) hitRefusals.put(player, entry.getLong("Until"));
        }
        who.playerHits.restore(hitRefusals, now);
        readRelations(who.relations(), nbt, now);
        who.readSavedLoot(nbt.value());

        who.poutsOnPrep = nbt.uuid("ДуетсяНа");
        who.poutsTo = timer(nbt, "ДуетсяДо", now + 1200L);
        who.firewoodRefusal = nbt.getString("ДроваОтказ");
        if (nbt.contains("Выключатели")) {
            CompanionTag mine = nbt.child("Выключатели");

            for (String name : who.switches.keySet()) {
                if (mine.contains(name)) {
                    who.switches.put(name, mine.getBoolean(name));
                }
            }
        }
    }

    static void write(BoryaEntity who, CompanionTag nbt) {
        who.life.write(nbt);
        long now = who.behaviorTime();
        if (!who.scarf().isEmpty()) nbt.putString("CompanionScarf", who.scarf());
        who.ownerId().ifPresent(owner -> nbt.putUuid("CompanionOwner", owner));
        nbt.putBoolean("CompanionNamed", who.looks.named());
        nbt.putInt("CompanionCoat", who.coat());
        nbt.putInt("CompanionSkin", who.baseSkin());
        nbt.putInt("CompanionEars", who.earStyle());
        who.writeOrders(nbt.value());

        SeasonalWork.save(who, nbt.value());
        nbt.value().put("SpeechHistory", who.bubble().historySnapshot());
        who.flowers().save(nbt.value());
        who.fish().save(nbt.value());
        who.meters().save(nbt.value());
        who.tired().save(nbt.value());
        nbt.putBoolean("Обморок", who.inFaint() || who.faintSaved);
        nbt.putBoolean("Погиб", who.perished());
        if (who.foundFood != null) {
            nbt.putUuid("НайдиЕды", who.foundFood);
            nbt.putLong("НайдиЕдыС", who.foundFoodWith);
            nbt.putBoolean("НайдиЕдыЗаМной", who.foundFoodBehindMe);
        }

        nbt.putInt("Проводы", who.conduct().ordinal());
        nbt.putBoolean("ПроводыОтказ", who.refusalConduct);
        nbt.putBoolean("ПроводыБросили", who.throwName);
        if (who.walled != null) {
            nbt.putLong("Замуровал", who.walled().asLong());
        }

        if (who.walledWho != null) {
            nbt.putUuid("ЗамуровалКто", who.walledWho);
        }

        who.gear().saved(nbt.value());
        who.stockBlock().saved(nbt.value());
        who.stockTree().saved(nbt.value());
        who.stockIron().saved(nbt.value());
        who.grove().saved(nbt.value());
        if (who.behindMePlace != null) {
            nbt.putLong("ЗаМнойМесто", who.behindMePlace().asLong());
        }

        nbt.putLong("ЗаМнойС", who.behindMeWith);
        nbt.putLong("РазбудилиВ", who.wokeHimIn);
        nbt.putBoolean("РазбудилиДоУтра", who.wokeHimToMorning);
        nbt.putBoolean("РазбудилиБезСил", who.wokeHimWithoutStrength);
        nbt.putLong("ОбиделсяДо", who.hurtTo);
        nbt.putBoolean("ОбидаЗаСтену", who.hurtTo == who.hurtBehindWallTo);
        nbt.putInt("УдаровВоСне", who.hitInSleep2);
        nbt.putLong("УдарыВоСнеС", who.hitInSleepWith);
        who.burrowOpens().forEach(pos -> {
            String state = who.burrowBlocks.get(pos);
            if (state != null) nbt.putString("BurrowBlock_" + pos.asLong(), state);
        });
        nbt.putLongArray("НораОткрыть", who.burrowOpens().stream().mapToLong(pos -> pos.asLong()).toArray());
        nbt.putBoolean("НораСтоя", who.burrowStands());
        nbt.putLongArray("НораВход", who.burrowEntrance().stream().mapToLong(pos -> pos.asLong()).toArray());

        who.notes().save(nbt.value());
        who.diary().save(nbt.value());
        who.home().save(nbt.value());
        who.tasks().queue.write(nbt);
        who.bed().save(nbt.value());
        who.eventHome().save(nbt.value());
        who.met().save(nbt.value());
        who.said().save(nbt.value());
        if (who.firewood != null) {
            nbt.value().put("Дрова", who.firewood().save());
        }

        nbt.value().put("Инвентарь", who.inventory().save());

        nbt.putBoolean("УДома", who.byHome);
        nbt.putBoolean("ДомойПоКнопке", who.homeAlongButton);
        nbt.putBoolean("ДомойРазошлись", who.homeParted);
        nbt.putBoolean("Поздороваться", who.greet);
        nbt.putBoolean("БылРядом", who.wasNearby);
        nbt.putBoolean("ЗаМнойДалеко", who.behindMeFar);
        nbt.putBoolean("ПешкомПослеСмерти", who.onFootAfterDeaths);
        nbt.putInt("ТвоихСмертей", who.yourDeaths);

        who.mine().save(nbt.value());
        who.ownMine().save(nbt.value());
        who.parting().save(nbt.value());
        who.longRun().save(nbt.value());
        who.underGround().save(nbt.value());
        who.pickaxe().save(nbt.value());
        who.building22().save(nbt.value());
        who.otherWorld().save(nbt.value());
        who.hunger().save(nbt.value());
        who.building2().save(nbt.value());
        who.homeRepair().save(nbt.value());

        List<CompanionTag> hitRefusals = new ArrayList<>();
        who.playerHits.activeRefusals(now).forEach((player, until) -> {
            CompanionTag entry = new CompanionTag();
            entry.putUuid("Player", player);
            entry.putLong("Until", until);
            hitRefusals.add(entry);
        });
        if (!hitRefusals.isEmpty()) nbt.putChildren("PlayerHitRefusals", hitRefusals);
        writeRelations(who.relations(), nbt);
        who.writeSavedLoot(nbt.value());
        if (who.poutsOnPrep != null) {
            nbt.putUuid("ДуетсяНа", who.poutsOnPrep);
            nbt.putLong("ДуетсяДо", who.poutsTo);
        }

        nbt.putString("ДроваОтказ", who.firewoodRefusal);
        CompanionTag mine = new CompanionTag();
        who.switches.forEach(mine::putBoolean);
        nbt.put("Выключатели", mine);
    }
}
