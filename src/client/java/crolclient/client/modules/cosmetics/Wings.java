package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.modules.CrolCfg;

public class Wings extends Module {
    private static Wings instance;

    public static Wings instance() {
        if (instance == null) new Wings();
        return instance;
    }

    /* Перьевые крылья: точки костяка {наружу, вверх} от плеча. */
    public static final float[][] ANGELIC = {{0f, 0f}, {0.28f, 0.26f}, {0.62f, 0.34f}, {0.98f, 0.16f}};
    public static final float[][] PHOENIX = {{0f, 0f}, {0.24f, 0.32f}, {0.64f, 0.54f}, {1.08f, 0.52f}};
    /* Перепончатые: плечо, локоть, запястье. */
    public static final float[][] DRAGON = {{0f, 0f}, {0.32f, 0.30f}, {0.64f, 0.50f}};
    /* Бабочка: замкнутый контур, веер из плеча. */
    public static final float[][] BUTTERFLY = {
            {0.22f, 0.42f}, {0.62f, 0.66f}, {0.96f, 0.56f}, {0.94f, 0.28f}, {0.70f, 0.08f},
            {0.36f, 0.00f}, {0.62f, -0.20f}, {0.62f, -0.48f}, {0.40f, -0.62f}, {0.14f, -0.34f}};
    /* Пальцы из запястья: {угол в градусах, длина}. */
    public static final float[][] RIBS_DEFAULT = {{25f, 0.55f}, {-12f, 0.72f}, {-48f, 0.74f}, {-86f, 0.70f}};
    public static final float[][] RIBS_SMALL = {{15f, 0.38f}, {-35f, 0.48f}, {-85f, 0.45f}};

    private final ModeSetting type;
    private final ColorSetting color, color2;
    private final NumberSetting size, speed;

    public Wings() {
        super("Wings", "Объёмные крылья", Category.COSMETICS);
        add(type = new ModeSetting("Type", "Angelic", "Angelic", "Dragon", "Butterfly", "Phoenix"));
        add(color = new ColorSetting("Color", 0xFFF2F6FF));
        add(color2 = new ColorSetting("Color2", 0xFF8FB8FF));
        add(size = new NumberSetting("Size", 1.0, 0.6, 1.6, 0.05));
        add(speed = new NumberSetting("Speed", 1.0, 0.2, 3.0, 0.1));
        instance = this;
    }

    public static float[][] getShape(String type) {
        if (type == null) return ANGELIC;
        switch (type.toUpperCase(java.util.Locale.ROOT)) {
            case "DRAGON": return DRAGON;
            case "BUTTERFLY": return BUTTERFLY;
            case "PHOENIX": return PHOENIX;
            default: return ANGELIC;
        }
    }

    public String type() { return CrolCfg.mode(type); }
    public float size() { return CrolCfg.num(size); }
    public float speed() { return CrolCfg.num(speed); }
    public int color() { return CrolCfg.color(color); }
    public int color2() { return CrolCfg.color(color2); }
}
