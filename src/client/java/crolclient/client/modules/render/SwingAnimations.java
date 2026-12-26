package crolclient.client.modules.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class SwingAnimations extends Module {

    /** Точка хвата в пространстве руки (для правой руки; для левой X зеркалится). */
    public static final float GRIP_X = 0.0706f;
    public static final float GRIP_Y = -0.053f;
    public static final float GRIP_Z = -0.0215f;

    private static final float BASE_DURATION = 0.42f;

    // Порядок значений: x, y, z, pitch, yaw, roll
    private static final float[][] STANCE = {
            {-0.25f, 0.34f,  0.10f,  -78.2f, -1.6f,  -2.6f},
            {-0.10f, 0.37f, -0.16f, -111.3f,  9.9f,   5.6f},
            { 0.21f, 0.28f, -0.65f,   24.8f,  8.5f, 103.8f}
    };
    private static final float[][] WINDUP = {
            {0.05f, 0.07f, 0.04f, 18f,  -8f, -10f},
            {0.06f, 0.02f, 0.00f,  0f, -95f, -14f},
            {0.04f, 0.12f, 0.06f, 15f, -10f, -95f}
    };
    private static final float[][] STRIKE = {
            {-0.20f, -0.13f, -0.22f, -62f, 16f, 34f},
            {-0.30f,  0.03f, -0.14f,  -8f, 32f, 20f},
            {-0.20f, -0.08f, -0.32f, -52f, 22f, 24f}
    };

    private final ModeSetting mode = new ModeSetting("Mode", "Mode 1", "Mode 1", "Mode 2", "Mode 3");
    private final NumberSetting speed = new NumberSetting("Speed", 1.0, 0.5, 2.0, 0.05);
    private final NumberSetting power = new NumberSetting("Power", 1.0, 0.3, 1.5, 0.05);
    private final BooleanSetting smoothSway = new BooleanSetting("Smooth Sway", true);
    private final BooleanSetting onlyWeapons = new BooleanSetting("Only Weapons", true);
    private final BooleanSetting affectOffhand = new BooleanSetting("Affect Offhand", false);

    private final HandState[] hands = {new HandState(), new HandState()};

    private static final class HandState {
        final float[] stance = new float[6];
        final float[] swing = new float[6];
        float time = 1f;
        float lastSwing;
        float lastYaw, lastPitch;
        float swayYaw, swayPitch;
        long lastNanos;
        Item lastItem;
        boolean equipping;
    }

    public SwingAnimations() {
        super("Swing Animations", "Smooth Mode 1/2/3 swing animations", Category.RENDER);
        add(mode);
        add(speed);
        add(power);
        add(smoothSway);
        add(onlyWeapons);
        add(affectOffhand);
    }

    public static SwingAnimations instance() {
        return ModuleManager.get(SwingAnimations.class);
    }

    public boolean shouldAnimate(AbstractClientPlayer player, InteractionHand hand, ItemStack stack) {
        if (!enabled || stack.isEmpty()) return false;
        if (hand == InteractionHand.OFF_HAND && !affectOffhand.isEnabled()) return false;
        if (player.isScoping() || player.isAutoSpinAttack()) return false;
        if (player.isUsingItem() && player.getUsedItemHand() == hand) return false;
        if (stack.has(DataComponents.MAP_ID) || stack.getItem() instanceof CrossbowItem) return false;
        return !onlyWeapons.isEnabled() || stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES);
    }

    /**
     * Убирает ванильное «проседание» предмета после каждого удара (из-за него
     * меч дёргается при спаме), но оставляет подъём при смене предмета.
     */
    public float filterEquip(InteractionHand hand, ItemStack stack, float equippedProgress) {
        HandState s = hands[hand.ordinal()];
        if (s.lastItem != stack.getItem()) {
            s.lastItem = stack.getItem();
            s.equipping = true;
        }
        if (equippedProgress < 0.02f) s.equipping = false;
        return s.equipping ? equippedProgress : 0f;
    }

    /** Вызывается, когда в стеке уже применён ванильный перенос руки. */
    public void applySwing(PoseStack poseStack, AbstractClientPlayer player, InteractionHand hand,
                           float swingProgress, float partialTick) {
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND
                ? player.getMainArm()
                : player.getMainArm().getOpposite();
        float side = arm == HumanoidArm.RIGHT ? 1f : -1f;
        HandState s = hands[hand.ordinal()];

        int m = switch (mode.get()) {
            case "Mode 2" -> 1;
            case "Mode 3" -> 2;
            default -> 0;
        };

        long now = System.nanoTime();
        float dt = (now - s.lastNanos) / 1_000_000_000f;
        boolean reset = s.lastNanos == 0L || dt > 0.25f;
        s.lastNanos = now;
        dt = Mth.clamp(dt, 0f, 0.05f);

        float yaw = player.getViewYRot(partialTick);
        float pitch = player.getViewXRot(partialTick);
        if (reset) {
            s.time = 1f;
            s.lastSwing = 0f;
            s.lastYaw = yaw;
            s.lastPitch = pitch;
            s.swayYaw = s.swayPitch = 0f;
            System.arraycopy(STANCE[m], 0, s.stance, 0, 6);
            java.util.Arrays.fill(s.swing, 0f);
        }

        // Новый удар. Пока взмах не прошёл 55%, повторные клики его не сбивают.
        boolean started = swingProgress > 0f
                && (s.lastSwing <= 0f || swingProgress < s.lastSwing - 0.2f);
        if (started && s.time >= 0.55f) s.time = 0f;
        s.lastSwing = swingProgress;
        s.time = Math.min(1f, s.time + dt * speed.getFloat() / BASE_DURATION);

        float windup = windup(s.time);
        float strike = strike(s.time);
        float follow = 1f - (float) Math.exp(-32f * dt * Math.max(1f, speed.getFloat()));
        float stanceFollow = 1f - (float) Math.exp(-14f * dt);
        for (int i = 0; i < 6; i++) {
            float target = (WINDUP[m][i] * windup + STRIKE[m][i] * strike) * power.getFloat();
            s.swing[i] = Mth.lerp(follow, s.swing[i], target);
            s.stance[i] = Mth.lerp(stanceFollow, s.stance[i], STANCE[m][i]);
        }

        // Инерция камеры и покачивание при ходьбе
        float bobX = 0f, bobY = 0f;
        float yawTarget = 0f, pitchTarget = 0f;
        if (smoothSway.isEnabled()) {
            if (dt > 0.0001f) {
                yawTarget = Mth.clamp(Mth.wrapDegrees(yaw - s.lastYaw) / dt * 0.02f, -7f, 7f);
                pitchTarget = Mth.clamp(Mth.wrapDegrees(pitch - s.lastPitch) / dt * 0.02f, -5f, 5f);
            }
            float walk = player.walkAnimation.position(partialTick) * 0.6662f;
            float amount = Math.min(1f, player.walkAnimation.speed(partialTick));
            bobX = Mth.sin(walk) * 0.014f * amount;
            bobY = -Math.abs(Mth.cos(walk)) * 0.012f * amount;
        }
        float swayFollow = 1f - (float) Math.exp(-10f * dt);
        s.swayYaw = Mth.lerp(swayFollow, s.swayYaw, yawTarget);
        s.swayPitch = Mth.lerp(swayFollow, s.swayPitch, pitchTarget);
        s.lastYaw = yaw;
        s.lastPitch = pitch;

        float gx = GRIP_X * side;
        float[] a = s.swing;
        float[] b = s.stance;

        poseStack.translate(
                gx + (b[0] + a[0]) * side + bobX,
                GRIP_Y + b[1] + a[1] + bobY,
                GRIP_Z + b[2] + a[2]);

        // Взмах в осях камеры (side зеркалит только yaw и roll)
        poseStack.mulPose(Axis.YP.rotationDegrees(a[4] * side + s.swayYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(a[3] + s.swayPitch));
        poseStack.mulPose(Axis.ZP.rotationDegrees(a[5] * side));

        // Стойка
        poseStack.mulPose(Axis.YP.rotationDegrees(b[4] * side));
        poseStack.mulPose(Axis.XP.rotationDegrees(b[3]));
        poseStack.mulPose(Axis.ZP.rotationDegrees(b[5] * side));

        poseStack.translate(-gx, -GRIP_Y, -GRIP_Z);
    }

    private static float windup(float t) {
        if (t < 0.15f) return smoothstep(t / 0.15f);
        return 1f - smoothstep((t - 0.15f) / 0.20f);
    }

    private static float strike(float t) {
        if (t < 0.15f) return 0f;
        if (t < 0.45f) return easeOutCubic((t - 0.15f) / 0.30f);
        return 1f - easeOutBack((t - 0.45f) / 0.55f);
    }

    private static float smoothstep(float x) {
        x = Mth.clamp(x, 0f, 1f);
        return x * x * (3f - 2f * x);
    }

    private static float easeOutCubic(float x) {
        float y = 1f - Mth.clamp(x, 0f, 1f);
        return 1f - y * y * y;
    }

    /** Даёт лёгкий отскок (~10%) при возврате. */
    private static float easeOutBack(float x) {
        float y = Mth.clamp(x, 0f, 1f) - 1f;
        return 1f + 2.7f * y * y * y + 1.7f * y * y;
    }
}
