package net.donila.friend.client.skills;

public final class SkillTreeAcceptance {
    public static void verify() {
        if (FightTree.TREE.previous(FightTree.TREE.node("размах")) != FightTree.TREE.node("м1")
            || MineTree.TREE.previous(MineTree.TREE.node("сам")) != MineTree.TREE.node("к3")
            || FightTree.TREE.previous(FightTree.TREE.node("щит")) != null
            || MineTree.TREE.node("к1").cx() != 48.0f || FightTree.TREE.node("м1").cx() != 45.0f
            || SkillAnimation.sizeWindow(400d,0)[0] != 185d || SkillAnimation.sizeWindow(400d,3)[1] != 125d
            || SkillAnimation.shard(2,7).size() != 32)
            throw new AssertionError();
        for (SkillTree graph : new SkillTree[]{FightTree.TREE,MineTree.TREE}) {
            if (graph.links().isEmpty()) throw new AssertionError();
            for (SkillTree.Bond link : graph.links()) {
                int[] start = link.point2().get(0);
                if (start[0] != link.a().cx() || start[1] != link.a().cy())throw new AssertionError();
            }
        }
        System.out.println("CI_SKILL_TREE_OK");
    }
}
