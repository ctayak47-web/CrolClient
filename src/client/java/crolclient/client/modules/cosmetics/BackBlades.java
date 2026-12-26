package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public class BackBlades extends Module {
    public static BackBlades INSTANCE;

    private final ModeSetting mode = new ModeSetting("Mode", "Crossed", "Crossed", "Single", "DualScythe");
    private final ColorSetting color = new ColorSetting("Color", 0xFF35E0FF);
    private final ColorSetting accent = new ColorSetting("Color 2", 0xFFB34CFF);
    private final NumberSetting size = new NumberSetting("Size", 1.0, 0.8, 1.2, 0.05);
    private final NumberSetting speed = new NumberSetting("Glow Speed", 1.0, 0.2, 3.0, 0.1);
    private final BooleanSetting firstPerson = new BooleanSetting("First Person", false);

    public BackBlades() {
        super("BackBlades", "Energy blades on your back", Category.COSMETICS);
        add(mode); add(color); add(accent); add(size); add(speed); add(firstPerson);
        INSTANCE = this;
    }

    public String mode() { return String.valueOf(mode.get()); }
    public int color() { return ((Number) color.get()).intValue(); }
    public int accent() { return ((Number) accent.get()).intValue(); }
    public float size() { return ((Number) size.get()).floatValue(); }
    public float speed() { return ((Number) speed.get()).floatValue(); }
    public boolean firstPerson() { return Boolean.TRUE.equals(firstPerson.get()); }
}
