package crolclient.client.modules;

import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

/**
 * Единственное место, где читаются значения настроек.
 * Если в вашем API геттер называется не get(), правьте только эти 4 строки.
 */
public final class CrolCfg {
    private CrolCfg() {}

    public static boolean bool(BooleanSetting s) { return s.get(); }

    public static float num(NumberSetting s) { return ((Number) s.get()).floatValue(); }

    public static String mode(ModeSetting s) { return String.valueOf(s.get()); }

    /** Всегда непрозрачный ARGB: альфой управляет рендер. */
    public static int color(ColorSetting s) { return 0xFF000000 | (((Number) s.get()).intValue() & 0xFFFFFF); }
}
