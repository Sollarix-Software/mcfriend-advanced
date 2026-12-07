package net.donila.friend.task;

import java.util.List;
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
import net.minecraft.block.AttachedStemBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.entity.Entity;
import net.minecraft.item.HoeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.tag.FluidTags;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;

/** Уход за грядками (1.16.5): сбор урожая, арбузов/тыкв и тростника, посев и вскапывание мотыгой. */
public final class Земледелие implements Task {
    static final int RANK = 2;
    private static final double ДОСТАТЬ = 6.25;

    private static final int ДЕЛО_СОБРАТЬ = 0;
    private static final int ДЕЛО_ПЛОД = 1;
    private static final int ДЕЛО_ТРОСТНИК = 2;
    private static final int ДЕЛО_ПОСАДИТЬ = 3;
    private static final int ДЕЛО_ВСКОПАТЬ = 4;
    private static final int ДЕЛО_СЕМЕНА_СУНДУК = 5;
    private static final int ДЕЛО_МОТЫГА_СУНДУК = 6;

    private static final Predicate<ItemStack> ЭТО_СЕМЯ = s -> !s.isEmpty() && культура(s.getItem()) != null;
    private static final Predicate<ItemStack> ЭТО_МОТЫГА = s -> !s.isEmpty() && s.getItem() instanceof HoeItem;

    private BlockPos цельПоз;
    private int цельДело = -1;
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
        return this.цельПоз == null ? "" : this.цельПоз.toShortString();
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
        if (!(who.getEntityWorld() instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)who.getEntityWorld();
        boolean просят = who.просятГрядки();
        if (!просят && мир.getTime() < this.следРаз) {
            return false;
        }
        BlockPos центр = ХозяйствоСундуки.центр(who);
        if (центр == null) {
            return false;
        }

        if (!this.найтиЦель(мир, who, центр, просят)) {
            if (просят) {
                who.сбросПросьбыГрядки();
                this.сказатьНеХватает(who, мир);
            }
            return false;
        }
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.сделано = 0;
        this.ждём = 0;
        this.сказал = false;
        this.посылка.сброс();
        if (this.цельПоз != null && (this.цельДело == ДЕЛО_СЕМЕНА_СУНДУК || this.цельДело == ДЕЛО_МОТЫГА_СУНДУК)) {
            this.доСундука.начать(who, this.цельПоз);
        } else if (Remark.сказать(who, Lines.ЗЕМЛЕДЕЛИЕ, this)) {
            this.сказал = true;
        }
        McFriend.LOGGER.info("Боря: пошёл помогать на грядках (цель {}, дело {})",
            this.цельПоз == null ? "-" : this.цельПоз.toShortString(), Integer.valueOf(this.цельДело));
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.цельПоз == null || !(who.getEntityWorld() instanceof ServerWorld)) {
            this.цельПоз = null;
            return;
        }
        ServerWorld мир = (ServerWorld)who.getEntityWorld();

        if (this.цельДело == ДЕЛО_СЕМЕНА_СУНДУК || this.цельДело == ДЕЛО_МОТЫГА_СУНДУК) {
            Predicate<ItemStack> что = this.цельДело == ДЕЛО_СЕМЕНА_СУНДУК ? ЭТО_СЕМЯ : ЭТО_МОТЫГА;
            int сколько = this.цельДело == ДЕЛО_СЕМЕНА_СУНДУК ? 16 : 1;
            ДоСундука.Итог итог = this.доСундука.тик(мир, who, ящик -> ХозяйствоСундуки.взятьИзЯщика(who, ящик, что, сколько));
            if (итог == ДоСундука.Итог.ИДЁТ) {
                return;
            }
            if (итог == ДоСундука.Итог.НЕ_ДОШЁЛ) {
                this.нетСундукаДо = мир.getTime() + 400L;
            }
            this.следующаяЦель(мир, who);
            return;
        }

        BlockPos p = this.цельПоз;
        if (!this.цельАктуальна(мир, who, p, this.цельДело)) {
            this.следующаяЦель(мир, who);
            return;
        }

        Vec3d центрБлока = Vec3d.ofCenter((Vec3i)p);
        if (who.getPos().squaredDistanceTo(центрБлока) > ДОСТАТЬ) {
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

        this.выполнить(мир, who, p, this.цельДело);
        this.сделано++;
        this.наОчко++;
        if (this.наОчко >= 2) {
            this.наОчко = 0;
            BranchPoints.заработать(who, OpenSkills.САД, 1);
        }

        if (this.сделано >= this.лимитЗаРаз()) {
            this.цельПоз = null;
            return;
        }
        this.ждём = this.паузаДействия();
        this.следующаяЦель(мир, who);
    }

