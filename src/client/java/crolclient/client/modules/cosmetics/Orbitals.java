package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.modules.CrolCfg;

public class Orbitals extends Module {
    private static Orbitals instance;

    public static Orbitals instance() {
        if (instance == null) new Orbitals();
        return instance;
    }

    private final ModeSetting mode;
    private final ColorSetting color, color2;
    private final NumberSetting count, radius, speed;
    private final BooleanSetting firstPerson;

    public Orbitals() {
        super("Orbitals", "Руны и кристаллы вокруг игрока", Category.COSMETICS);
        add(mode = new ModeSetting("Mode", "Mixed", "Mixed", "Rings", "Crystals"));
        add(color = new ColorSetting("Color", 0xFF6FE8FF));
        add(color2 = new ColorSetting("Color2", 0xFFD07BFF));
        add(count = new NumberSetting("Count", 3, 1, 8, 1));
        add(radius = new NumberSetting("Radius", 0.9, 0.5, 2.0, 0.05));
        add(speed = new NumberSetting("Speed", 1.0, 0.2, 3.0, 0.1));
        add(firstPerson = new BooleanSetting("ShowFirstPerson", false));
        instance = this;
    }

    public String mode() { return CrolCfg.mode(mode); }
    public int count() { return Math.round(CrolCfg.num(count)); }
    public float radius() { return CrolCfg.num(radius); }
    public float speed() { return CrolCfg.num(speed); }
    public boolean firstPerson() { return CrolCfg.bool(firstPerson); }
    public int color() { return CrolCfg.color(color); }
    public int color2() { return CrolCfg.color(color2); }
}
