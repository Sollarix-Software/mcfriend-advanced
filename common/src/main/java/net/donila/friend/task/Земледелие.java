package net.donila.friend.task;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.BranchPerks;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.SkillTiers;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Уход за грядками: сбор урожая, арбузов/тыкв и тростника, посев и вскапывание мотыгой. */
public final class Земледелие implements Task {
    static final int RANK = 2;
    private static final double ДОСТАТЬ = 6.25;

    private static final Map<Item, Block> ПОСЕВ = Map.of(
        Items.WHEAT_SEEDS, Blocks.WHEAT,
        Items.CARROT, Blocks.CARROTS,
        Items.POTATO, Blocks.POTATOES,
        Items.BEETROOT_SEEDS, Blocks.BEETROOTS,
        Items.MELON_SEEDS, Blocks.MELON_STEM,
        Items.PUMPKIN_SEEDS, Blocks.PUMPKIN_STEM,
        Items.TORCHFLOWER_SEEDS, Blocks.TORCHFLOWER_CROP,
        Items.PITCHER_POD, Blocks.PITCHER_CROP
    );

    private static final Predicate<ItemStack> ЭТО_СЕМЯ = s -> !s.isEmpty() && ПОСЕВ.containsKey(s.getItem());
    private static final Predicate<ItemStack> ЭТО_МОТЫГА = s -> !s.isEmpty() && s.getItem() instanceof HoeItem;

    private enum Дело {
        СОБРАТЬ,
        ПЛОД,
        ТРОСТНИК,
        ПОСАДИТЬ,
        ВСКОПАТЬ,
        СЕМЕНА_ИЗ_СУНДУКА,
        МОТЫГА_ИЗ_СУНДУКА
    }

    private record Цель(BlockPos где, Дело дело) {
    }

    private Цель цель;
    private int ждём;
    private int сделано;
    private int наОчко;
    private long следРаз;
    private long нетСундукаДо;
    private long сказатьНетПосле;
    private boolean сказал;
    private final Посылка посылка = new Посылка();
    private final ДоСундука доСундука = new ДоСундука();

    @Override
    public String name() {
        return "помогает на грядках";
    }

    @Override
    public String doing() {
        return this.цель == null ? "" : this.цель.где().toShortString();
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!OpenSkills.садовничество() || !ХозяйствоСундуки.можноРаботать(who)) {
            return false;
        }
        if (!(who.level() instanceof ServerLevel мир)) {
            return false;
        }
        boolean просят = who.просятГрядки();
        if (!просят && мир.getGameTime() < this.следРаз) {
            return false;
        }
        BlockPos центр = ХозяйствоСундуки.центр(who);
        if (центр == null) {
            return false;
        }

