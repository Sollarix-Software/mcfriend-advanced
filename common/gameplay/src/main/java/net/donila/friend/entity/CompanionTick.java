package net.donila.friend.entity;

import java.util.Locale;
import java.util.Map.Entry;
import net.donila.friend.McFriend;
import net.donila.friend.debug.ActionLog;
import net.donila.friend.module.FriendModules;
import net.donila.friend.skills.FriendshipMind;
import net.donila.friend.task.Boom;
import net.donila.friend.task.Fear;
import net.donila.friend.task.Task;
import net.donila.friend.debug.Panel;
import net.donila.friend.debug.WeatherPanel;
import net.donila.friend.diary.Diary;
import net.donila.friend.meter.Meter;
import net.donila.friend.meter.Meters;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.talk.TalkPanel;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Teleport;

/** The order of server-side updates is shared by all versions. */
final class CompanionTick {
    private CompanionTick() {}

    /** Runs after vanilla movement and entity tracking, including on the client. */
    static void update(BoryaEntity who) {
        boolean server = who.serverSide();
        int tick = who.walkAge();
        if (server) {
            if (tick % 5 == 0 && who.nearCrampedPlayer()) who.crampedTo = tick + 40;
            who.syncExpressions(tick > who.inspectsTo, tick < who.crampedTo);
        }
        who.eyes().tick();
        who.bubble().tick();
        if (!server) {
            ActionLog.tickClient(who);
            return;
        }
        who.listenWithEars();
        if (tick % 20 == 0 && who.isAlive()) who.tasks().queue.tick(who);
        FriendModules.tick(who);
        FriendshipMind.tick(who);
        if (tick % 10 == 0 && who.isAlive()) LivingSocial.tick(who);
        if (tick % 10 == 0 && who.withoutDoes() && !who.isSleeping() && !who.inFaint()
            && !CompanionBehavior.dangerous(who) && who.getTarget() == null) {
            who.music.listen(who);
        }
        if (who.angry() && tick % 100 == 0 && !who.bubble().say() && !who.isSleeping()) {
            who.vein(1.2F);
        }

        who.tickRevival();
        long now = who.behaviorTime();
        boolean angry = now < who.hurtTo && who.isAlive() && !who.isSleeping() && !who.inFaint();
        Task task = who.tasks().current();
        boolean important = who.bubble().say() || task instanceof Boom || task instanceof Fear;
        who.eyes().angry2(angry ? (who.hurtTo - now) / 20.0F : 0.0F, important);
        if (who.isAlive()) {
            OwnLoading.hold(who);
            if (tick % 10 == 0) TravelState.recordCrumb(who);
        }
        who.updatePoseAndLeash();
        boolean burning = who.isOnFire() && who.isAlive();
        if (burning && !who.burns) who.caughtFire();
        who.burns = burning;
        ActionLog.tick(who);
    }

    static void run(BoryaEntity who) {
        who.notes().tidy(who.behaviorTime());
        who.gather();
        who.homeRepair.offer(who);
        who.homeBuilding.offer(who);

        for (Panel.Flip flip : Panel.flips(who.panelId())) {
            who.flip(flip.name(), flip.on());
        }

        TalkPanel.take(who);

        for (Panel.Edit edit : Panel.take(who.panelId())) {
            who.meters().set(edit.meter(), edit.value());
        }

        for (Panel.Forget forget : Panel.forgets(who.panelId())) {
            who.diary().drop(forget.entry());
        }

        who.tired().tick(who);
        if (who.ordered && Tiredness.withoutStrength(who)) {
            McFriend.LOGGER.info("Боря: сил нет — приказ бросаю");
            who.stop();
            Remark.say2(who, Lines.WITHOUT_STRENGTH, null);
        }

        who.grumbling3();
        CompanionBehavior.changeDue(who);
        who.whenYouWillCome();
        who.throwName2().tick(who);
        who.lookOnPrepThrow();
        CompanionBehavior.grumblingLook(who);
        CompanionBehavior.lookForNowSay2(who);
        CompanionBehavior.answerLook(who);
        CompanionBehavior.youDatLook(who);
        CompanionBehavior.afterBrawlLook(who);
        if (Tiredness.step(who) && !who.runsAway) {
            who.onPrepStep("устал");
        }

        for (Meters.Change change : who.meters().tick()) {
            McFriend.LOGGER
                .info(
                    "Боря: {} {} — пояс {} из {}",
                    new Object[]{change.meter().name(), change.down() ? "упало до" : "поднялось до", change.to(), change.meter().levels() - 1}
                );
        }

        who.ears().sky(who);
        who.ears().blast(who);
        who.watched().tick(who);
        who.weather().tick(who);
        who.sheltered2().tick(who);
        WeatherPanel.borya(who);
        if (who.home().tick(who)) {
            if (who.sharedCompanion()) who.home().bindManager(SharedAccess.owner(who));
            if (who.home().player() != null) {
                who.eventHome.check(who, who.home().player(), who.home().last());
            }

            who.bed().check(who);
        }

        if (who.walkAge() % 20 == 0) {
            who.bed().look(who);
            who.bed().sayAboutItNew(who);
        }

        who.mine().tick(who);
        who.ownMine().tick(who);
        who.parting().tick(who);
        who.hunger().tick(who);
        TravelState.afterDeathsCheck(who);
        CompanionBehavior.byHomeCheck(who);
        boolean quiet = who.silentWithoutYouDat();
        who.met().silent(quiet);
        who.said().silent(quiet);
        if (who.greet && who.walkAge() % 5 == 0) {
            Appearance.greet(who);
        }

        who.firewoodRefusalCheck();
        TravelState.nearbyCheck(who);
        if (who.walkAge() % 20 == 0) {
            TravelState.behindMeFarCheck(who);
            TravelState.youWasWritten(who);
        }

        who.enemy().tick(who);
        who.heals();
        if (who.refusalConduct && who.dayForTasks()) {
            who.refusalConduct = false;
        }

        if (who.switched("ходить за мной") && Appearance.firstBottom(who.walkWorld())) {
            who.flip("ходить за мной", false);
        }

        if (who.throwName && who.dayForTasks()) {
            who.throwName = false;
        }

        who.pointsBorya();
        who.waitAnswer();
        Teleport.tick(who);
        who.longRun().tick(who);
        if (!who.meetings.tick(who) && (!net.donila.friend.module.dynamictrees.DynamicTreesModule.waiting(who)
                || FriendModules.ridingWithPlayer(who))) {
            who.tasks().tick(who);
        }
        who.gear().tick(who);
        who.stockBlock().tick(who);
        who.stockTree().tick(who);
        who.stockIron().tick(who);
        who.grove().tick(who);
        who.building22().tick(who);
        who.underGround().tick(who);
        who.pickaxe().tick(who);
        who.otherWorld().tick(who);
        who.shieldSlows();
        if (who.isSleeping() && !(who.tasks().current() instanceof Sleep) && !CompanionVisits.sleeping(who)) {
            who.endCompanionSleep();
            who.bubble().sleep(false);
        } else if (who.isSleeping()) {
            who.stayInBed();
        }

        who.water().tick(who);
        who.aboutRain().tick(who);
        who.aboutTired.tick(who);
        if (Panel.running() && ++who.sinceShown >= 5) {
            who.sinceShown = 0;
            Panel.publish(who.panelId(), snapshot(who));
        }
    }

