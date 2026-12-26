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

public class JumpCircle extends Module {
    private static JumpCircle instance;

    public static JumpCircle instance() {
        if (instance == null) new JumpCircle();
        return instance;
    }

    public static final class Circle {
        public final double x, y, z;
        public final long born = System.currentTimeMillis();

        Circle(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private final ModeSetting mode;
    private final ColorSetting color, color2;
    private final NumberSetting radius, life;
    private final List<Circle> circles = new ArrayList<>();
    private int lastTick = -1;
    private boolean wasGround;
    private double groundX, groundY, groundZ;

    public JumpCircle() {
        super("JumpCircle", "Круг под ногами при прыжке", Category.RENDER);
        add(mode = new ModeSetting("Mode", "Runic", "Runic", "Wave", "Hex"));
        add(color = new ColorSetting("Color", 0xFF8A7CFF));
        add(color2 = new ColorSetting("Color2", 0xFF4FE3FF));
        add(radius = new NumberSetting("Radius", 1.2, 0.6, 3.0, 0.1));
        add(life = new NumberSetting("Life", 1.0, 0.5, 2.0, 0.1));
        instance = this;
    }

    public List<Circle> circles() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) {
            circles.clear();
            return circles;
        }
        if (p.tickCount != lastTick) {
            boolean continuous = p.tickCount - lastTick == 1 || p.tickCount - lastTick == 2;
            lastTick = p.tickCount;
            boolean ground = p.onGround();
            if (continuous && wasGround && !ground && p.getY() > groundY + 0.05
                    && !p.getAbilities().flying) {
                circles.add(new Circle(groundX, groundY + 0.02, groundZ));
                if (circles.size() > 8) circles.remove(0);
            }
            wasGround = ground;
            if (ground) {
                groundX = p.getX();
                groundY = p.getY();
                groundZ = p.getZ();
            }
        }
        long now = System.currentTimeMillis(), max = life();
        while (!circles.isEmpty() && now - circles.get(0).born > max) circles.remove(0);
        return circles;
    }

    public long life() { return (long) (CrolCfg.num(life) * 1000f); }
    public float radius() { return CrolCfg.num(radius); }
    public String mode() { return CrolCfg.mode(mode); }
    public int color() { return CrolCfg.color(color); }
    public int color2() { return CrolCfg.color(color2); }
}
