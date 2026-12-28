package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.talk.Lines;

/** Orders, requests and cooldowns. Minecraft supplies world time, locations and weather. */
public abstract class WoodOrders<W, P, D> {
    abstract long time(W world);
    abstract P immutable(P pos);
    abstract long pack(P pos);
    abstract P position(long packed);
    abstract int directionId(D direction);
    abstract D direction(int id);
    final StockObserver observer = new StockObserver();

    private boolean canMake(BoryaEntity who) {
        List<WoodenThings.Order> orders = WoodenThings.madeFrom(who, HouseholdAccess.world(who), need2, WoodenThings.stoneByHim(who));
        boolean table = WoodenThings.craftingTableInSack(who) || WoodenThings.craftingTableNearby(HouseholdAccess.world(who), ErrandWorld.block(who)) != null;
        return !orders.isEmpty() && WoodenThings.grip2(WoodenThings.inSack(who), orders, !table);
    }

    final boolean requested(BoryaEntity who, WoodStock.Offer offer) {
        if (!this.need2.isEmpty() && WoodenThings.mines2()) {
            for (WoodenThings.Order z2 : this.need2) {
                if (WoodenThings.fit(z2.thing2(), offer.stack)
                    && (z2.tier() == WoodenThings.Tier.TREE || !WoodenThings.worse(z2.thing2(), java.util.Collections.singletonList(offer.stack), z2.tier()))) {
                    return true;
                }
            }

            return WoodenThings.stone2(offer.stack)
                ? WoodenThings.stoneByHim(who) < WoodenThings.stoneOnPrep(WoodenThings.stone(this.need2))
                : WoodenThings.tree(offer.stack) && !WoodenThings.grip2(WoodenThings.inSack(who), this.need2, false);
        } else {
            return false;
        }
    }

    WoodOrders(D north) { this.ladderWhereTo = north; }

    static final int COUNTS = 20;
    static final long NO_TREE = 12000L;
    final List<WoodenThings.Order> need2 = new ArrayList<>();
    private long stoneNoTo = -1L;
    static final long NO_STONE = 12000L;
    private boolean stoneAsked;
    private int digStone;
    private boolean stoneNearby;
    private P ladder;
    private D ladderWhereTo;
    private int ladderDeeper;
    final List<P> withoutStone = new ArrayList<>();
    private BoryaEntity.PickedUp saw;
    private long noTreeTo = -1L;
    private boolean askedTree2;
    private P streetCraftingTable;
    String question = "";
    String answer = "";
    public static final String CRAFTING_TABLE = "верстак";
    public static final String SHOW = "покажу";
    public static final String WHERE_WANTED = "где хочешь";
    private UUID show3;
    private P show2;
    private int inWindow;
    private int changes;
    private boolean doesNearby;
    static final double YOU_NEARBY = 16.0;

    public boolean stoneNo(W world3) {
        return time(world3) < this.stoneNoTo;
    }

    public void stoneNoNearby(W world3) {
        this.stoneNoTo = time(world3) + 12000L;
        McFriend.LOGGER.info("Боря: добыча — камня до 64 блоков от дома нет, не ищу до {}", this.stoneNoTo);
    }

    boolean stoneAsked() {
        return this.stoneAsked;
    }

    void askedStone() {
        this.stoneAsked = true;
    }

    int digStone() {
        return this.digStone;
    }

    void digStone(int howMany) {
        this.digStone = Math.max(0, howMany);
    }

    boolean stoneNearby() {
        return this.stoneNearby;
    }

    void stoneNearbyEmpty() {
        observer.markEmpty();
        this.stoneNearby = false;
    }

    void stoneNearbyGrip() {
        this.stoneNearby = false;
    }

    P ladder() {
        return this.ladder;
    }

    D ladderWhereTo() {
        return this.ladderWhereTo;
    }

    int ladderDeeper() {
        return this.ladderDeeper;
    }

    void ladder(P top, D whereTo, int DEEPER) {
        this.ladder = top == null ? null : immutable(top);
        this.ladderWhereTo = whereTo;
        this.ladderDeeper = DEEPER;
    }

    public boolean waitShow2(UUID who2) {
        return who2 != null && who2.equals(this.show3) && this.show2 == null;
    }

