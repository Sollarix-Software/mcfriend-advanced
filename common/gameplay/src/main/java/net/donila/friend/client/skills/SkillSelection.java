package net.donila.friend.client.skills;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;
import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.skills.BranchPerks;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.skills.BuildingProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Language;

@ClientOnly
final class SkillSelection {
    private SkillSelection() {}

    static boolean aboveBranch(SkillHover h, double x, double y, double labelWidth, double mX, double mY) {
        int padding = h.wasAbove ? 3 : 0;
        double halfWidth = Math.max(labelWidth / 2.0 + 2.0, 10.5) + padding;
        return Math.hypot(mX - x, mY - y) <= 19 + padding
            || Math.abs(mX - x) <= halfWidth && mY >= y && mY <= y + 31 + padding;
    }

    static boolean click(SkillsScreen screen, double[] mouse, int width, int height, boolean locked,
                         SkillHub hub, ToIntFunction<String> labelWidth) {
        int bx = SkillPainting.plaqueX(width);
        int by = SkillPainting.doneY(height);
        if (mouse[0] >= bx && mouse[0] < bx + SkillPanel.PLAQUE_W && mouse[1] >= by && mouse[1] < by + SkillPanel.PLAQUE_H) {
            if (!locked) screen.finish();
            return true;
        }
        if (locked) return false;

        // A move and a click can arrive between frames. Hover belongs to the last frame.
        for (SkillHub.Place place : SkillHub.arrangement(width, height).place2()) {
            String id = place.branch().id();
            if (!hub.hit(place, mouse, labelWidth) || darker(hub.aim.get(id))) continue;
            if (OpenSkills.FIGHT.equals(id) && OpenSkills.fight()) {
                screen.openFight();
            } else if (OpenSkills.MINE.equals(id)) {
                screen.openMine();
            } else if (OpenSkills.BORYA.equals(id)) {
                screen.openBranch(Branches.BORYA);
            } else if (BuildingProgress.BRANCH.equals(id)) {
                screen.openBranch(Branches.BUILDING);
            } else if ("friend".equals(id)) {
                screen.openBranch(Branches.FRIENDSHIP);
            } else if (BranchPoints.own2(id)) {
                screen.openBranch(branchFor(place.branch()));
            } else {
                continue;
            }
            return true;
        }
        return false;
    }

    static boolean darker(SkillHover h) {
        return h.fight && h.lock != SkillHover.Lock.NO && h.broke == Long.MIN_VALUE || SkillOverview.locked(h.branch.id());
    }

    static long[] shake(Map<String, long[]> shake, SkillHover h, long now) {
        long[] tr = shake.computeIfAbsent(h.branch.id(), k -> new long[3]);
        if (now >= h.shakeTo) {
            tr[0] = tr[1] = 0L;
        } else if (now >= tr[2] || tr[2] - now > 17L) {
            tr[0] = Math.round(SkillSounds.rand(-1.0, 1.0));
            tr[1] = Math.round(SkillSounds.rand(-1.0, 1.0));
            tr[2] = now + 17L;
        }

        return tr;
    }

    private static Branches.Branch branchFor(SkillBranches.Branch in) {
        List<Branches.Node> node = new ArrayList<>();
        List<String> codes = BranchPerks.orderly(in.id());
        int st = 0;
        for (SkillBranches.Tier with : in.step()) {
            st++;
            String id = st <= codes.size() ? codes.get(st - 1) : with.icon();
            node.add(
                new Branches.Node(
                    id,
                    0,
                    st,
                    Branches.Kind.MAY,
                    SkillsScreen.tierIcon(with),
                    0.0F,
                    0.0F,
                    -11.0F,
                    13.0F,
                    List.of(),
                    true,
                    Branches.Sign.NOTHING,
                    nameStepBranch(in.id(), st),
                    descriptionStepBranch(in.id(), st)
                )
            );
        }
        return new Branches.Branch(
            in.id(),
            in.name(),
            McFriend.id("textures/gui/skills/branch_borya.png"),
            List.copyOf(node),
            List.of(in.name(), Language.tr("Ступень 1"), Language.tr("Ступень 2"), Language.tr("Ступень 3")),
            Set.of()
        );
    }

