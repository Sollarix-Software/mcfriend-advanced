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
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.phys.AABB;

/** Разведение животных кормом и стрижка овец ножницами. */
public final class Животноводство implements Task {
    static final int RANK = 2;
    private static final double ДОСТАТЬ = 7.84;
    private static final Predicate<ItemStack> ЭТО_НОЖНИЦЫ = s -> !s.isEmpty() && s.getItem() instanceof ShearsItem;

    private enum Режим {
        КОРМИТЬ,
        СТРИЧЬ,
        КОРМ_ИЗ_СУНДУКА,
        НОЖНИЦЫ_ИЗ_СУНДУКА
    }

    private Режим режим;
    private Animal первый;
    private Animal второй;
    private Sheep овца;
    private boolean покормилПервого;
    private int парГотово;
    private int наОчко;
    private long следРаз;
    private long нетСундукаДо;
    private long сказатьНетПосле;
    private boolean сказал;
    private BlockPos сундук;
    private Animal дляКорма;
    private final Посылка посылка = new Посылка();
    private final ДоСундука доСундука = new ДоСундука();

    @Override
    public String name() {
        return "помогает разводить зверей";
    }

    @Override
    public String doing() {
        if (this.режим == Режим.СТРИЧЬ && this.овца != null) {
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
        if (!(who.level() instanceof ServerLevel мир)) {
            return false;
        }
        boolean просят = who.просятЗверей();
        if (!просят && мир.getGameTime() < this.следРаз) {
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
        if (this.режим == Режим.КОРМ_ИЗ_СУНДУКА || this.режим == Режим.НОЖНИЦЫ_ИЗ_СУНДУКА) {
            this.доСундука.начать(who, this.сундук);
        } else if (Remark.сказать(who, Lines.ЖИВОТНОВОДСТВО, this)) {
            this.сказал = true;
        }
        McFriend.LOGGER.info("Боря: занялся животными (режим {})", this.режим);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel мир) || this.режим == null) {
            this.очистить();
            return;
        }

        if (this.режим == Режим.КОРМ_ИЗ_СУНДУКА || this.режим == Режим.НОЖНИЦЫ_ИЗ_СУНДУКА) {
            Predicate<ItemStack> фильтр = this.режим == Режим.НОЖНИЦЫ_ИЗ_СУНДУКА
                ? ЭТО_НОЖНИЦЫ
                : кормДля(this.дляКорма);
            int сколько = this.режим == Режим.НОЖНИЦЫ_ИЗ_СУНДУКА ? 1 : 8;
            ДоСундука.Итог итог = this.доСундука.тик(мир, who, ящик -> ХозяйствоСундуки.взятьИзЯщика(who, ящик, фильтр, сколько));
            if (итог == ДоСундука.Итог.ИДЁТ) {
                return;
            }
            if (итог == ДоСундука.Итог.НЕ_ДОШЁЛ) {
                this.нетСундукаДо = мир.getGameTime() + 400L;
            }
            this.следующееДело(мир, who);
            return;
        }

        if (this.режим == Режим.СТРИЧЬ) {
            this.тикСтрижки(мир, who);
            return;
        }

        this.тикКормления(мир, who);
    }

