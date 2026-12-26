package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public class Afterimage extends Module {
    public final ModeSetting mode = new ModeSetting("Mode", "Ghost", "Ghost", "Neon", "FadeWhite");
    public final ColorSetting color = new ColorSetting("Color", 0x7A5CFF);
    public final ColorSetting color2 = new ColorSetting("Color 2", 0x22E5FF);
    public final NumberSetting interval = new NumberSetting("Interval", 0.10f, 0.05f, 0.30f, 0.01f);
    public final NumberSetting life = new NumberSetting("Life", 0.55f, 0.35f, 0.80f, 0.05f);
    public final BooleanSetting onlyMoving = new BooleanSetting("Only Moving", true);

    public Afterimage() {
        super("Afterimage", "Призрачный след за игроком", Category.RENDER);
        add(mode);
        add(color);
        add(color2);
        add(interval);
        add(life);
        add(onlyMoving);
    }

    public static Afterimage instance() {
        return ModuleManager.get(Afterimage.class);
    }
}
