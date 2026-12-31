package net.donila.friend.entity;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import net.donila.friend.platform.CompanionTag;

/** A room follows a specific bed, never the transient campsite or the nearest player. */
final class PersonalRoom {
    static final long NONE = Long.MIN_VALUE;
    private static final int LIMIT = 225;
    private static final int[][] SIDES = {{0,1},{0,-1},{1,0},{-1,0}};
    private String dimension = "";
    private long bed = NONE;
    private long supplies = NONE;
    private long personal = NONE;
    // A withdrawn gift only counts once, and only if a real player took its slot.
    private long keepsakes;
    int comfort;
    private long nextCheck;
    private long nextDecor;
    private boolean decorating;

    long bed() { return bed; }

    Set<Long> guestFloor(SocialWorld w) {
        Set<Long> floor = matches(w) ? survey(w, bed) : null;
        return floor != null && !reserved(w, floor) ? floor : null;
    }

    void read(CompanionTag tag) {
        if (!tag.contains("Bed")) return;
        dimension = tag.getString("Dimension");
        bed = tag.getLong("Bed");
        personal = tag.getLong("Personal");
        keepsakes = tag.getLong("Keepsakes");
        supplies = tag.getLong("Supplies");
        comfort = SocialLife.clamp(tag.getInt("Comfort"), 0, 5);
        decorating = tag.getBoolean("Decorating");
        nextDecor = tag.getLong("NextDecor");
    }

    CompanionTag write() {
        CompanionTag tag = new CompanionTag();
        tag.putString("Dimension", dimension);
        tag.putLong("Bed", bed);
        tag.putLong("Personal", personal);
        tag.putLong("Keepsakes", keepsakes);
        tag.putLong("Supplies", supplies);
        tag.putInt("Comfort", comfort);
        tag.putBoolean("Decorating", decorating);
        tag.putLong("NextDecor", nextDecor);
        return tag;
    }

    private boolean matches(SocialWorld w) {
        return bed != NONE && dimension.equals(SocialWorld.dimension(w.who)) && bed == w.bed()
            && w.who.home().primaryHome() != null && w.loaded(bed) && w.bedroom(bed);
    }

    private boolean nearDoor(SocialWorld w, long pos) {
        for (int[] side : SIDES) if (w.door(w.offset(pos, side[0], 0, side[1]))) return true;
        return false;
    }

    /** Flood from the headboard. Doors are boundaries even when they are open. */
    private Set<Long> survey(SocialWorld w, long start) {
        Set<Long> floor = new LinkedHashSet<>();
        ArrayDeque<Long> queue = new ArrayDeque<>();
        queue.add(start);
        boolean entrance = false;
        while (!queue.isEmpty()) {
            long p = queue.removeFirst();
            if (floor.contains(p)) continue;
            if (!w.loaded(p)) return null;
            if (w.door(p)) {
                entrance = true;
                continue;
            }
            if (w.solid(w.offset(p, 0, 1, 0))) continue;
            if (!w.solid(w.offset(p, 0, -1, 0)) || floor.size() >= LIMIT) return null;
            boolean roof = false;
            for (int height = 2; height <= 8 && !roof; height++) roof = w.solid(w.offset(p, 0, height, 0));
            if (!roof) return null;
            floor.add(p);
            for (int[] side : SIDES) queue.add(w.offset(p, side[0], 0, side[1]));
        }
        if (!entrance) return null;
        for (long center : floor) {
            boolean square = true;
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
                if (!floor.contains(w.offset(center, x, 0, z))) square = false;
            if (square) return floor;
        }
        return null;
    }

    private boolean reserved(SocialWorld w, Set<Long> floor) {
        return RoomClaims.taken(w.who, floor);
    }

    private void update(BoryaEntity who) {
        RoomClaims.update(who, dimension, bed, personal, supplies);
    }

    String action(SocialWorld w, String id) {
        if (id.equals("life_room")) {
            long head = w.bed();
            if (head == NONE || w.who.home().primaryHome() == null || !w.loaded(head)
                    || !w.bedroom(head) || w.distance(head) > 100 || !w.allowed(head))
                return "Сначала укажи мою кровать дома.";
            Set<Long> cells = survey(w, head);
            if (cells == null) return "Нужна комната от 3×3 с крышей и дверью.";
            String current = SocialWorld.dimension(w.who);
            if (reserved(w, cells)) return "Здесь уже живёт мой друг.";
            if (head != bed || !dimension.equals(current)) {
                if (bed != NONE) LivingSocial.record(w.who, w.id(), "move", "");
                supplies = personal = NONE;
                keepsakes = 0;
                decorating = false;
            }
            dimension = current;
            bed = head;
            update(w.who);
            comfort = 1;
            nextCheck = 0;
            w.who.bed().assigned2(w.who, w.who.bed().where());
            LivingSocial.record(w.who, w.id(), "room", "");
            return "Это всё мне? Даже кровать моя?";
        }
        if (!matches(w)) return "Сначала укажи мою кровать дома.";
        if (id.equals("life_decor_off")) {
            decorating = false;
            return "Ладно, больше ничего не переставляю.";
        }
        long target = w.target();
        Set<Long> cells = survey(w, bed);
        if (target == NONE || cells == null || !cells.contains(target) || w.chest(target) == null
                || !cells.contains(w.other(target)) || reserved(w, cells)) return "Покажи доступный сундук в моей комнате.";
        if (id.equals("life_chest") && supplies != target && supplies != w.other(target)) {
            if (personal != target) keepsakes = 0;
            personal = target;
            update(w.who);
            return "Тут я буду хранить подарки.";
        }
        if (id.equals("life_decor") && personal != target && personal != w.other(target)) {
            supplies = target;
            update(w.who);
            decorating = true;
            nextCheck = 0;
            return "Я сам украшу комнату!";
        }
        return "Нужны два разных сундука.";
    }

