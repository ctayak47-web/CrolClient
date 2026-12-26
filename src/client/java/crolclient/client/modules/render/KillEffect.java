package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.modules.CrolCfg;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class KillEffect extends Module {
    private static KillEffect instance;

    public static KillEffect instance() {
        if (instance == null) new KillEffect();
        return instance;
    }

    public static final class Effect {
        public final Vec3 pos;
        public final float width, height;
        public final long born, life;
        public final int seed, entityId;
        public final String mode;

        Effect(Vec3 pos, float width, float height, long life, int entityId, String mode) {
            this.pos = pos;
            this.width = width;
            this.height = height;
            this.life = life;
            this.entityId = entityId;
            this.mode = mode;
            this.born = System.currentTimeMillis();
            this.seed = ThreadLocalRandom.current().nextInt();
        }
    }

    private final ModeSetting mode;
    private final ColorSetting color, color2;
    private final NumberSetting duration;
    private final List<Effect> effects = new ArrayList<>();

    public KillEffect() {
        super("KillEffect", "Эффект в мире при убийстве", Category.RENDER);
        add(mode = new ModeSetting("Mode", "SoulPillar", "SoulPillar", "Lightning", "Shatter", "Shockwave", "Ascension"));
        add(color = new ColorSetting("Color", 0xFF7AD7FF));
        add(color2 = new ColorSetting("Color2", 0xFFB57BFF));
        add(duration = new NumberSetting("Duration", 1.6, 0.6, 3.0, 0.1));
        instance = this;
    }

    public static void trigger(Entity entity) {
        KillEffect inst = instance;
        if (inst == null || !inst.enabled || entity == null) return;
        inst.triggerInternal(entity);
    }

    private void triggerInternal(Entity entity) {
        if (!enabled || entity == null) return;
        long now = System.currentTimeMillis();
        for (int i = 0; i < effects.size(); i++) {
            Effect e = effects.get(i);
            if (e.entityId == entity.getId() && now - e.born < 1000L) return;
        }
        if (effects.size() >= 8) effects.remove(0);
        effects.add(new Effect(entity.position(), entity.getBbWidth(), entity.getBbHeight(),
                (long) (CrolCfg.num(duration) * 1000f), entity.getId(), CrolCfg.mode(mode)));
    }

    public List<Effect> effects() {
        long now = System.currentTimeMillis();
        effects.removeIf(e -> now - e.born > e.life);
        return effects;
    }

    public int color() { return CrolCfg.color(color); }
    public int color2() { return CrolCfg.color(color2); }
}