    private static String nameStepBranch(String branch, int st) {
        if (OpenSkills.GARDEN.equals(branch)) {
            if (st == 1) return "Первые грядки";
            if (st == 2) return "Умелая мотыга";
            if (st == 3) return "Проворные руки";
            if (st == 4) return "Бережливый посев";
            return "Мастер садоводства";
        }
        if (OpenSkills.HERD.equals(branch)) {
            if (st == 1) return "Добрый пастух";
            if (st == 2) return "Заботливые ножницы";
            if (st == 3) return "Полный загон";
            if (st == 4) return "Щедрый приплод";
            return "Повелитель стада";
        }
        return Language.tr("Ступень ") + st;
    }

    private static String descriptionStepBranch(String branch, int st) {
        if (OpenSkills.GARDEN.equals(branch)) {
            if (st == 1) return "Боря собирает спелый урожай, арбузы, тыквы и тростник, а также сажает семена на пашню. Радиус 6 блоков.";
            if (st == 2) return "Боря вскапывает увлажнённую землю мотыгой рядом с водой и грядками. Радиус 7 блоков, серия 5 действий.";
            if (st == 3) return "Боря быстрее работает на грядках и реже отдыхает. Радиус 8 блоков, серия 6 действий.";
            if (st == 4) return "С вероятностью 30 % Боря не тратит семя при посадке. Радиус 9 блоков, серия 7 действий.";
            return "Экономия семян растёт до 50 %, а пауза между работами минимальна. Радиус 10 блоков, серия 8 действий.";
        }
        if (OpenSkills.HERD.equals(branch)) {
            if (st == 1) return "Боря кормит животных подходящим кормом и сводит пары. Радиус 10 блоков.";
            if (st == 2) return "Боря стрижёт нестриженых овец ножницами и подбирает шерсть. Радиус 12 блоков.";
            if (st == 3) return "Боря кормит больше пар за раз и работает проворнее. Радиус 14 блоков.";
            if (st == 4) return "Ещё больше пар за заход и 35 % шанс сберечь корм. Радиус 16 блоков.";
            return "Пауза между кормлениями на 20 % короче, максимальный радиус 18 блоков.";
        }
        return Language.tr("Прокачка Бори. Уровень ") + st + ".";
    }

    static List<Point> ringShape2(int growth) {
        Circle stroke = new Circle(15.5 + growth);
        Circle edge = new Circle(18 + growth);
        List<Point> list2 = new ArrayList<>();

        for (int py = 0; py < 48; py++) {
            for (int px = 0; px < 48; px++) {
                boolean onPrepEdge = edge.onPrep(px, py);
                boolean gauge = edge.inside(px, py) && !stroke.onPrep(px, py) && !stroke.inside(px, py);
                if (onPrepEdge || gauge) {
                    double corner2 = Math.atan2(px + 0.5 - 24.0, -(py + 0.5 - 24.0));
                    if (corner2 < 0.0) {
                        corner2 += Math.PI * 2;
                    }

                    list2.add(new Point(px, py, (float)(corner2 / (Math.PI * 2)), onPrepEdge));
                }
            }
        }

        return list2;
    }

    @ClientOnly
    record Point(int x, int y, float share2, boolean edge) {
    }

    @ClientOnly
    private static final class Circle {
        private final Set<Long> onPrep = new HashSet<>();
        private final Map<Integer, int[]> row = new HashMap<>();

        Circle(double ρ) {
            int x = 0;

            while (true) {
                int y = (int)Math.round(Math.sqrt(Math.max(0.0, ρ * ρ - (x + 0.5) * (x + 0.5))) - 0.5);
                if (x > y) {
                    return;
                }

                for (int[] ab : new int[][]{{x, y}, {y, x}}) {
                    this.point(24 + ab[0], 24 + ab[1]);
                    this.point(23 - ab[0], 24 + ab[1]);
                    this.point(24 + ab[0], 23 - ab[1]);
                    this.point(23 - ab[0], 23 - ab[1]);
                }

                x++;
            }
        }

        private static long key(int x, int y) {
            return (long)x << 32 ^ y & 4294967295L;
        }

        private void point(int x, int y) {
            this.onPrep.add(key(x, y));
            int[] r = this.row.computeIfAbsent(y, k -> new int[]{x, x});
            r[0] = Math.min(r[0], x);
            r[1] = Math.max(r[1], x);
        }

        boolean onPrep(int x, int y) {
            return this.onPrep.contains(key(x, y));
        }

        boolean inside(int x, int y) {
            int[] r = this.row.get(y);
            return r != null && x > r[0] && x < r[1] && !this.onPrep(x, y);
        }
    }
}