    @Override
    public void end(BoryaEntity who) {
        if (who.getEntityWorld() instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)who.getEntityWorld();
            this.доСундука.закрыть(мир);
            int ур = SkillTiers.ступень(OpenSkills.САД);
            long пауза = Math.max(40L, 140L - (long)ур * 20L);
            if (BranchPerks.есть(OpenSkills.САД, BranchPerks.МОТЫГА_ЖЕЛЕЗО)) {
                пауза = (long)((double)пауза * 0.8);
            }
            if (BranchPerks.есть(OpenSkills.САД, BranchPerks.МОТЫГА_МАСТЕР)) {
                пауза = (long)((double)пауза * 0.75);
            }
            if (OpenSkills.открыт(OpenSkills.БОРЯ, BoryaSkills.ГРЯДКА)) {
                пауза = (long)((double)пауза * 0.9);
            }
            this.следРаз = мир.getTime() + пауза;
        }
        who.сбросПросьбыГрядки();
        this.цельПоз = null;
        this.посылка.сброс();
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.цельПоз == null;
    }

    private void следующаяЦель(ServerWorld мир, BoryaEntity who) {
        BlockPos ц = ХозяйствоСундуки.центр(who);
        if (ц == null || !this.найтиЦель(мир, who, ц, who.просятГрядки())) {
            this.цельПоз = null;
        } else if (this.цельДело == ДЕЛО_СЕМЕНА_СУНДУК || this.цельДело == ДЕЛО_МОТЫГА_СУНДУК) {
            this.доСундука.начать(who, this.цельПоз);
        }
        this.посылка.сброс();
    }

    private boolean найтиЦель(ServerWorld мир, BoryaEntity who, BlockPos центр, boolean просят) {
        this.цельПоз = null;
        this.цельДело = -1;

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

        for (BlockPos к : BlockPos.iterate(
            центр.getX() - r, центр.getY() - 3, центр.getZ() - r,
            центр.getX() + r, центр.getY() + 4, центр.getZ() + r
        )) {
            if (!мир.isChunkLoaded(к)) {
                continue;
            }
            BlockState st = мир.getBlockState(к);
            double d = who.getPos().squaredDistanceTo(Vec3d.ofCenter((Vec3i)к));

            if (st.getBlock() instanceof FarmlandBlock) {
                BlockPos над = к.up();
                BlockState up = мир.getBlockState(над);
                if (спелыйУрожай(up) && d < дСпелое) {
                    дСпелое = d;
                    спелое = над.toImmutable();
                } else if (up.isAir() && d < дПусто) {
                    дПусто = d;
                    пусто = над.toImmutable();
                }
            } else if ((st.isOf(Blocks.MELON) || st.isOf(Blocks.PUMPKIN)) && рядомСтебель(мир, к) && d < дПлод) {
                дПлод = d;
                плод = к.toImmutable();
            } else if (st.isOf(Blocks.SUGAR_CANE) && мир.getBlockState(к.down()).isOf(Blocks.SUGAR_CANE)) {
                BlockPos верх = верхТростника(мир, к);
                double дв = who.getPos().squaredDistanceTo(Vec3d.ofCenter((Vec3i)верх));
                if (дв < дТростник) {
                    дТростник = дв;
                    тростник = верх;
                }
            } else if (можетКопать && (st.isOf(Blocks.DIRT) || st.isOf(Blocks.GRASS_BLOCK)) && мир.getBlockState(к.up()).isAir()) {
                if (увлажненоИУместно(мир, к, просят) && d < дМотыга) {
                    дМотыга = d;
                    подМотыгу = к.toImmutable();
                }
            }
        }

        if (спелое != null) {
            this.цельПоз = спелое;
            this.цельДело = ДЕЛО_СОБРАТЬ;
            return true;
        }
        if (плод != null) {
            this.цельПоз = плод;
            this.цельДело = ДЕЛО_ПЛОД;
            return true;
        }
        if (тростник != null) {
            this.цельПоз = тростник;
            this.цельДело = ДЕЛО_ТРОСТНИК;
            return true;
        }
        if (пусто != null) {
            if (естьСемена) {
                this.цельПоз = пусто;
                this.цельДело = ДЕЛО_ПОСАДИТЬ;
                return true;
            }
            if (мир.getTime() >= this.нетСундукаДо) {
                BlockPos сундук = ХозяйствоСундуки.найтиСундук(who, мир, ЭТО_СЕМЯ);
                if (сундук != null) {
                    this.цельПоз = сундук;
                    this.цельДело = ДЕЛО_СЕМЕНА_СУНДУК;
                    return true;
                }
                this.нетСундукаДо = мир.getTime() + 400L;
            }
            if (просят) {
                this.сказатьНеХватает(who, мир);
            }
        }
        if (подМотыгу != null) {
            if (естьМотыга) {
                this.цельПоз = подМотыгу;
                this.цельДело = ДЕЛО_ВСКОПАТЬ;
                return true;
            }
            if (мир.getTime() >= this.нетСундукаДо) {
                BlockPos сундук = ХозяйствоСундуки.найтиСундук(who, мир, ЭТО_МОТЫГА);
                if (сундук != null) {
                    this.цельПоз = сундук;
                    this.цельДело = ДЕЛО_МОТЫГА_СУНДУК;
                    return true;
                }
                this.нетСундукаДо = мир.getTime() + 400L;
            }
        }
        return false;
    }

    private void выполнить(ServerWorld мир, BoryaEntity who, BlockPos p, int дело) {
        BlockState st = мир.getBlockState(p);
        who.swingHand(Hand.MAIN_HAND);

        if (дело == ДЕЛО_СОБРАТЬ) {
            ItemStack инструмент = new ItemStack((ItemConvertible)Items.IRON_HOE);
            List<ItemStack> лут = Block.getDroppedStacks(st, мир, p, null, (Entity)who, инструмент);
            мир.breakBlock(p, false, (Entity)who);
            ХозяйствоСундуки.положитьДроп(who, лут);
            мир.playSound(null, p, SoundEvents.BLOCK_CROP_BREAK, SoundCategory.BLOCKS, 0.9f, 1.0f);
            мир.spawnParticles((ParticleEffect)ParticleTypes.COMPOSTER, (double)p.getX() + 0.5, (double)p.getY() + 0.3, (double)p.getZ() + 0.5, 6, 0.25, 0.2, 0.25, 0.02);
        } else if (дело == ДЕЛО_ПЛОД || дело == ДЕЛО_ТРОСТНИК) {
            List<ItemStack> лут = Block.getDroppedStacks(st, мир, p, null, (Entity)who, ItemStack.EMPTY);
            мир.breakBlock(p, false, (Entity)who);
            ХозяйствоСундуки.положитьДроп(who, лут);
            мир.spawnParticles((ParticleEffect)ParticleTypes.HAPPY_VILLAGER, (double)p.getX() + 0.5, (double)p.getY() + 0.4, (double)p.getZ() + 0.5, 5, 0.25, 0.2, 0.25, 0.02);
        } else if (дело == ДЕЛО_ПОСАДИТЬ) {
            ItemStack семя = ХозяйствоСундуки.первыйВМешке(who, ЭТО_СЕМЯ);
            if (семя.isEmpty()) {
                return;
            }
            Block б = культура(семя.getItem());
            if (б == null) {
                return;
            }
            boolean сберечь = who.getRandom().nextDouble() < this.шансСберечьСемя();
            if (!сберечь && !ХозяйствоСундуки.тратитьРасходник(who, s -> s.getItem() == семя.getItem(), 1)) {
                return;
            }
            мир.setBlockState(p, б.getDefaultState(), 3);
            мир.playSound(null, p, SoundEvents.ITEM_CROP_PLANT, SoundCategory.BLOCKS, 0.8f, 1.0f);
            мир.spawnParticles((ParticleEffect)ParticleTypes.COMPOSTER, (double)p.getX() + 0.5, (double)p.getY() + 0.2, (double)p.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.02);
        } else if (дело == ДЕЛО_ВСКОПАТЬ) {
            if (!ХозяйствоСундуки.естьВМешке(who, ЭТО_МОТЫГА)) {
                return;
            }
            мир.setBlockState(p, Blocks.FARMLAND.getDefaultState(), 3);
            ХозяйствоСундуки.износитьИнструмент(who, ЭТО_МОТЫГА);
            мир.playSound(null, p, SoundEvents.ITEM_HOE_TILL, SoundCategory.BLOCKS, 0.9f, 1.0f);
            мир.spawnParticles((ParticleEffect)ParticleTypes.COMPOSTER, (double)p.getX() + 0.5, (double)p.getY() + 1.05, (double)p.getZ() + 0.5, 5, 0.25, 0.1, 0.25, 0.02);
        }
    }

    private boolean цельАктуальна(ServerWorld мир, BoryaEntity who, BlockPos p, int дело) {
        if (!мир.isChunkLoaded(p)) {
            return false;
        }
        BlockState st = мир.getBlockState(p);
        if (дело == ДЕЛО_СОБРАТЬ) {
            return мир.getBlockState(p.down()).getBlock() instanceof FarmlandBlock && спелыйУрожай(st);
        }
        if (дело == ДЕЛО_ПЛОД) {
            return (st.isOf(Blocks.MELON) || st.isOf(Blocks.PUMPKIN)) && рядомСтебель(мир, p);
        }
        if (дело == ДЕЛО_ТРОСТНИК) {
            return st.isOf(Blocks.SUGAR_CANE) && мир.getBlockState(p.down()).isOf(Blocks.SUGAR_CANE);
        }
        if (дело == ДЕЛО_ПОСАДИТЬ) {
            return мир.getBlockState(p.down()).getBlock() instanceof FarmlandBlock
                && st.isAir()
                && ХозяйствоСундуки.естьВМешке(who, ЭТО_СЕМЯ);
        }
        if (дело == ДЕЛО_ВСКОПАТЬ) {
            return (st.isOf(Blocks.DIRT) || st.isOf(Blocks.GRASS_BLOCK))
                && мир.getBlockState(p.up()).isAir()
                && ХозяйствоСундуки.естьВМешке(who, ЭТО_МОТЫГА);
        }
        return false;
    }

    private void сказатьНеХватает(BoryaEntity who, ServerWorld мир) {
        if (мир.getTime() >= this.сказатьНетПосле && Remark.сказать(who, Lines.ЗЕМЛЕДЕЛИЕ_НЕТ, this)) {
            this.сказатьНетПосле = мир.getTime() + 1200L;
        }
    }

    private static Block культура(Item item) {
        if (item == Items.WHEAT_SEEDS) return Blocks.WHEAT;
        if (item == Items.CARROT) return Blocks.CARROTS;
        if (item == Items.POTATO) return Blocks.POTATOES;
        if (item == Items.BEETROOT_SEEDS) return Blocks.BEETROOTS;
        if (item == Items.MELON_SEEDS) return Blocks.MELON_STEM;
        if (item == Items.PUMPKIN_SEEDS) return Blocks.PUMPKIN_STEM;
        return null;
    }

    private static boolean спелыйУрожай(BlockState st) {
        if (st.getBlock() instanceof CropBlock) {
            return ((CropBlock)st.getBlock()).isMature(st);
        }
        return false;
    }

    private static boolean рядомСтебель(ServerWorld мир, BlockPos p) {
        for (Direction dir : Direction.Type.HORIZONTAL) {
            BlockState s = мир.getBlockState(p.offset(dir));
            if (s.getBlock() instanceof AttachedStemBlock) {
                return true;
            }
        }
        return false;
    }

    private static BlockPos верхТростника(ServerWorld мир, BlockPos старт) {
        BlockPos верх = старт;
        while (верх.getY() < мир.getHeight() - 1 && мир.getBlockState(верх.up()).isOf(Blocks.SUGAR_CANE)) {
            верх = верх.up();
        }
        return верх.toImmutable();
    }

    private static boolean увлажненоИУместно(ServerWorld мир, BlockPos к, boolean просят) {
        boolean вода = false;
        boolean рядомГрядка = просят;
        for (BlockPos q : BlockPos.iterate(к.getX() - 4, к.getY(), к.getZ() - 4, к.getX() + 4, к.getY() + 1, к.getZ() + 4)) {
            if (мир.isChunkLoaded(q) && мир.getFluidState(q).isIn(FluidTags.WATER)) {
                вода = true;
                break;
            }
        }
        if (!вода) {
            return false;
        }
        if (!рядомГрядка) {
            for (BlockPos q : BlockPos.iterate(к.getX() - 2, к.getY() - 1, к.getZ() - 2, к.getX() + 2, к.getY() + 1, к.getZ() + 2)) {
                if (мир.isChunkLoaded(q) && мир.getBlockState(q).getBlock() instanceof FarmlandBlock) {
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
