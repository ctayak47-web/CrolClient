package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public class SwordTrail extends Module {
    public final ModeSetting mode = new ModeSetting("Mode", "Katana", "Katana", "Flame", "Neon");
    public final ColorSetting color = new ColorSetting("Color", 0x55CCFF);
    public final ColorSetting color2 = new ColorSetting("Color 2", 0xC455FF);
    public final NumberSetting size = new NumberSetting("Size", 1.0f, 0.5f, 2.0f, 0.05f);
    public final NumberSetting alpha = new NumberSetting("Alpha", 0.85f, 0.1f, 1.0f, 0.05f);
    public final BooleanSetting onlyWeapons = new BooleanSetting("Only Weapons", true);

    public SwordTrail() {
        super("SwordTrail", "3D-шлейф взмаха оружием", Category.RENDER);
        add(mode);
        add(color);
        add(color2);
        add(size);
        add(alpha);
        add(onlyWeapons);
    }

    public static SwordTrail instance() {
        return ModuleManager.get(SwordTrail.class);
    }
}
