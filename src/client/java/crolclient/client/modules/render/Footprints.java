package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.modules.CrolCfg;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import java.util.ArrayList;
import java.util.List;

public class Footprints extends Module {
    private static Footprints instance;

    public static Footprints instance() {
        if (instance == null) new Footprints();
        return instance;
    }

    public static final class Step {
        public final double x, y, z;
        public final float yaw;
        public final boolean left;
        public final long born = System.currentTimeMillis();

        public Step(double x, double y, double z, float yaw, boolean left) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.left = left;
        }
    }

    private final ModeSetting mode;
    private final ColorSetting color, color2;
    private final NumberSetting life;
    private final List<Step> steps = new ArrayList<>();
    private double lastX, lastZ;
    private int lastTick = -1;
    private boolean left;

    public Footprints() {
        super("Footprints", "Светящиеся следы", Category.RENDER);
        add(mode = new ModeSetting("Mode", "GlowStep", "GlowStep", "Rune", "Crystal"));
        add(color = new ColorSetting("Color", 0xFF6DFFC8));
        add(color2 = new ColorSetting("Color2", 0xFF4B9DFF));
        add(life = new NumberSetting("Life", 3.0, 1.0, 8.0, 0.5));
        instance = this;
    }

    public List<Step> steps() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) {
            steps.clear();
            return steps;
        }
        if (p.tickCount != lastTick) {
            if (p.tickCount < lastTick) steps.clear();
            lastTick = p.tickCount;
            double dx = p.getX() - lastX, dz = p.getZ() - lastZ;
            double d = dx * dx + dz * dz;
            if (d > 16.0) {
                lastX = p.getX();
                lastZ = p.getZ();
            } else if (p.onGround() && !p.isInWater() && d > 0.42) {
                float yaw = (float) Math.atan2(-dx, dz);
                left = !left;
                double side = left ? 0.13 : -0.13;
                steps.add(new Step(p.getX() + Math.cos(yaw) * side, p.getY() + 0.012,
                        p.getZ() + Math.sin(yaw) * side, yaw, left));
                lastX = p.getX();
                lastZ = p.getZ();
                if (steps.size() > 48) steps.remove(0);
            }
        }
        long now = System.currentTimeMillis(), max = life();
        while (!steps.isEmpty() && now - steps.get(0).born > max) steps.remove(0);
        return steps;
    }

    public long life() { return (long) (CrolCfg.num(life) * 1000f); }
    public String mode() { return CrolCfg.mode(mode); }
    public int color() { return CrolCfg.color(color); }
    public int color2() { return CrolCfg.color(color2); }
}
