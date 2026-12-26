package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public class Crown3D extends Module {
    public final ModeSetting mode = new ModeSetting("Mode", "Royal", "Royal", "Astral", "Dark");
    public final ColorSetting color = new ColorSetting("Color", 0xFFC83D);
    public final ColorSetting gemColor = new ColorSetting("Gem Color", 0xFF2D55);
    public final NumberSetting size = new NumberSetting("Size", 1.0f, 0.6f, 1.8f, 0.05f);
    public final NumberSetting height = new NumberSetting("Height", 0.05f, -0.1f, 0.5f, 0.01f);
    public final BooleanSetting firstPerson = new BooleanSetting("First Person", false);

    public Crown3D() {
        super("Crown3D", "Парящая 3D-корона над головой", Category.COSMETICS);
        add(mode);
        add(color);
        add(gemColor);
        add(size);
        add(height);
        add(firstPerson);
    }

    public static Crown3D instance() {
        return ModuleManager.get(Crown3D.class);
    }
}