        Цель найденная = this.найтиЦель(мир, who, центр, просят);
        if (найденная == null) {
            if (просят) {
                who.сбросПросьбыГрядки();
                this.сказатьНеХватает(who, мир);
            }
            return false;
        }
        this.цель = найденная;
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.сделано = 0;
        this.ждём = 0;
        this.сказал = false;
        this.посылка.сброс();
        if (this.цель != null && (this.цель.дело() == Дело.СЕМЕНА_ИЗ_СУНДУКА || this.цель.дело() == Дело.МОТЫГА_ИЗ_СУНДУКА)) {
            this.доСундука.начать(who, this.цель.где());
        } else if (Remark.сказать(who, Lines.ЗЕМЛЕДЕЛИЕ, this)) {
            this.сказал = true;
        }
        McFriend.LOGGER.info("Боря: пошёл помогать на грядках (цель {}, дело {})",
            this.цель == null ? "-" : this.цель.где().toShortString(),
            this.цель == null ? "-" : this.цель.дело());
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.цель == null || !(who.level() instanceof ServerLevel мир)) {
            return;
        }

        if (this.цель.дело() == Дело.СЕМЕНА_ИЗ_СУНДУКА || this.цель.дело() == Дело.МОТЫГА_ИЗ_СУНДУКА) {
            Predicate<ItemStack> что = this.цель.дело() == Дело.СЕМЕНА_ИЗ_СУНДУКА ? ЭТО_СЕМЯ : ЭТО_МОТЫГА;
            int сколько = this.цель.дело() == Дело.СЕМЕНА_ИЗ_СУНДУКА ? 16 : 1;
            ДоСундука.Итог итог = this.доСундука.тик(мир, who, ящик -> ХозяйствоСундуки.взятьИзЯщика(who, ящик, что, сколько));
            if (итог == ДоСундука.Итог.ИДЁТ) {
                return;
            }
            if (итог == ДоСундука.Итог.НЕ_ДОШЁЛ) {
                this.нетСундукаДо = мир.getGameTime() + 400L;
            }
            this.следующаяЦель(мир, who);
            return;
        }

        BlockPos p = this.цель.где();
        if (!this.цельАктуальна(мир, who, this.цель)) {
            this.следующаяЦель(мир, who);
            return;
        }

        Vec3 центрБлока = Vec3.atCenterOf(p);
        if (who.distanceToSqr(центрБлока) > ДОСТАТЬ) {
            this.посылка.к(who, p, центрБлока, 1.5);
            return;
        }

        who.stop();
        Gaze.глазами(who, центрБлока);
        if (!this.сказал && Remark.сказать(who, Lines.ЗЕМЛЕДЕЛИЕ, this)) {
            this.сказал = true;
        }

        if (this.ждём > 0) {
            this.ждём--;
            return;
        }

        this.выполнить(мир, who, this.цель);
        this.сделано++;
        this.наОчко++;
        if (this.наОчко >= 2) {
            this.наОчко = 0;
            BranchPoints.заработать(who, OpenSkills.САД, 1);
        }

        if (this.сделано >= this.лимитЗаРаз()) {
            this.цель = null;
            return;
        }
        this.ждём = this.паузаДействия();
        this.следующаяЦель(мир, who);
    }

    @Override
    public void end(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир) {
            this.доСундука.закрыть(мир);
            int ур = SkillTiers.ступень(OpenSkills.САД);
            long пауза = Math.max(40L, 140L - ур * 20L);
            if (BranchPerks.есть(OpenSkills.САД, BranchPerks.МОТЫГА_ЖЕЛЕЗО)) {
                пауза = (long)(пауза * 0.8);
            }
            if (BranchPerks.есть(OpenSkills.САД, BranchPerks.МОТЫГА_МАСТЕР)) {
                пауза = (long)(пауза * 0.75);
            }
            if (OpenSkills.открыт(OpenSkills.БОРЯ, BoryaSkills.ГРЯДКА)) {
                пауза = (long)(пауза * 0.9);
            }
            this.следРаз = мир.getGameTime() + пауза;
        }
        who.сбросПросьбыГрядки();
        this.цель = null;
        this.посылка.сброс();
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.цель == null;
    }

    private void следующаяЦель(ServerLevel мир, BoryaEntity who) {
        BlockPos ц = ХозяйствоСундуки.центр(who);
        this.цель = ц == null ? null : this.найтиЦель(мир, who, ц, who.просятГрядки());
        if (this.цель != null && (this.цель.дело() == Дело.СЕМЕНА_ИЗ_СУНДУКА || this.цель.дело() == Дело.МОТЫГА_ИЗ_СУНДУКА)) {
            this.доСундука.начать(who, this.цель.где());
        }
        this.посылка.сброс();
    }

    private Цель найтиЦель(ServerLevel мир, BoryaEntity who, BlockPos центр, boolean просят) {
        int r = 5 + SkillTiers.ступень(OpenSkills.САД);
        boolean естьСемена = ХозяйствоСундуки.естьВМешке(who, ЭТО_СЕМЯ);
        boolean можетКопать = BranchPerks.есть(OpenSkills.САД, BranchPerks.МОТЫГА_КАМЕНЬ);
        boolean естьМотыга = можетКопать && ХозяйствоСундуки.естьВМешке(who, ЭТО_МОТЫГА);

        BlockPos спелое = null;
        BlockPos плод = null;
        BlockPos тростник = null;
        BlockPos пусто = null;
        BlockPos подМотыгу = null;

        double дСпелое = Double.MAX_VALUE;
        double дПлод = Double.MAX_VALUE;
        double дТростник = Double.MAX_VALUE;
        double дПусто = Double.MAX_VALUE;
        double дМотыга = Double.MAX_VALUE;

        for (BlockPos к : BlockPos.betweenClosed(
            центр.getX() - r, центр.getY() - 3, центр.getZ() - r,
            центр.getX() + r, центр.getY() + 4, центр.getZ() + r
        )) {
            if (!мир.isLoaded(к)) {
                continue;
            }
            BlockState st = мир.getBlockState(к);
            double d = who.distanceToSqr(Vec3.atCenterOf(к));

            if (st.is(Blocks.FARMLAND)) {
                BlockPos над = к.above();
                BlockState up = мир.getBlockState(над);
                if (спелыйУрожай(up) && d < дСпелое) {
                    дСпелое = d;
                    спелое = над.immutable();
                } else if (up.isAir() && d < дПусто) {
                    дПусто = d;
                    пусто = над.immutable();
                }
            } else if ((st.is(Blocks.MELON) || st.is(Blocks.PUMPKIN)) && рядомСтебель(мир, к) && d < дПлод) {
                дПлод = d;
                плод = к.immutable();
            } else if (st.is(Blocks.SUGAR_CANE) && мир.getBlockState(к.below()).is(Blocks.SUGAR_CANE)) {
                BlockPos верх = верхТростника(мир, к);
                double дв = who.distanceToSqr(Vec3.atCenterOf(верх));
                if (дв < дТростник) {
                    дТростник = дв;
                    тростник = верх;
                }
            } else if (можетКопать && (st.is(Blocks.DIRT) || st.is(Blocks.GRASS_BLOCK)) && мир.getBlockState(к.above()).isAir()) {
                if (увлажненоИУместно(мир, к, просят) && d < дМотыга) {
                    дМотыга = d;
                    подМотыгу = к.immutable();
                }
            }
        }

        if (спелое != null) {
            return new Цель(спелое, Дело.СОБРАТЬ);
        }
        if (плод != null) {
            return new Цель(плод, Дело.ПЛОД);
        }
        if (тростник != null) {
            return new Цель(тростник, Дело.ТРОСТНИК);
        }
        if (пусто != null) {
            if (естьСемена) {
                return new Цель(пусто, Дело.ПОСАДИТЬ);
            }
            if (мир.getGameTime() >= this.нетСундукаДо) {
                BlockPos сундук = ХозяйствоСундуки.найтиСундук(who, мир, ЭТО_СЕМЯ);
                if (сундук != null) {
                    return new Цель(сундук, Дело.СЕМЕНА_ИЗ_СУНДУКА);
                }
                this.нетСундукаДо = мир.getGameTime() + 400L;
            }
            if (просят) {
                this.сказатьНеХватает(who, мир);
            }
        }
        if (подМотыгу != null) {
            if (естьМотыга) {
                return new Цель(подМотыгу, Дело.ВСКОПАТЬ);
            }
            if (мир.getGameTime() >= this.нетСундукаДо) {
                BlockPos сундук = ХозяйствоСундуки.найтиСундук(who, мир, ЭТО_МОТЫГА);
                if (сундук != null) {
                    return new Цель(сундук, Дело.МОТЫГА_ИЗ_СУНДУКА);
                }
                this.нетСундукаДо = мир.getGameTime() + 400L;
            }
        }
        return null;
    }

    private void выполнить(ServerLevel мир, BoryaEntity who, Цель ц) {
        BlockPos p = ц.где();
        BlockState st = мир.getBlockState(p);
        who.swing(InteractionHand.MAIN_HAND);

        switch (ц.дело()) {
            case СОБРАТЬ -> {
                ItemStack инструмент = new ItemStack(Items.IRON_HOE);
                List<ItemStack> лут = Block.getDrops(st, мир, p, null, who, инструмент);
                мир.destroyBlock(p, false, who);
                ХозяйствоСундуки.положитьДроп(who, лут);
                мир.playSound(null, p, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 0.9F, 1.0F);
                мир.sendParticles(ParticleTypes.COMPOSTER, p.getX() + 0.5, p.getY() + 0.3, p.getZ() + 0.5, 6, 0.25, 0.2, 0.25, 0.02);
            }
            case ПЛОД, ТРОСТНИК -> {
                List<ItemStack> лут = Block.getDrops(st, мир, p, null, who, ItemStack.EMPTY);
                мир.destroyBlock(p, false, who);
                ХозяйствоСундуки.положитьДроп(who, лут);
                мир.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + 0.5, p.getY() + 0.4, p.getZ() + 0.5, 5, 0.25, 0.2, 0.25, 0.02);
            }
            case ПОСАДИТЬ -> {
                ItemStack семя = ХозяйствоСундуки.первыйВМешке(who, ЭТО_СЕМЯ);
                if (семя.isEmpty()) {
                    return;
                }
                Block культура = ПОСЕВ.get(семя.getItem());
                if (культура == null) {
                    return;
                }
                boolean сберечь = who.getRandom().nextDouble() < this.шансСберечьСемя();
                if (!сберечь && !ХозяйствоСундуки.тратитьРасходник(who, s -> s.is(семя.getItem()), 1)) {
                    return;
                }
                мир.setBlock(p, культура.defaultBlockState(), 3);
                мир.playSound(null, p, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.8F, 1.0F);
                мир.sendParticles(ParticleTypes.COMPOSTER, p.getX() + 0.5, p.getY() + 0.2, p.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.02);
            }
            case ВСКОПАТЬ -> {
                if (!ХозяйствоСундуки.естьВМешке(who, ЭТО_МОТЫГА)) {
                    return;
                }
                мир.setBlock(p, Blocks.FARMLAND.defaultBlockState(), 3);
                ХозяйствоСундуки.износитьИнструмент(who, ЭТО_МОТЫГА);
                мир.playSound(null, p, SoundEvents.HOE_TILL, SoundSource.BLOCKS, 0.9F, 1.0F);
                мир.sendParticles(ParticleTypes.COMPOSTER, p.getX() + 0.5, p.getY() + 1.05, p.getZ() + 0.5, 5, 0.25, 0.1, 0.25, 0.02);
            }
            default -> {}
        }
    }

    private boolean цельАктуальна(ServerLevel мир, BoryaEntity who, Цель ц) {
        BlockPos p = ц.где();
        if (!мир.isLoaded(p)) {
            return false;
        }
        BlockState st = мир.getBlockState(p);
        return switch (ц.дело()) {
            case СОБРАТЬ -> мир.getBlockState(p.below()).is(Blocks.FARMLAND) && спелыйУрожай(st);
            case ПЛОД -> (st.is(Blocks.MELON) || st.is(Blocks.PUMPKIN)) && рядомСтебель(мир, p);
            case ТРОСТНИК -> st.is(Blocks.SUGAR_CANE) && мир.getBlockState(p.below()).is(Blocks.SUGAR_CANE);
            case ПОСАДИТЬ -> мир.getBlockState(p.below()).is(Blocks.FARMLAND)
                && st.isAir()
                && ХозяйствоСундуки.естьВМешке(who, ЭТО_СЕМЯ);
            case ВСКОПАТЬ -> (st.is(Blocks.DIRT) || st.is(Blocks.GRASS_BLOCK))
                && мир.getBlockState(p.above()).isAir()
                && ХозяйствоСундуки.естьВМешке(who, ЭТО_МОТЫГА);
            default -> false;
        };
    }

    private void сказатьНеХватает(BoryaEntity who, ServerLevel мир) {
        if (мир.getGameTime() >= this.сказатьНетПосле && Remark.сказать(who, Lines.ЗЕМЛЕДЕЛИЕ_НЕТ, this)) {
            this.сказатьНетПосле = мир.getGameTime() + 1200L;
        }
    }

    private static boolean спелыйУрожай(BlockState st) {
        if (st.getBlock() instanceof CropBlock crop) {
            return crop.isMaxAge(st);
        }
        return st.is(Blocks.PITCHER_CROP) && st.getValue(PitcherCropBlock.AGE) >= 4;
    }

    private static boolean рядомСтебель(ServerLevel мир, BlockPos p) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockState s = мир.getBlockState(p.relative(dir));
            if (s.getBlock() instanceof AttachedStemBlock) {
                return true;
            }
        }
        return false;
    }

    private static BlockPos верхТростника(ServerLevel мир, BlockPos старт) {
        BlockPos верх = старт;
        while (верх.getY() < мир.getMaxBuildHeight() - 1 && мир.getBlockState(верх.above()).is(Blocks.SUGAR_CANE)) {
            верх = верх.above();
        }
        return верх.immutable();
    }

    private static boolean увлажненоИУместно(ServerLevel мир, BlockPos к, boolean просят) {
        boolean вода = false;
        boolean рядомГрядка = просят;
        for (BlockPos q : BlockPos.betweenClosed(к.getX() - 4, к.getY(), к.getZ() - 4, к.getX() + 4, к.getY() + 1, к.getZ() + 4)) {
            if (мир.isLoaded(q) && мир.getFluidState(q).is(FluidTags.WATER)) {
                вода = true;
                break;
            }
        }
        if (!вода) {
            return false;
        }
        if (!рядомГрядка) {
            for (BlockPos q : BlockPos.betweenClosed(к.getX() - 2, к.getY() - 1, к.getZ() - 2, к.getX() + 2, к.getY() + 1, к.getZ() + 2)) {
                if (мир.isLoaded(q) && мир.getBlockState(q).is(Blocks.FARMLAND)) {
                    рядомГрядка = true;
                    break;
                }
            }
        }
        return рядомГрядка;
    }

    private int лимитЗаРаз() {
        return 3 + SkillTiers.ступень(OpenSkills.САД);
    }

    private int паузаДействия() {
        if (BranchPerks.есть(OpenSkills.САД, BranchPerks.МОТЫГА_МАСТЕР)) {
            return 2;
        }
        if (BranchPerks.есть(OpenSkills.САД, BranchPerks.МОТЫГА_ЖЕЛЕЗО)) {
            return 4;
        }
        return 6;
    }

    private double шансСберечьСемя() {
        if (BranchPerks.есть(OpenSkills.САД, BranchPerks.МОТЫГА_МАСТЕР)) {
            return 0.50;
        }
        if (BranchPerks.есть(OpenSkills.САД, BranchPerks.МОТЫГА_АЛМАЗ)) {
            return 0.30;
        }
        return 0.0;
    }
}
