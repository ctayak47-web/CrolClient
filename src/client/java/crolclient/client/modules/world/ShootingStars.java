package crolclient.client.modules.world;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.modules.CrolCfg;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class ShootingStars extends Module {
    private static ShootingStars instance;

    public static ShootingStars instance() {
        if (instance == null) new ShootingStars();
        return instance;
    }

    public static final class Star {
        public final double x, y, z;
        public final float vx, vy, vz, size, tail;
        public final long born = System.currentTimeMillis(), life;
        public final boolean flare;

        Star(double x, double y, double z, float vx, float vy, float vz,
             float size, float tail, long life, boolean flare) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.vx = vx;
            this.vy = vy;
            this.vz = vz;
            this.size = size;
            this.tail = tail;
            this.life = life;
            this.flare = flare;
        }
    }

    private final ColorSetting color, color2;
    private final NumberSetting rate;
    private final List<Star> stars = new ArrayList<>();
    private long nextSpawn;

    public ShootingStars() {
        super("ShootingStars", "Падающие звёзды", Category.WORLD);
        add(color = new ColorSetting("Color", 0xFFBFE6FF));
        add(color2 = new ColorSetting("Color2", 0xFF8C6BFF));
        add(rate = new NumberSetting("PerMinute", 20, 3, 60, 1));
        instance = this;
    }

    public List<Star> stars(Vec3 cam) {
        long now = System.currentTimeMillis();
        stars.removeIf(s -> now - s.born > s.life);
        if (now >= nextSpawn && stars.size() < 6) {
            ThreadLocalRandom r = ThreadLocalRandom.current();
            double a = r.nextDouble(Math.PI * 2), d = r.nextDouble(20, 55);
            double dir = a + Math.PI / 2 + r.nextDouble(-0.6, 0.6);
            float v = (float) r.nextDouble(18, 30);
            stars.add(new Star(
                    cam.x + Math.cos(a) * d, cam.y + r.nextDouble(28, 45), cam.z + Math.sin(a) * d,
                    (float) Math.cos(dir) * v, -v * (float) r.nextDouble(0.12, 0.35), (float) Math.sin(dir) * v,
                    (float) r.nextDouble(0.22, 0.4), (float) r.nextDouble(0.3, 0.55),
                    r.nextLong(1100, 1900), r.nextInt(4) == 0));
            long mean = (long) (60000f / CrolCfg.num(rate));
            nextSpawn = now + r.nextLong(mean / 2, mean * 3 / 2 + 1);
        }
        return stars;
    }

    public int color() { return CrolCfg.color(color); }
    public int color2() { return CrolCfg.color(color2); }
}
