package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public class Companion extends Module {
    public static Companion INSTANCE;

    private final ModeSetting mode = new ModeSetting("Mode", "CyberDrone", "CyberDrone", "MiniAngel", "CrystalSpirit");
    private final ColorSetting color = new ColorSetting("Color", 0xFF35E0FF);
    private final ColorSetting accent = new ColorSetting("Color 2", 0xFFFFC94D);
    private final NumberSetting size = new NumberSetting("Size", 1.0, 0.6, 1.5, 0.05);
    private final NumberSetting speed = new NumberSetting("Speed", 1.0, 0.3, 2.5, 0.1);
    private final BooleanSetting rightShoulder = new BooleanSetting("Right Shoulder", true);
    private final BooleanSetting firstPerson = new BooleanSetting("First Person", false);

    public Companion() {
        super("Companion", "Floating 3D pet", Category.COSMETICS);
        add(mode); add(color); add(accent); add(size); add(speed); add(rightShoulder); add(firstPerson);
        INSTANCE = this;
    }

    public String mode() { return String.valueOf(mode.get()); }
    public int color() { return ((Number) color.get()).intValue(); }
    public int accent() { return ((Number) accent.get()).intValue(); }
    public float size() { return ((Number) size.get()).floatValue(); }
    public float speed() { return ((Number) speed.get()).floatValue(); }
    public boolean rightShoulder() { return Boolean.TRUE.equals(rightShoulder.get()); }
    public boolean firstPerson() { return Boolean.TRUE.equals(firstPerson.get()); }
}
