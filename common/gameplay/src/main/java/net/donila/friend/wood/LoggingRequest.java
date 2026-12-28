package net.donila.friend.wood;

import net.donila.friend.platform.CompanionTag;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public abstract class LoggingRequest<P, V> {
    public UUID whose;
    public P fromWhere;
    public int howMany;
    public int chopped;
    public Step step2 = Step.AXE;
    public P tree;
    public final LongArrayList logTree = new LongArrayList();
    public boolean treeGiant;
    public boolean treeYour;
    public boolean mayYour;
    public boolean hand;
    public boolean askedAxe;
    public long waitTo = -1L;
    public boolean behindMe;
    public boolean far;
    public String throwName = "";
    public final LongOpenHashSet cannot = new LongOpenHashSet();
    public final List<P> pillar2 = new ArrayList<>();
    public final List<P> bridge = new ArrayList<>();
    public final List<P> pit = new ArrayList<>();
    public P chest;
    public int inChest;
    public boolean alreadySay;
    public int choice;
    public String question = "";
    public String answer = "";
    public boolean help;
    public boolean takeNearby;
    public boolean farWillSay;
    public boolean leave2;
    public boolean byRun;
    public boolean otherWillSay;
    public boolean sleep;
    public long waitDescentTo = -1L;
    public boolean waitDescent;
    public long notEarly = -1L;
    public boolean pillarTowardYou;
    public boolean pastYouDat;
    public boolean oneself;
    public int cube;
    public static final int ASKED = 1;
    public static final int SELF = 2;
    public boolean makesAxe;
    public int youDat = -1;
    public int oneselfMust;
    public int own;
    public int ownStick;
    public boolean shiftN;
    public int changesWas = -1;
    public V goFromWhere;
    public static final String AXE = "топор";
    public static final String YOUR = "твоё";
    public static final String CHEST = "сундук";
    public static final String HAND2 = "руками";
    public static final String MAY = "можно";
    public static final String CANNOT = "нельзя";
    public static final String GIVING = "отдай";
    public static final String LET = "пусть";

    public boolean go2() {
        return this.step2 != Step.REPORT && this.step2 != Step.AT_MET && this.step2 != Step.PLACE;
    }

    abstract P unpack(long pos);

    final void readPositions(long[] denied, long[] bridgeBlocks, long[] pillars, long[] holes, long[] logs) {
        for (long pos : denied) cannot.add(pos);
        for (long pos : bridgeBlocks) bridge.add(unpack(pos));
        for (long pos : pillars) pillar2.add(unpack(pos));
        for (long pos : holes) pit.add(unpack(pos));
        for (long pos : logs) logTree.add(pos);
    }

    abstract long pack(P pos);
    abstract String savedStep();

    final void write(CompanionTag t) {
        t.putInt("want", this.howMany);
        t.putInt("have", this.chopped);
        t.putString("step", savedStep());
        if (this.tree != null) {
            t.putLong("tree", pack(this.tree));
        }

        t.putBoolean("yours", this.mayYour);
        t.putBoolean("hands", this.hand);
        t.putBoolean("asked", this.askedAxe);
        t.putLong("until", this.waitTo);
        t.putBoolean("follow", this.behindMe);
        t.putBoolean("far", this.far);
        t.putString("quit", this.throwName);
        if (this.chest != null) {
            t.putLong("chest", pack(this.chest));
            t.putInt("inChest", this.inChest);
        }

        t.putBoolean("already", this.alreadySay);
        t.putInt("chosen", this.choice);
        t.putString("question", this.question);
        t.putString("answer", this.answer);
        t.putBoolean("slept", this.sleep);
        t.putBoolean("help", this.help);
        t.putBoolean("treeGiant", this.treeGiant);
        t.putBoolean("treeYours", this.treeYour);
        t.putBoolean("helpStarted", this.takeNearby);
        t.putBoolean("helpFarSaid", this.farWillSay);
        t.putBoolean("helpYouLeft", this.leave2);
        t.putBoolean("helpYouRan", this.byRun);
        t.putLong("waitDown", this.waitDescentTo);
        t.putBoolean("waitedDown", this.waitDescent);
        t.putLong("notBefore", this.notEarly);
        t.putBoolean("pillarToYou", this.pillarTowardYou);
        t.putBoolean("pastYou", this.pastYouDat);
        t.putBoolean("self", this.oneself);
        t.putInt("die", this.cube);
        t.putBoolean("makeAxe", this.makesAxe);
        t.putInt("yourShare", this.youDat);
        t.putInt("selfNeed", this.oneselfMust);
        t.putInt("ownLogs", this.own);
        t.putInt("ownSticks", this.ownStick);
    }

    final void read(CompanionTag t) {
        this.howMany = t.getInt("want");
        this.chopped = t.getInt("have");

        try {
            this.step2 = Step.fromSavedName(t.getString("step"));
        } catch (IllegalArgumentException trouble) {
            this.step2 = Step.SEARCH;
        }

        this.mayYour = t.getBoolean("yours");
        this.hand = t.getBoolean("hands");
        this.askedAxe = t.getBoolean("asked");
        this.waitTo = t.getLong("until");
        this.behindMe = t.getBoolean("follow");
        this.far = t.getBoolean("far");
        this.throwName = t.getString("quit");

        this.alreadySay = t.getBoolean("already");
        this.choice = t.getInt("chosen");
        this.question = t.getString("question");
        this.answer = t.getString("answer");
        this.sleep = t.getBoolean("slept");
        this.help = t.getBoolean("help");

        this.treeGiant = t.getBoolean("treeGiant");
        this.treeYour = t.getBoolean("treeYours");
        this.takeNearby = t.getBoolean("helpStarted");
        this.farWillSay = t.getBoolean("helpFarSaid");
        this.leave2 = t.getBoolean("helpYouLeft");
        this.byRun = t.getBoolean("helpYouRan");
        this.waitDescentTo = t.contains("waitDown") ? t.getLong("waitDown") : -1L;
        this.waitDescent = t.getBoolean("waitedDown");
        this.notEarly = t.contains("notBefore") ? t.getLong("notBefore") : -1L;
        this.pillarTowardYou = t.getBoolean("pillarToYou");
        this.pastYouDat = t.getBoolean("pastYou");
        this.oneself = t.getBoolean("self");
        this.cube = t.getInt("die");
        this.makesAxe = t.getBoolean("makeAxe");
        this.youDat = t.contains("yourShare") ? t.getInt("yourShare") : -1;
        this.oneselfMust = t.getInt("selfNeed");
        this.own = t.getInt("ownLogs");
        this.ownStick = t.getInt("ownSticks");
    }

    public enum Step {
        AXE("ТОПОР"),
        SEARCH("ИСКАТЬ"),
        ASKED_QUESTION("СПРОСИТЬ"),
        GO("ИДТИ"),
        CHOPPED_WOOD("РУБИТЬ"),
        DESCENT("СПУСК"),
        FROM_GIVE("ОТДАТЬ"),
        CHEST("СУНДУК"),
        HID("ПРЯТАТЬСЯ"),
        REPORT("ДОЛОЖИТЬ"),
        AT_MET("ПРИ_ВСТРЕЧЕ"),
        PLACE("МЕСТО"),
        WAIT("ЖДАТЬ"),
        CRAFT("КРАФТ");

        public final String savedName;

        Step(String savedName) {
            this.savedName = savedName;
        }

        public static Step fromSavedName(String name) {
            for (Step value : values()) {
                if (value.savedName.equals(name)) {
                    return value;
                }
            }
            return valueOf(name);
        }
    }
}
