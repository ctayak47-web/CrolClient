package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public class TargetESP extends Module {
    public static final long LIFE_MS = 3000L;

    private static TargetESP instance;
    private static Entity target;
    private static long lastAttack;
    private static long targetSince;

    public final ModeSetting style = add(new ModeSetting("Style", "Charge",
            "Charge", "Lightning", "Souls", "Diamond", "Brackets", "IronDust", "Stars", "Chains", "Swifts"));
    public final ColorSetting color = add(new ColorSetting("Color", 0xFF7AA8FF));
    public final ColorSetting color2 = add(new ColorSetting("Color 2", 0xFFC47BFF));
    public final NumberSetting radius = add(new NumberSetting("Radius", 1.0, 0.6, 2.0, 0.05));
    public final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.2, 3.0, 0.1));
    public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.5, 2.0, 0.05));
    public final NumberSetting glow = add(new NumberSetting("Glow", 1.0, 0.0, 2.0, 0.1));
    public final NumberSetting count = add(new NumberSetting("Count", 6.0, 2.0, 12.0, 1.0));
    public final BooleanSetting hitFlash = add(new BooleanSetting("Hit Flash", true));
    public final ModeSetting trigger = add(new ModeSetting("Trigger", "Hover", "Hover", "Attack", "Both"));
    public final BooleanSetting playersOnly = add(new BooleanSetting("Players Only", false));
    public final BooleanSetting fadeOut = add(new BooleanSetting("Fade Out", true));

    public TargetESP() {
        super("TargetESP", "Эффекты вокруг цели", Category.RENDER);
        instance = this;
    }

    public static TargetESP instance() { return instance; }

    public static long lastAttackMs() { return lastAttack; }

    public static long targetSinceMs() { return targetSince; }

    public static void setTarget(Entity e) {
        long now = System.currentTimeMillis();
        if (e != null && (e != target || now - lastAttack > LIFE_MS)) targetSince = now;
        target = e;
        if (e != null) lastAttack = now;
    }

    public static Entity activeTarget() {
        TargetESP inst = instance;
        String trig = inst == null ? "Hover" : String.valueOf(inst.trigger.get());
        boolean onlyPlayers = inst != null && Boolean.TRUE.equals(inst.playersOnly.get());
        long now = System.currentTimeMillis();

        if ("Hover".equals(trig) || "Both".equals(trig)) {
            Minecraft mc = Minecraft.getInstance();
            Entity hovered = mc != null ? mc.crosshairPickEntity : null;
            if (hovered instanceof LivingEntity && hovered.isAlive() && !hovered.isRemoved()
                    && (!onlyPlayers || hovered instanceof net.minecraft.world.entity.player.Player)) {
                if (hovered != target || now - lastAttack > LIFE_MS) targetSince = now;
                target = hovered;
                lastAttack = now;
                return hovered;
            }
            if ("Hover".equals(trig)) {
                // Keep brief fade-out after moving crosshair off target
                if (target != null && (target.isRemoved() || !target.isAlive() || now - lastAttack > 650L)) {
                    target = null;
                }
                return target;
            }
        }

        if (target == null) return null;
        if (target.isRemoved() || !target.isAlive() || now - lastAttack > LIFE_MS) {
            target = null;
        }
        return target;
    }

    // Все чтения настроек собраны здесь: если API настроек другое, правится только этот блок.
    public String styleName() { return String.valueOf(style.get()); }
    public int color1Argb() { return ((Number) color.get()).intValue(); }
    public int color2Argb() { return ((Number) color2.get()).intValue(); }
    public float radiusValue() { return ((Number) radius.get()).floatValue(); }
    public float speedValue() { return ((Number) speed.get()).floatValue(); }
    public float scaleValue() { return ((Number) scale.get()).floatValue(); }
    public float glowValue() { return ((Number) glow.get()).floatValue(); }
    public int countValue() { return ((Number) count.get()).intValue(); }
    public boolean hitFlashOn() { return Boolean.TRUE.equals(hitFlash.get()); }
    public boolean fadeOutOn() { return Boolean.TRUE.equals(fadeOut.get()); }
}