    public boolean showWait() {
        return this.show3 != null && this.show2 == null || CRAFTING_TABLE.equals(this.question) && SHOW.equals(this.answer);
    }

    void waitShow(UUID who2) {
        this.show3 = who2;
        this.show2 = null;
    }

    public void show(P where) {
        this.show2 = immutable(where);
    }

    P show2() {
        return this.show2;
    }

    void showEnded() {
        this.show3 = null;
        this.show2 = null;
    }

    public List<WoodenThings.Order> need2() {
        return this.need2;
    }

    public int thingInWindow() {
        return this.inWindow;
    }

    private static int mask(List<WoodenThings.Order> thing) {
        int mask = 0;

        for (WoodenThings.Order in : thing) {
            mask |= in.bit();
        }

        return mask;
    }

    public int changes() {
        return this.changes;
    }

    public boolean waitAnswer() {
        return CRAFTING_TABLE.equals(this.question);
    }

    public boolean waitYourAnswer() {
        return CRAFTING_TABLE.equals(this.question) && this.answer.isEmpty();
    }

    public void answer2(String what) {
        if (this.waitAnswer()) {
            this.answer = what;
        }
    }

    boolean treeNo(W world3) {
        return time(world3) < this.noTreeTo;
    }

    public void noTree(W world3) {
        this.noTreeTo = time(world3) + 12000L;
        McFriend.LOGGER.info("Боря: добыча — деревьев нет, в поход не раньше {}", this.noTreeTo);
    }

    boolean askedTree2() {
        return this.askedTree2;
    }

    void askedTree() {
        this.askedTree2 = true;
    }

    P streetCraftingTable() {
        return this.streetCraftingTable;
    }

    void streetCraftingTable(P where) {
        this.streetCraftingTable = where == null ? null : immutable(where);
    }

    final void update(W world3, BoryaEntity who, int age) {
        List<WoodenThings.Order> now = age % COUNTS == 0 ? WoodenThings.needAlways(who) : null;
        if (now != null) {
            this.inWindow = mask(now);
        }

        if (!WoodenThings.mines2()) {
            this.need2.clear();
            this.question = "";
            this.answer = "";
        } else {
            BoryaEntity.PickedUp p = who.pickedUp();
            if (p != null && p != this.saw) {
                this.saw = p;
                this.gift2(who, p);
                if (p.offFrom() != null && (WoodenThings.tree(p.what()) || WoodenThings.stone2(p.what()) || WoodenThings.Thing.from(p.what()) != null)) {
                    this.changes++;
                }
            }

            if (now != null) {
                if (!now.equals(this.need2)) {
                    McFriend.LOGGER.info("Боря: добыча — нужно {} (было {})", now, this.need2);
                    this.need2.clear();
                    this.need2.addAll(now);
                    this.changes++;
                }

                if (!this.treeNo(world3)) {
                    this.askedTree2 = false;
                }

                if (WoodenThings.stone(this.need2).isEmpty()
                    || WoodenThings.stoneByHim(who) >= WoodenThings.stoneOnPrep(WoodenThings.stone(this.need2))) {
                    this.stoneAsked = false;
                    this.digStone = 0;
                }

                observer.observe(who, YOU_NEARBY, time(world3));
                this.stoneNearby = this.countsStoneNearby(world3, who);
                this.doesNearby = !this.stoneNearby && this.countsDoesNearby(world3, who);
            }
        }
    }

    boolean doesNearby() {
        return this.doesNearby;
    }

    private boolean ready(W world, BoryaEntity who) {
        return who.home().home() == null && time(world) - observer.since >= 60L
            && !who.ordered() && !who.isSleeping() && !ErrandWorld.wet(who)
            && !who.inFaint() && !who.angry() && observer.canReach(who, YOU_NEARBY);
    }

    private boolean countsDoesNearby(W world, BoryaEntity who) {
        if (need2.isEmpty() || !ready(world, who)) return false;
        Task current = who.tasks().current();
        return current instanceof Follow && ((Follow) current).standsNearby(who) && canMake(who);
    }