    @Override
    public void end(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир) {
            this.доСундука.закрыть(мир);
            int ур = SkillTiers.ступень(OpenSkills.СТАДО);
            long пауза = Math.max(80L, 240L - ур * 30L);
            if (BranchPerks.есть(OpenSkills.СТАДО, BranchPerks.ЯБЛОКО)) {
                пауза = (long)(пауза * 0.8);
            }
            if (OpenSkills.открыт(OpenSkills.БОРЯ, BoryaSkills.ЗВЕРИ)) {
                пауза = (long)(пауза * 0.9);
            }
            this.следРаз = мир.getGameTime() + пауза;
        }
        who.сбросПросьбыЗверей();
        this.очистить();
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.режим == null;
    }

    private void тикКормления(ServerLevel мир, BoryaEntity who) {
        Animal цель = this.покормилПервого ? this.второй : this.первый;
        if (цель == null || !готовКРазведению(цель)) {
            this.следующееДело(мир, who);
            return;
        }
        if (who.distanceToSqr(цель) > ДОСТАТЬ) {
            this.посылка.к(who, цель.blockPosition(), цель.position(), 1.5);
            return;
        }

        who.stop();
        Gaze.глазами(who, цель.getEyePosition());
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

        who.swing(InteractionHand.MAIN_HAND);
        Player хозяин = ХозяйствоСундуки.игрокРядом(who, 32.0);
        цель.setInLove(хозяин);
        мир.playSound(null, цель.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.8F, 1.0F);
        мир.sendParticles(ParticleTypes.HEART, цель.getX(), цель.getY() + цель.getBbHeight() * 0.8, цель.getZ(), 6, 0.35, 0.25, 0.35, 0.02);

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

    private void тикСтрижки(ServerLevel мир, BoryaEntity who) {
        if (this.овца == null || !this.овца.isAlive() || !this.овца.readyForShearing() || !ХозяйствоСундуки.естьВМешке(who, ЭТО_НОЖНИЦЫ)) {
            this.следующееДело(мир, who);
            return;
        }
        if (who.distanceToSqr(this.овца) > ДОСТАТЬ) {
            this.посылка.к(who, this.овца.blockPosition(), this.овца.position(), 1.5);
            return;
        }

        who.stop();
        Gaze.глазами(who, this.овца.getEyePosition());
        if (!this.сказал && Remark.сказать(who, Lines.ЖИВОТНОВОДСТВО, this)) {
            this.сказал = true;
        }

        who.swing(InteractionHand.MAIN_HAND);
        this.овца.shear(SoundSource.NEUTRAL);
        ХозяйствоСундуки.износитьИнструмент(who, ЭТО_НОЖНИЦЫ);
        мир.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.овца.getX(), this.овца.getY() + 0.7, this.овца.getZ(), 5, 0.3, 0.2, 0.3, 0.02);

        AABB рядом = this.овца.getBoundingBox().inflate(2.0);
        for (ItemEntity drop : мир.getEntitiesOfClass(ItemEntity.class, рядом, ItemEntity::isAlive)) {
            ItemStack st = drop.getItem().copy();
            drop.discard();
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

    private void следующееДело(ServerLevel мир, BoryaEntity who) {
        BlockPos ц = ХозяйствоСундуки.центр(who);
        if (ц == null || !this.найтиРаботу(мир, who, ц)) {
            this.очистить();
            return;
        }
        this.покормилПервого = false;
        this.посылка.сброс();
        if (this.режим == Режим.КОРМ_ИЗ_СУНДУКА || this.режим == Режим.НОЖНИЦЫ_ИЗ_СУНДУКА) {
            this.доСундука.начать(who, this.сундук);
        }
    }

    private boolean найтиРаботу(ServerLevel мир, BoryaEntity who, BlockPos центр) {
        this.режим = null;
        this.первый = null;
        this.второй = null;
        this.овца = null;
        this.сундук = null;
        this.дляКорма = null;

        double r = 8.0 + 2.0 * SkillTiers.ступень(OpenSkills.СТАДО);
        AABB зона = new AABB(центр).inflate(r, 4.0, r);
        List<Animal> звери = мир.getEntitiesOfClass(Animal.class, зона, Животноводство::готовКРазведению);

        Animal кандидатБезКорма = null;
        for (int i = 0; i < звери.size(); i++) {
            Animal a = звери.get(i);
            Predicate<ItemStack> корм = кормДля(a);
            int вМешке = ХозяйствоСундуки.сколькоВМешке(who, корм);
            for (int j = i + 1; j < звери.size(); j++) {
                Animal b = звери.get(j);
                if (a.getClass() == b.getClass() && a.distanceToSqr(b) <= 64.0) {
                    if (вМешке >= 2) {
                        this.режим = Режим.КОРМИТЬ;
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
        Sheep кандидатОвца = null;
        if (можноСтричь) {
            List<Sheep> овцы = мир.getEntitiesOfClass(Sheep.class, зона, o -> o.isAlive() && o.readyForShearing());
            if (!овцы.isEmpty()) {
                кандидатОвца = овцы.get(0);
                if (ХозяйствоСундуки.естьВМешке(who, ЭТО_НОЖНИЦЫ)) {
                    this.режим = Режим.СТРИЧЬ;
                    this.овца = кандидатОвца;
                    return true;
                }
            }
        }

        if (мир.getGameTime() >= this.нетСундукаДо) {
            if (кандидатБезКорма != null) {
                BlockPos ящик = ХозяйствоСундуки.найтиСундук(who, мир, кормДля(кандидатБезКорма));
                if (ящик != null) {
                    this.режим = Режим.КОРМ_ИЗ_СУНДУКА;
                    this.сундук = ящик;
                    this.дляКорма = кандидатБезКорма;
                    return true;
                }
            }
            if (кандидатОвца != null) {
                BlockPos ящик = ХозяйствоСундуки.найтиСундук(who, мир, ЭТО_НОЖНИЦЫ);
                if (ящик != null) {
                    this.режим = Режим.НОЖНИЦЫ_ИЗ_СУНДУКА;
                    this.сундук = ящик;
                    return true;
                }
            }
            if (кандидатБезКорма != null || кандидатОвца != null) {
                this.нетСундукаДо = мир.getGameTime() + 400L;
            }
        }

        if (кандидатБезКорма != null || кандидатОвца != null) {
            this.сказатьНеХватает(who, мир);
        }
        return false;
    }

    private void сказатьНеХватает(BoryaEntity who, ServerLevel мир) {
        if (мир.getGameTime() >= this.сказатьНетПосле && Remark.сказать(who, Lines.ЖИВОТНОВОДСТВО_НЕТ, this)) {
            this.сказатьНетПосле = мир.getGameTime() + 1200L;
        }
    }

    private static boolean готовКРазведению(Animal a) {
        if (!a.isAlive() || a.isBaby() || a.getAge() != 0 || a.isInLove()) {
            return false;
        }
        return !(a instanceof TamableAnimal t && t.isOrderedToSit());
    }

    private static Predicate<ItemStack> кормДля(Animal a) {
        return s -> !s.isEmpty()
            && !s.is(Items.GOLDEN_APPLE)
            && !s.is(Items.ENCHANTED_GOLDEN_APPLE)
            && a != null
            && a.isFood(s);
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
        this.режим = null;
        this.первый = null;
        this.второй = null;
        this.овца = null;
        this.сундук = null;
        this.дляКорма = null;
        this.покормилПервого = false;
        this.посылка.сброс();
    }
}
