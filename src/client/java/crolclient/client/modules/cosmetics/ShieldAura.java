package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public class ShieldAura extends Module {
    public static ShieldAura INSTANCE;

    private final ModeSetting mode = new ModeSetting("Mode", "HexPanels", "HexPanels", "BackShield");
    private final ColorSetting color = new ColorSetting("Color", 0xFF35E0FF);
    private final ColorSetting color2 = new ColorSetting("Color 2", 0xFF8A5CFF);
    private final NumberSetting opacity = new NumberSetting("Opacity", 0.85, 0.2, 1.0, 0.05);
    private final NumberSetting radius = new NumberSetting("Radius", 1.1, 0.85, 2.0, 0.05);
    private final NumberSetting speed = new NumberSetting("Speed", 1.0, 0.0, 3.0, 0.1);
    private final NumberSetting panels = new NumberSetting("Panels", 5, 4, 6, 1);
    private final BooleanSetting firstPerson = new BooleanSetting("First Person", false);

    public ShieldAura() {
        super("ShieldAura", "3D energy barrier", Category.COSMETICS);
        add(mode); add(color); add(color2); add(opacity); add(radius); add(speed); add(panels); add(firstPerson);
        INSTANCE = this;
    }

    public String mode() { return String.valueOf(mode.get()); }
    public int color() { return ((Number) color.get()).intValue(); }
    public int color2() { return ((Number) color2.get()).intValue(); }
    public float opacity() { return ((Number) opacity.get()).floatValue(); }
    public float radius() { return ((Number) radius.get()).floatValue(); }
    public float speed() { return ((Number) speed.get()).floatValue(); }
    public int panels() { return ((Number) panels.get()).intValue(); }
    public boolean firstPerson() { return Boolean.TRUE.equals(firstPerson.get()); }
}
