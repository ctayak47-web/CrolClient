package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public class DemonHorns extends Module {
    public static DemonHorns INSTANCE;

    private final ModeSetting mode = new ModeSetting("Mode", "Demon", "Demon", "CatEars", "Kitsune");
    private final ColorSetting color = new ColorSetting("Color", 0xFF2A2233);
    private final ColorSetting tip = new ColorSetting("Tip Color", 0xFFFF3355);
    private final ColorSetting inner = new ColorSetting("Inner Color", 0xFFFF8FC0);
    private final NumberSetting size = new NumberSetting("Size", 1.0, 0.7, 1.4, 0.05);
    private final BooleanSetting glow = new BooleanSetting("Glow", true);
    private final BooleanSetting firstPerson = new BooleanSetting("First Person", false);

    public DemonHorns() {
        super("DemonHorns", "3D horns and ears", Category.COSMETICS);
        add(mode); add(color); add(tip); add(inner); add(size); add(glow); add(firstPerson);
        INSTANCE = this;
    }

    public String mode() { return String.valueOf(mode.get()); }
    public int color() { return ((Number) color.get()).intValue(); }
    public int tip() { return ((Number) tip.get()).intValue(); }
    public int inner() { return ((Number) inner.get()).intValue(); }
    public float size() { return ((Number) size.get()).floatValue(); }
    public boolean glow() { return Boolean.TRUE.equals(glow.get()); }
    public boolean firstPerson() { return Boolean.TRUE.equals(firstPerson.get()); }
}