    private boolean countsStoneNearby(W world, BoryaEntity who) {
        if (!ready(world, who) || observer.searched() || who.stockBlock().release2()
            || Pickaxe.tierPickaxe() < 1 || !who.existsPickaxe() || !BlockStock.day(HouseholdAccess.world(who)) || Sleep.youLayDown(HouseholdAccess.world(who), who)
            || who.meters().value("энергия") < 5.0 || (HouseholdAccess.world(who).isRaining() && ErrandWorld.rainingAbove(observer.player))) return false;
        Task current = who.tasks().current();
        if (current != null && !(current instanceof NothingToDo) && !(current instanceof DigsStone)
            && !(current instanceof Follow && ((Follow) current).standsNearby(who))) return false;
        return !WoodenThings.waitStone(need2, WoodenThings.stoneByHim(who)).isEmpty();
    }

    private void gift2(BoryaEntity who, BoryaEntity.PickedUp p) {
        if (p.offFrom() != null && !this.need2.isEmpty()) {
            if (WoodenThings.stone2(p.what())) {
                if (stoneNotGrip(who, p, this.need2)) {
                    who.answer2(Lines.STONE_THANKS, p.offFrom());
                }

                McFriend.LOGGER
                    .info(
                        "Боря: добыча — ты дал камня {} {}, у меня теперь {}",
                        new Object[]{p.what().getCount(), p.what().getItem(), WoodenThings.stoneByHim(who)}
                    );
            } else if (WoodenThings.tree(p.what())) {
                WoodenThings.Tree now2 = WoodenThings.inSack(who);
                int was = Math.max(0, now2.inPlank() - planks(p));
                if (was < WoodenThings.plankOnPrep(this.need2, false, now2.stick())) {
                    who.answer2(Lines.TOOL_SHORT_THANKS, p.offFrom());
                }

                McFriend.LOGGER.info("Боря: добыча — ты дал {} {}, досок было {}", new Object[]{p.what().getCount(), p.what().getItem(), was});
            }
        }
    }

    static boolean stoneNotGrip(BoryaEntity who, BoryaEntity.PickedUp p, List<WoodenThings.Order> need2) {
        if (WoodenThings.mines2() && WoodenThings.stone2(p.what())) {
            int was = Math.max(0, WoodenThings.stoneByHim(who) - p.what().getCount());
            return was < WoodenThings.stoneOnPrep(WoodenThings.stone(need2));
        } else {
            return false;
        }
    }

    private static int planks(BoryaEntity.PickedUp p) {
        if (WoodenThings.log(p.what())) return p.what().getCount() * 4;
        return WoodenThings.plank(p.what()) ? p.what().getCount() : 0;
    }

    final void write(CompanionTag t) {
        t.putLong("ДеревоНетДо", this.noTreeTo);
        t.putBoolean("ДеревоПросил", this.askedTree2);
        if (this.streetCraftingTable != null) {
            t.putLong("ДеревоУличныйВерстак", pack(this.streetCraftingTable));
        }

        t.putLong("КаменьНетДо", this.stoneNoTo);
        t.putBoolean("КаменьПросил", this.stoneAsked);
        if (this.ladder != null) {
            t.putLong("КаменьЛесенка", pack(this.ladder));
            t.putInt("КаменьЛесенкаКуда", directionId(this.ladderWhereTo));
            t.putInt("КаменьЛесенкаГлубже", this.ladderDeeper);
        }
    }

    final void read(CompanionTag t, long now2) {
        this.noTreeTo = t.contains("ДеревоНетДо") ? Math.min(t.getLong("ДеревоНетДо"), now2 + 12000L) : -1L;
        this.askedTree2 = t.getBoolean("ДеревоПросил");
        this.streetCraftingTable = t.contains("ДеревоУличныйВерстак") ? position(t.getLong("ДеревоУличныйВерстак")) : null;
        this.stoneNoTo = t.contains("КаменьНетДо") ? Math.min(t.getLong("КаменьНетДо"), now2 + 12000L) : -1L;
        this.stoneAsked = t.getBoolean("КаменьПросил");
        this.ladder = t.contains("КаменьЛесенка") ? position(t.getLong("КаменьЛесенка")) : null;
        this.ladderWhereTo = direction(t.getInt("КаменьЛесенкаКуда"));
        this.ladderDeeper = t.getInt("КаменьЛесенкаГлубже");
    }
}
