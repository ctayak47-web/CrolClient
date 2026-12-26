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

public class Trails extends Module {
    private static Trails instance;

    public static Trails instance() {
        if (instance == null) new Trails();
        return instance;
    }

    public static final class Point {
        public final double x, y, z;
        public final long born = System.currentTimeMillis();

        Point(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static final int MAX_POINTS = 60;

    private final ModeSetting mode;
    private final ColorSetting color, color2;
    private final NumberSetting length, height;
    private final List<Point> points = new ArrayList<>();
    private int lastTick = -1;

    public Trails() {
        super("Trails", "Шлейф за игроком", Category.RENDER);
        add(mode = new ModeSetting("Mode", "Ribbon", "Ribbon", "SoulStream", "Brackets"));
        add(color = new ColorSetting("Color", 0xFF55C8FF));
        add(color2 = new ColorSetting("Color2", 0xFFA45CFF));
        add(length = new NumberSetting("Length", 1.0, 0.3, 2.5, 0.1));
        add(height = new NumberSetting("Height", 1.0, 0.2, 1.8, 0.1));
        instance = this;
    }

    /** Обновляется не чаще раза в игровой тик, отдельный onTick не нужен. */
    public List<Point> points() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) {
            points.clear();
            return points;
        }
        long now = System.currentTimeMillis();
        if (p.tickCount != lastTick) {
            if (p.tickCount < lastTick || p.tickCount - lastTick > 5) points.clear();
            lastTick = p.tickCount;
            if (!points.isEmpty()) {
                Point last = points.get(points.size() - 1);
                double dx = p.getX() - last.x, dy = p.getY() - last.y, dz = p.getZ() - last.z;
                double d = dx * dx + dy * dy + dz * dz;
                if (d > 36.0) points.clear();
                else if (d > 0.0025) points.add(new Point(p.getX(), p.getY(), p.getZ()));
            } else {
                points.add(new Point(p.getX(), p.getY(), p.getZ()));
            }
            while (points.size() > MAX_POINTS) points.remove(0);
        }
        long max = life();
        while (!points.isEmpty() && now - points.get(0).born > max) points.remove(0);
        return points;
    }

    public long life() { return (long) (CrolCfg.num(length) * 1000f); }
    public String mode() { return CrolCfg.mode(mode); }
    public float height() { return CrolCfg.num(height); }
    public int color() { return CrolCfg.color(color); }
    public int color2() { return CrolCfg.color(color2); }
}
