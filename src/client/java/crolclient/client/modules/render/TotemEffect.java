package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.modules.CrolCfg;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class TotemEffect extends Module {
    private static TotemEffect instance;

    public static TotemEffect instance() {
        if (instance == null) new TotemEffect();
        return instance;
    }

    public static final class Burst {
        public final Entity entity;
        public final long born = System.currentTimeMillis(), life;
        public final int seed = ThreadLocalRandom.current().nextInt();

        Burst(Entity entity, long life) {
            this.entity = entity;
            this.life = life;
        }
    }

    private final ColorSetting color, color2;
    private final NumberSetting duration;
    public final NumberSetting opacity;
    private final List<Burst> bursts = new ArrayList<>();

    public TotemEffect() {
        super("TotemEffect", "Купол, руны и перья при срабатывании тотема", Category.RENDER);
        add(color = new ColorSetting("Color", 0xFFFFD45A));
        add(color2 = new ColorSetting("Color2", 0xFF7CFF9B));
        add(duration = new NumberSetting("Duration", 1.8, 0.8, 3.0, 0.1));
        add(opacity = new NumberSetting("Opacity", 0.35, 0.0, 1.0, 0.05));
        instance = this;
    }

    /** Вызывать из обработчика entity event 35 (срабатывание тотема). */
    public void trigger(Entity entity) {
        if (!enabled || entity == null) return;
        if (bursts.size() >= 6) bursts.remove(0);
        bursts.add(new Burst(entity, (long) (CrolCfg.num(duration) * 1000f)));
    }

    public List<Burst> bursts() {
        long now = System.currentTimeMillis();
        bursts.removeIf(b -> now - b.born > b.life);
        return bursts;
    }

    public int color() { return CrolCfg.color(color); }
    public int color2() { return CrolCfg.color(color2); }
}
