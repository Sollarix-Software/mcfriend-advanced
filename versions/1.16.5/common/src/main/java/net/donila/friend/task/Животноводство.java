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
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ShearsItem;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/** Разведение животных кормом и стрижка овец ножницами (1.16.5). */
public final class Животноводство implements Task {
    static final int RANK = 2;
    private static final double ДОСТАТЬ = 7.84;
    private static final Predicate<ItemStack> ЭТО_НОЖНИЦЫ = s -> !s.isEmpty() && s.getItem() instanceof ShearsItem;

    private static final int РЕЖИМ_КОРМИТЬ = 0;
    private static final int РЕЖИМ_СТРИЧЬ = 1;
    private static final int РЕЖИМ_КОРМ_СУНДУК = 2;
    private static final int РЕЖИМ_НОЖНИЦЫ_СУНДУК = 3;

    private int режим = -1;
    private AnimalEntity первый;
    private AnimalEntity второй;
    private SheepEntity овца;
    private boolean покормилПервого;
    private int парГотово;
    private int наОчко;
    private long следРаз;
    private long нетСундукаДо;
    private long сказатьНетПосле;
    private boolean сказал;
    private BlockPos сундук;
    private AnimalEntity дляКорма;
    private final Посылка посылка = new Посылка();
    private final ДоСундука доСундука = new ДоСундука();

    @Override
    public String name() {
        return "помогает разводить зверей";
    }

    @Override
    public String doing() {
        if (this.режим == РЕЖИМ_СТРИЧЬ && this.овца != null) {
            return this.овца.getName().getString();
        }
        return this.первый == null ? "" : this.первый.getName().getString();
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!OpenSkills.животноводство() || !ХозяйствоСундуки.можноРаботать(who)) {
            return false;
        }
        if (!(who.getEntityWorld() instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)who.getEntityWorld();
        boolean просят = who.просятЗверей();
        if (!просят && мир.getTime() < this.следРаз) {
            return false;
        }
        BlockPos центр = ХозяйствоСундуки.центр(who);
        if (центр == null) {
            return false;
        }

        if (!this.найтиРаботу(мир, who, центр)) {
            if (просят) {
                who.сбросПросьбыЗверей();
                this.сказатьНеХватает(who, мир);
            }
            return false;
        }
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.парГотово = 0;
        this.покормилПервого = false;
        this.сказал = false;
        this.посылка.сброс();
        if (this.режим == РЕЖИМ_КОРМ_СУНДУК || this.режим == РЕЖИМ_НОЖНИЦЫ_СУНДУК) {
            this.доСундука.начать(who, this.сундук);
        } else if (Remark.сказать(who, Lines.ЖИВОТНОВОДСТВО, this)) {
            this.сказал = true;
        }
        McFriend.LOGGER.info("Боря: занялся животными (режим {})", Integer.valueOf(this.режим));
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!(who.getEntityWorld() instanceof ServerWorld) || this.режим < 0) {
            this.очистить();
            return;
        }
        ServerWorld мир = (ServerWorld)who.getEntityWorld();

        if (this.режим == РЕЖИМ_КОРМ_СУНДУК || this.режим == РЕЖИМ_НОЖНИЦЫ_СУНДУК) {
            Predicate<ItemStack> фильтр = this.режим == РЕЖИМ_НОЖНИЦЫ_СУНДУК
                ? ЭТО_НОЖНИЦЫ
                : кормДля(this.дляКорма);
            int сколько = this.режим == РЕЖИМ_НОЖНИЦЫ_СУНДУК ? 1 : 8;
            ДоСундука.Итог итог = this.доСундука.тик(мир, who, ящик -> ХозяйствоСундуки.взятьИзЯщика(who, ящик, фильтр, сколько));
            if (итог == ДоСундука.Итог.ИДЁТ) {
                return;
            }
            if (итог == ДоСундука.Итог.НЕ_ДОШЁЛ) {
                this.нетСундукаДо = мир.getTime() + 400L;
            }
            this.следующееДело(мир, who);
            return;
        }

        if (this.режим == РЕЖИМ_СТРИЧЬ) {
            this.тикСтрижки(мир, who);
            return;
        }

