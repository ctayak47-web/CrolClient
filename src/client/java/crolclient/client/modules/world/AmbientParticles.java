package crolclient.client.modules.world;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public class AmbientParticles extends Module {
    public final ModeSetting mode = new ModeSetting("Mode", "Sakura", "Sakura", "Embers", "StarDust", "Leaves");
    public final ColorSetting color = new ColorSetting("Color", 0xFFB7D5);
    public final ColorSetting color2 = new ColorSetting("Color 2", 0xFF7A2F);
    public final NumberSetting count = new NumberSetting("Count", 90f, 10f, 250f, 5f);
    public final NumberSetting radius = new NumberSetting("Radius", 10f, 4f, 24f, 1f);
    public final NumberSetting speed = new NumberSetting("Speed", 1.0f, 0.2f, 3.0f, 0.1f);

    public AmbientParticles() {
        super("AmbientParticles", "Атмосферные 3D-частицы вокруг игрока", Category.WORLD);
        add(mode);
        add(color);
        add(color2);
        add(count);
        add(radius);
        add(speed);
    }

    public static AmbientParticles instance() {
        return ModuleManager.get(AmbientParticles.class);
    }
}
