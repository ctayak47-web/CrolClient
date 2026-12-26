package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.modules.CrolCfg;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class LandingImpact extends Module {
    private static LandingImpact instance;

    public static LandingImpact instance() {
        if (instance == null) new LandingImpact();
        return instance;
    }

    public static final class Wave {
        public final double x, y, z;
        public final float power;
        public final long born = System.currentTimeMillis(), life;
        public final int seed = ThreadLocalRandom.current().nextInt();

        public Wave(double x, double y, double z, float power) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.power = power;
            this.life = (long) (700 + 600 * power);
        }
    }

    private final ColorSetting color, color2;
    private final NumberSetting minFall;
    private final List<Wave> waves = new ArrayList<>();
    private int lastTick = -1;
    private boolean airborne;
    private double peakY;

    public LandingImpact() {
        super("LandingImpact", "Ударная волна при приземлении", Category.RENDER);
        add(color = new ColorSetting("Color", 0xFFFFB45E));
        add(color2 = new ColorSetting("Color2", 0xFFFF5E8A));
        add(minFall = new NumberSetting("MinFall", 1.5, 0.5, 6.0, 0.5));
        instance = this;
    }

    public List<Wave> waves() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) {
            waves.clear();
            return waves;
        }
        if (p.tickCount != lastTick) {
            if (p.tickCount < lastTick || p.tickCount - lastTick > 5) airborne = false;
            lastTick = p.tickCount;
            if (p.getAbilities().flying || p.isFallFlying() || p.isInWater()) {
                airborne = false;
            } else if (!p.onGround()) {
                if (!airborne) peakY = p.getY();
                airborne = true;
                peakY = Math.max(peakY, p.getY());
            } else if (airborne) {
                airborne = false;
                double fall = peakY - p.getY();
                if (fall >= CrolCfg.num(minFall)) {
                    float power = (float) Math.min(1.0, fall / 12.0);
                    waves.add(new Wave(p.getX(), p.getY() + 0.02, p.getZ(), power));
                    if (waves.size() > 5) waves.remove(0);
                }
            }
        }
        long now = System.currentTimeMillis();
        waves.removeIf(w -> now - w.born > w.life);
        return waves;
    }

    public int color() { return CrolCfg.color(color); }
    public int color2() { return CrolCfg.color(color2); }
}
