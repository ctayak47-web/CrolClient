package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.modules.CrolCfg;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class HitBubbles extends Module {
    private static HitBubbles instance;

    public static HitBubbles instance() {
        if (instance == null) new HitBubbles();
        return instance;
    }

    public static final class Bubble {
        public final Vec3 pos;
        public final long born, life;
        public final int seed;
        public final String mode;

        public Bubble(Vec3 pos, long life, String mode) {
            this.pos = pos;
            this.life = life;
            this.mode = mode;
            this.born = System.currentTimeMillis();
            this.seed = ThreadLocalRandom.current().nextInt();
        }
    }

    private final ModeSetting mode;
    private final ColorSetting color, color2;
    private final NumberSetting size, life;
    private final List<Bubble> list = new ArrayList<>();

    public HitBubbles() {
        super("HitBubbles", "Эффект в точке удара", Category.RENDER);
        add(mode = new ModeSetting("Mode", "Ripple", "Ripple", "Sparks", "Slash", "CrystalPop"));
        add(color = new ColorSetting("Color", 0xFF66E0FF));
        add(color2 = new ColorSetting("Color2", 0xFFFF6FD8));
        add(size = new NumberSetting("Size", 1.0, 0.4, 2.0, 0.1));
        add(life = new NumberSetting("Life", 0.6, 0.25, 1.5, 0.05));
        instance = this;
    }

    public static void spawn(Vec3 pos) {
        HitBubbles inst = instance;
        if (inst == null || !inst.enabled || pos == null) return;
        inst.spawnInternal(pos);
    }

    private void spawnInternal(Vec3 pos) {
        if (!enabled || pos == null) return;
        if (list.size() >= 24) list.remove(0);
        list.add(new Bubble(pos, (long) (CrolCfg.num(life) * 1000f), CrolCfg.mode(mode)));
    }

    public List<Bubble> bubbles() {
        long now = System.currentTimeMillis();
        list.removeIf(b -> now - b.born > b.life);
        return list;
    }

    public int color() { return CrolCfg.color(color); }
    public int color2() { return CrolCfg.color(color2); }
    public float size() { return CrolCfg.num(size); }
}