    boolean storeGift(SocialWorld w) {
        if (personal == NONE || !matches(w) || w.distance(personal) > 36 || !w.loaded(personal)) return false;
        Set<Long> floor = survey(w, bed);
        if (floor == null || !floor.contains(personal) || !floor.contains(w.other(personal)) || reserved(w, floor)) return false;
        SocialWorld manager = SocialWorld.visit(w.who, SharedAccess.owner(w.who));
        if (manager.player == null || manager.chest(personal) == null) return false;
        for (int i = 0; i < manager.size(manager.chest(personal)); i++) {
            if (manager.slot(manager.chest(personal), i).isEmpty()) {
                if (!w.storeOne(manager.chest(personal), i)) return false;
                keepsakes |= 1L << i;
                return true;
            }
        }
        return false;
    }

    boolean take(long chest, int slot) {
        if (chest != personal || slot < 0 || slot >= 54 || (keepsakes & (1L << slot)) == 0) return false;
        keepsakes &= ~(1L << slot);
        return true;
    }

    static int category(String item) {
        if (item.endsWith("_carpet")) return 1;
        if (item.equals("lantern") || item.equals("soul_lantern")) return 2;
        if (item.equals("flower_pot") || item.startsWith("potted_")) return 3;
        if (item.equals("bookshelf")) return 4;
        if (item.equals("amethyst_block") || item.equals("quartz_block")) return 5;
        return 0;
    }

    void tick(BoryaEntity who, long now) {
        if (bed == NONE || now < nextCheck) return;
        nextCheck = now + 600;
        SocialWorld w = SocialWorld.visit(who, SharedAccess.owner(who));
        if (!dimension.equals(SocialWorld.dimension(who)) || !w.loaded(bed)) return;
        if (!matches(w)) {
            LivingSocial.record(who, SharedAccess.owner(who), "move", "");
            bed = personal = supplies = NONE;
            keepsakes = 0;
            decorating = false;
            update(who);
            comfort = 0;
            return;
        }
        if (w.distance(bed) > 144 || !who.byHome()) return;
        Set<Long> cells = survey(w, bed);
        if (cells == null || reserved(w, cells)) {
            comfort = 0;
            return;
        }
        Set<Integer> furniture = new HashSet<>();
        for (long pos : cells) furniture.add(category(w.block(pos)));
        furniture.remove(0);
        comfort = Math.min(5, 1 + (w.light(bed) >= 8 ? 1 : 0) + (cells.contains(personal) ? 1 : 0) + furniture.size());
        if (!decorating || !who.freeForMeeting() || now < nextDecor || !cells.contains(supplies)
                || !cells.contains(w.other(supplies)) || !w.close(16) || !w.griefing() || w.chest(supplies) == null || w.distance(supplies) > 36) return;
        nextDecor = now + 2400;
        int slot = -1;
        int preferred = who.life.story.has(SocialLife.Trait.COLLECTOR) ? 5
            : who.life.story.has(SocialLife.Trait.CURIOUS) ? 4 : 1;
        for (int i = 0; i < w.size(w.chest(supplies)); i++) {
            String id = w.itemId(w.slot(w.chest(supplies), i));
            int kind = id.startsWith("minecraft:") ? category(id.substring(10)) : 0;
            if (kind == 0 || furniture.contains(kind)) continue;
            slot = i;
            if (kind == preferred) break;
        }
        if (slot < 0) return;
        for (long pos : cells) {
            if (!w.air(pos) || !w.allowed(pos) || w.distance(pos) > 16 || nearDoor(w, pos)) continue;
            int walls = 0;
            boolean byBed = false;
            for (int[] side : SIDES) {
                long n = w.offset(pos, side[0], 0, side[1]);
                if (!cells.contains(n)) walls++;
                if (w.bedBlock(n)) byBed = true;
            }
            if (!byBed && walls >= 1 && w.place(w.chest(supplies), slot, pos)) {
                LivingSocial.tell(w, "Иди сюда, я комнату украсил!");
                break;
            }
        }
    }
}
