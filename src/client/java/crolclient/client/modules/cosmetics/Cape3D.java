package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.modules.CrolCfg;

public class Cape3D extends Module {
    private static Cape3D instance;

    public static Cape3D instance() {
        if (instance == null) new Cape3D();
        return instance;
    }

    private final ColorSetting color, trim;
    private final NumberSetting length;
    private final BooleanSetting crest;
    private float lift;
    private long lastMs;

    public Cape3D() {
        super("Cape3D", "Развевающийся плащ с толщиной", Category.COSMETICS);
        add(color = new ColorSetting("Color", 0xFF241A3D));
        add(trim = new ColorSetting("Trim", 0xFFB47CFF));
        add(length = new NumberSetting("Length", 1.0, 0.6, 1.3, 0.05));
        add(crest = new BooleanSetting("Crest", true));
        instance = this;
    }

    /** Плавно ведёт подъём плаща к целевому значению независимо от FPS. */
    public float smoothLift(float target) {
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - lastMs) / 1000f);
        lastMs = now;
        lift += (target - lift) * (1f - (float) Math.exp(-7f * dt));
        return lift;
    }

    public float length() { return CrolCfg.num(length); }
    public boolean crest() { return CrolCfg.bool(crest); }
    public int color() { return CrolCfg.color(color); }
    public int trim() { return CrolCfg.color(trim); }
}
