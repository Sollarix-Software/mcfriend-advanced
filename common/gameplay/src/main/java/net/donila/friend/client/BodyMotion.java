package net.donila.friend.client;

import net.donila.friend.entity.EarStyle;
import net.donila.friend.module.emotecraft.BoryaGesture;
import net.donila.friend.platform.ClientOnly;

/** One instance per model, reused across render frames. */
@ClientOnly
final class BodyMotion {
    private static final float DEG = (float) (Math.PI / 180.0);
    /** Покой: назад и чуть вверх, затем загиб. Углы в радианах. */
    static final float REST_1 = 1.6580628F;
    static final float REST_2 = 0.7853982F;
    static final float REST_3 = 0.5235988F;
    /** Сон и плавание: хвост вдоль ног, кончик чуть внутрь. */
    private static final float TUCK_1 = 0.2443461F;
    private static final float TUCK_2 = -0.0698132F;
    private static final float TUCK_3 = -0.2443461F;
    private static final float IDLE_STEP = (float) (Math.PI * 2.0 / 40.0);
    private static final float WALK_SWING = 0.6662F;
    private static final float BREATH_STEP = (float) (Math.PI * 2.0 / 80.0);

    float rightArmX, rightArmZ, leftArmX, leftArmZ, rightLegX, leftLegX;
    float tail1X, tail1Y, tail2X, tail2Z, tail3X, tail3Z;

    void gesture(BoryaGesture gesture, float age, float rightX, float rightZ, float leftX,
                 float leftZ, float rightLeg, float leftLeg) {
        this.rightArmX = rightX;
        this.rightArmZ = rightZ;
        this.leftArmX = leftX;
        this.leftArmZ = leftZ;
        this.rightLegX = rightLeg;
        this.leftLegX = leftLeg;
        float elapsed = clamp(age, 0.0F, gesture.duration());
        float weight = clamp(Math.min(elapsed, gesture.duration() - elapsed) / 5.0F, 0.0F, 1.0F);
        switch (gesture) {
            case WAVE:
                this.rightArmX = lerp(weight, this.rightArmX, -2.35F);
                this.rightArmZ += weight * (-0.55F + 0.3F * BoryaModel.sin(elapsed * 0.75F));
                break;
            case DANCE:
                float swing = BoryaModel.sin(elapsed * 0.44F);
                this.rightArmX += weight * (-0.7F + 0.7F * swing);
                this.leftArmX += weight * (-0.7F - 0.7F * swing);
                this.rightArmZ -= weight * 0.45F;
                this.leftArmZ += weight * 0.45F;
                this.rightLegX += weight * 0.24F * swing;
                this.leftLegX -= weight * 0.24F * swing;
                break;
            case CHEER:
                this.rightArmX = lerp(weight, this.rightArmX, -2.75F);
                this.leftArmX = lerp(weight, this.leftArmX, -2.75F);
                break;
            case STRETCH:
                this.rightArmX = lerp(weight, this.rightArmX, -2.25F);
                this.leftArmX = lerp(weight, this.leftArmX, -2.25F);
                this.rightArmZ -= weight * 0.5F;
                this.leftArmZ += weight * 0.5F;
                break;
        }
    }

    void tail(float step2, float span, float time, float t, boolean sleeping, boolean replaceRoll, int expression) {
        float amount = clamp(span, 0.0F, 1.0F);
        float idle = time * IDLE_STEP;
        float walk = step2 * WALK_SWING;

        float sway1X = REST_1 + degrees(amount, 2.0F * BoryaModel.sin(idle + 1.05F), 4.0F * BoryaModel.sin(2.0F * walk + 0.6F));
        float sway1Y = degrees(amount, 7.0F * BoryaModel.sin(idle), 12.0F * BoryaModel.sin(walk));
        float sway2X = REST_2 + degrees(amount, 3.0F * BoryaModel.sin(idle - 0.2F), 5.0F * BoryaModel.sin(2.0F * walk));
        float sway2Z = degrees(amount, 10.0F * BoryaModel.sin(idle - 0.9F), 17.0F * BoryaModel.sin(walk - 0.9F));
        float sway3X = REST_3 + degrees(amount, 4.0F * BoryaModel.sin(idle - 0.5F), 7.0F * BoryaModel.sin(2.0F * walk - 0.5F));
        float sway3Z = degrees(amount, 14.0F * BoryaModel.sin(idle - 1.8F), 24.0F * BoryaModel.sin(walk - 1.8F));

        this.tail1X = lerp(t, sway1X, TUCK_1);
        this.tail1Y = lerp(t, sway1Y, 0.0F);
        this.tail2X = lerp(t, sway2X, TUCK_2);
        this.tail2Z = lerp(t, sway2Z, 0.0F);
        this.tail3X = lerp(t, sway3X, TUCK_3);
        this.tail3Z = lerp(t, sway3Z, 0.0F);

        if (sleeping) {
            float breath = time * BREATH_STEP;
            this.tail1X += BoryaModel.sin(breath) * DEG * t;
            this.tail2X += BoryaModel.sin(breath - 0.4F) * 1.5F * DEG * t;
            this.tail3X += BoryaModel.sin(breath - 0.9F) * 2.5F * DEG * t;
            if (replaceRoll) this.tail3Z = 0;
            this.tail3Z += BoryaModel.sin(breath - 1.4F) * 1.5F * DEG * t;
            dream(time, breath, expression);
        }
    }

    /** Gentle breathing between short running movements. A nightmare accelerates the paws and tail. */
    private void dream(float time, float breath, int expression) {
        boolean startled = expression == EarStyle.NIGHTMARE;
        float phase = time * (startled ? 1.12F : 0.48F);
        float pulse = Math.max(0F, BoryaModel.sin(breath * 0.65F));
        float amount = startled ? 13F : expression == EarStyle.PET ? 6F : 2.8F * pulse * pulse;
        float right = (1F + BoryaModel.sin(phase)) * amount;
        float left = (1F + BoryaModel.sin(phase - 2.7F)) * amount;
        float curl = 4F + BoryaModel.sin(breath) * 1.6F;
        rightArmX = -(curl + right) * DEG;
        leftArmX = -(curl + left) * DEG;
        rightArmZ = -(1F + right * 0.25F) * DEG;
        leftArmZ = (1F + left * 0.25F) * DEG;
        rightLegX = -(1F + left * 0.68F) * DEG;
        leftLegX = -(1F + right * 0.68F) * DEG;
        tail2Z += BoryaModel.sin(phase - 1F) * amount * 0.55F * DEG;
        tail3Z += BoryaModel.sin(phase - 1.8F) * amount * DEG;
    }

    private static float degrees(float amount, float idleDeg, float walkDeg) {
        return lerp(amount, idleDeg, walkDeg) * DEG;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(value, max));
    }

    private static float lerp(float progress, float start, float end) {
        return start + progress * (end - start);
    }
}