        this.тикКормления(мир, who);
    }

    @Override
    public void end(BoryaEntity who) {
        if (who.getEntityWorld() instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)who.getEntityWorld();
            this.доСундука.закрыть(мир);
            int ур = SkillTiers.ступень(OpenSkills.СТАДО);
            long пауза = Math.max(80L, 240L - (long)ур * 30L);
            if (BranchPerks.есть(OpenSkills.СТАДО, BranchPerks.ЯБЛОКО)) {
                пауза = (long)((double)пауза * 0.8);
            }
            if (OpenSkills.открыт(OpenSkills.БОРЯ, BoryaSkills.ЗВЕРИ)) {
                пауза = (long)((double)пауза * 0.9);
            }
            this.следРаз = мир.getTime() + пауза;
        }
        who.сбросПросьбыЗверей();
        this.очистить();
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.режим < 0;
    }

    private void тикКормления(ServerWorld мир, BoryaEntity who) {
        AnimalEntity цель = this.покормилПервого ? this.второй : this.первый;
        if (цель == null || !готовКРазведению(цель)) {
            this.следующееДело(мир, who);
            return;
        }
        if (who.squaredDistanceTo((Entity)цель) > ДОСТАТЬ) {
            this.посылка.к(who, цель.getBlockPos(), цель.getPos(), 1.5);
            return;
        }

        who.stop();
        Gaze.глазами(who, цель.getCameraPosVec(1.0f));
        if (!this.сказал && Remark.сказать(who, Lines.ЖИВОТНОВОДСТВО, this)) {
            this.сказал = true;
        }

        Predicate<ItemStack> корм = кормДля(цель);
        boolean сберечь = BranchPerks.есть(OpenSkills.СТАДО, BranchPerks.ЗОЛОТАЯ_МОРКОВЬ) && who.getRandom().nextDouble() < 0.35;
        if (!ХозяйствоСундуки.естьВМешке(who, корм)) {
            this.следующееДело(мир, who);
            return;
        }
        if (!сберечь && !ХозяйствоСундуки.тратитьРасходник(who, корм, 1)) {
            this.следующееДело(мир, who);
            return;
        }

        who.swingHand(Hand.MAIN_HAND);
        PlayerEntity хозяин = ХозяйствоСундуки.игрокРядом(who, 32.0);
        цель.lovePlayer(хозяин);
        мир.playSound(null, цель.getBlockPos(), SoundEvents.ENTITY_GENERIC_EAT, SoundCategory.NEUTRAL, 0.8f, 1.0f);
        мир.spawnParticles((ParticleEffect)ParticleTypes.HEART, цель.getX(), цель.getY() + (double)цель.getHeight() * 0.8, цель.getZ(), 6, 0.35, 0.25, 0.35, 0.02);

        if (!this.покормилПервого) {
            this.покормилПервого = true;
            this.посылка.сброс();
            return;
        }

        this.парГотово++;
        this.засчитатьОчко(who);
        if (this.парГотово >= this.лимитПар()) {
            this.очистить();
            return;
        }
        this.следующееДело(мир, who);
    }

    private void тикСтрижки(ServerWorld мир, BoryaEntity who) {
        if (this.овца == null || !this.овца.isAlive() || !this.овца.isShearable() || !ХозяйствоСундуки.естьВМешке(who, ЭТО_НОЖНИЦЫ)) {
            this.следующееДело(мир, who);
            return;
        }
        if (who.squaredDistanceTo((Entity)this.овца) > ДОСТАТЬ) {
            this.посылка.к(who, this.овца.getBlockPos(), this.овца.getPos(), 1.5);
            return;
        }

        who.stop();
        Gaze.глазами(who, this.овца.getCameraPosVec(1.0f));
        if (!this.сказал && Remark.сказать(who, Lines.ЖИВОТНОВОДСТВО, this)) {
            this.сказал = true;
        }

        who.swingHand(Hand.MAIN_HAND);
        this.овца.sheared(SoundCategory.NEUTRAL);
        ХозяйствоСундуки.износитьИнструмент(who, ЭТО_НОЖНИЦЫ);
        мир.spawnParticles((ParticleEffect)ParticleTypes.HAPPY_VILLAGER, this.овца.getX(), this.овца.getY() + 0.7, this.овца.getZ(), 5, 0.3, 0.2, 0.3, 0.02);

        Box рядом = this.овца.getBoundingBox().expand(2.0);
        for (ItemEntity drop : мир.getEntitiesByClass(ItemEntity.class, рядом, ItemEntity::isAlive)) {
            ItemStack st = drop.getStack().copy();
            drop.remove();
            ХозяйствоСундуки.положитьВещь(who, st);
        }

        this.парГотово++;
        this.засчитатьОчко(who);
        if (this.парГотово >= this.лимитПар()) {
            this.очистить();
            return;
        }
        this.следующееДело(мир, who);
    }

    private void засчитатьОчко(BoryaEntity who) {
        this.наОчко++;
        if (this.наОчко >= 2) {
            this.наОчко = 0;
            BranchPoints.заработать(who, OpenSkills.СТАДО, 1);
        }
    }

    private void следующееДело(ServerWorld мир, BoryaEntity who) {
        BlockPos ц = ХозяйствоСундуки.центр(who);
        if (ц == null || !this.найтиРаботу(мир, who, ц)) {
            this.очистить();
            return;
        }
        this.покормилПервого = false;
        this.посылка.сброс();
        if (this.режим == РЕЖИМ_КОРМ_СУНДУК || this.режим == РЕЖИМ_НОЖНИЦЫ_СУНДУК) {
            this.доСундука.начать(who, this.сундук);
        }
    }

    private boolean найтиРаботу(ServerWorld мир, BoryaEntity who, BlockPos центр) {
        this.режим = -1;
        this.первый = null;
        this.второй = null;
        this.овца = null;
        this.сундук = null;
        this.дляКорма = null;

        double r = 8.0 + 2.0 * (double)SkillTiers.ступень(OpenSkills.СТАДО);
        Box зона = new Box(центр).expand(r, 4.0, r);
        List<AnimalEntity> звери = мир.getEntitiesByClass(AnimalEntity.class, зона, Животноводство::готовКРазведению);

        AnimalEntity кандидатБезКорма = null;
        for (int i = 0; i < звери.size(); i++) {
            AnimalEntity a = звери.get(i);
            Predicate<ItemStack> корм = кормДля(a);
            int вМешке = ХозяйствоСундуки.сколькоВМешке(who, корм);
            for (int j = i + 1; j < звери.size(); j++) {
                AnimalEntity b = звери.get(j);
                if (a.getType() == b.getType() && a.squaredDistanceTo((Entity)b) <= 64.0) {
                    if (вМешке >= 2) {
                        this.режим = РЕЖИМ_КОРМИТЬ;
                        this.первый = a;
                        this.второй = b;
                        return true;
                    }
                    if (кандидатБезКорма == null) {
                        кандидатБезКорма = a;
                    }
                }
            }
        }

        boolean можноСтричь = BranchPerks.есть(OpenSkills.СТАДО, BranchPerks.ПШЕНИЦА);
        SheepEntity кандидатОвца = null;
        if (можноСтричь) {
            List<SheepEntity> овцы = мир.getEntitiesByClass(SheepEntity.class, зона, o -> o.isAlive() && o.isShearable());
            if (!овцы.isEmpty()) {
                кандидатОвца = овцы.get(0);
                if (ХозяйствоСундуки.естьВМешке(who, ЭТО_НОЖНИЦЫ)) {
                    this.режим = РЕЖИМ_СТРИЧЬ;
                    this.овца = кандидатОвца;
                    return true;
                }
            }
        }

        if (мир.getTime() >= this.нетСундукаДо) {
            if (кандидатБезКорма != null) {
                BlockPos ящик = ХозяйствоСундуки.найтиСундук(who, мир, кормДля(кандидатБезКорма));
                if (ящик != null) {
                    this.режим = РЕЖИМ_КОРМ_СУНДУК;
                    this.сундук = ящик;
                    this.дляКорма = кандидатБезКорма;
                    return true;
                }
            }
            if (кандидатОвца != null) {
                BlockPos ящик = ХозяйствоСундуки.найтиСундук(who, мир, ЭТО_НОЖНИЦЫ);
                if (ящик != null) {
                    this.режим = РЕЖИМ_НОЖНИЦЫ_СУНДУК;
                    this.сундук = ящик;
                    return true;
                }
            }
            if (кандидатБезКорма != null || кандидатОвца != null) {
                this.нетСундукаДо = мир.getTime() + 400L;
            }
        }

        if (кандидатБезКорма != null || кандидатОвца != null) {
            this.сказатьНеХватает(who, мир);
        }
        return false;
    }

    private void сказатьНеХватает(BoryaEntity who, ServerWorld мир) {
        if (мир.getTime() >= this.сказатьНетПосле && Remark.сказать(who, Lines.ЖИВОТНОВОДСТВО_НЕТ, this)) {
            this.сказатьНетПосле = мир.getTime() + 1200L;
        }
    }

    private static boolean готовКРазведению(AnimalEntity a) {
        if (!a.isAlive() || a.isBaby() || a.getBreedingAge() != 0 || a.isInLove()) {
            return false;
        }
        return !(a instanceof TameableEntity && ((TameableEntity)a).isInSittingPose());
    }

    private static Predicate<ItemStack> кормДля(AnimalEntity a) {
        return s -> !s.isEmpty()
            && s.getItem() != Items.GOLDEN_APPLE
            && s.getItem() != Items.ENCHANTED_GOLDEN_APPLE
            && a != null
            && a.isBreedingItem(s);
    }

    private int лимитПар() {
        int ур = SkillTiers.ступень(OpenSkills.СТАДО);
        int пар = 1 + Math.max(0, ур - 2);
        if (BranchPerks.есть(OpenSkills.СТАДО, BranchPerks.ЗОЛОТАЯ_МОРКОВЬ)) {
            пар++;
        }
        return пар;
    }

    private void очистить() {
        this.режим = -1;
        this.первый = null;
        this.второй = null;
        this.овца = null;
        this.сундук = null;
        this.дляКорма = null;
        this.покормилПервого = false;
        this.посылка.сброс();
    }
}
