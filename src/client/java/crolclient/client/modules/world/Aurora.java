package crolclient.client.modules.world;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.modules.CrolCfg;

public class Aurora extends Module {
    private static Aurora instance;

    public static Aurora instance() {
        if (instance == null) new Aurora();
        return instance;
    }

    private final ColorSetting color, color2;
    private final NumberSetting height, intensity, speed;

    public Aurora() {
        super("Aurora", "Северное сияние", Category.WORLD);
        add(color = new ColorSetting("Color", 0xFF3DFFB0));
        add(color2 = new ColorSetting("Color2", 0xFF7A5CFF));
        add(height = new NumberSetting("Height", 28, 14, 60, 1));
        add(intensity = new NumberSetting("Intensity", 0.7, 0.2, 1.0, 0.05));
        add(speed = new NumberSetting("Speed", 1.0, 0.2, 3.0, 0.1));
        instance = this;
    }

    public float height() { return CrolCfg.num(height); }
    public float intensity() { return CrolCfg.num(intensity); }
    public float speed() { return CrolCfg.num(speed); }
    public int color() { return CrolCfg.color(color); }
    public int color2() { return CrolCfg.color(color2); }
}