    private static String snapshot(BoryaEntity who) {
        StringBuilder json = new StringBuilder();
        json.append("{\"кто\":")
            .append(who.panelId())
            .append(",\"имя\":")
            .append(Panel.quote(who.getName().getString()))
            .append(",\"где\":")
            .append(Panel.quote(String.format("%d, %d, %d", who.motionBlock().getX(), who.motionBlock().getY(), who.motionBlock().getZ())))
            .append(",\"дело\":")
            .append(Panel.quote(who.ordered ? "приказ человека" : who.tasks().now()))
            .append(",\"здоровье\":")
            .append(Panel.quote(String.format(Locale.ROOT, "%.1f из %.0f", who.getHealth(), who.getMaxHealth())))
            .append(",\"погода\":")
            .append(Panel.quote(who.weather().now2().word()))
            .append(",\"мокрый\":")
            .append(who.water().wet3() ? who.water().levelN() : 0)
            .append(",\"вВоде\":")
            .append(who.water().inWater())
            .append(",\"укрытие\":")
            .append(Panel.quote(who.sheltered2().word()))
            .append(",\"показатели\":[");
        boolean first = true;

        for (Meter meter : who.meters().all()) {
            if (!first) {
                json.append(',');
            }

            first = false;
            json.append("{\"имя\":")
                .append(Panel.quote(meter.name()))
                .append(",\"число\":")
                .append(round(meter.value()))
                .append(",\"низ\":")
                .append(round(meter.min()))
                .append(",\"верх\":")
                .append(round(meter.max()))
                .append(",\"пояс\":")
                .append(meter.level())
                .append(",\"поясов\":")
                .append(meter.levels())
                .append(",\"заминуту\":")
                .append(round(meter.perMinute()))
                .append(",\"границы\":[");
            double[] edges = meter.edges();

            for (int i = 0; i < edges.length; i++) {
                if (i > 0) {
                    json.append(',');
                }

                json.append(round(edges[i]));
            }

            json.append("]}");
        }

        json.append("],\"выключатели\":[");
        boolean firstSwitch = true;

        for (Entry<String, Boolean> one : who.switches.entrySet()) {
            if (!firstSwitch) {
                json.append(',');
            }

            firstSwitch = false;
            json.append("{\"имя\":").append(Panel.quote(one.getKey())).append(",\"включён\":").append(one.getValue()).append('}');
        }

        json.append("],\"журнал\":[");
        long now = who.behaviorTime();
        boolean firstEntry = true;

        for (Diary.Entry entry : who.diary().all(now)) {
            if (!firstEntry) {
                json.append(',');
            }

            firstEntry = false;
            json.append("{\"номер\":")
                .append(entry.id())
                .append(",\"назад\":")
                .append((now - entry.when()) / 20L)
                .append(",\"что\":")
                .append(Panel.quote(entry.what()))
                .append(",\"с\":")
                .append(Panel.quote(entry.detail()))
                .append(",\"вещь\":")
                .append(Panel.quote(entry.thing()))
                .append(",\"сколько\":")
                .append(entry.count())
                .append(",\"дело\":")
                .append(Panel.quote(entry.chapter()))
                .append(",\"почему\":")
                .append(Panel.quote(entry.why()))
                .append(",\"кому\":")
                .append(Panel.quote(entry.whom()))
                .append(",\"где\":")
                .append(Panel.quote(entry.place()))
                .append(",\"когда\":")
                .append(Panel.quote(entry.daytime()))
                .append(",\"класс\":")
                .append(Panel.quote(Diary.categoryEvent(entry.what()).name))
                .append('}');
        }

        return json.append("]}").toString();
    }

    private static String round(double raw) {
        return String.format(Locale.ROOT, "%.2f", raw);
    }
}
