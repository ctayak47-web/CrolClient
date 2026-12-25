package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public final class Wings extends Module {
	public static final int ANGELIC = 0, DRAGON = 1, BUTTERFLY = 2, PHOENIX = 3,
			CRYSTAL = 4, MECHANICAL = 5, FAIRY = 6, DEMON = 7;

	public static final int[] RIBS_DEFAULT = {2, 4, 7, 9, 11};
	public static final int[] RIBS_SMALL = {2, 4, 6, 8};

	private static final WingPoint[][] SHAPES = new WingPoint[8][];

	static {
		SHAPES[ANGELIC] = new WingPoint[]{
				new WingPoint(0.08f, 0.10f, 0.88f),
				new WingPoint(0.28f, 0.34f, 0.78f),
				new WingPoint(0.56f, 0.82f, 0.62f),
				new WingPoint(0.86f, 0.30f, 0.52f),
				new WingPoint(1.14f, 0.46f, 0.40f),
				new WingPoint(1.24f, 0.04f, 0.30f),
				new WingPoint(1.02f, -0.18f, 0.28f),
				new WingPoint(1.18f, -0.64f, 0.22f),
				new WingPoint(0.86f, -0.46f, 0.20f),
				new WingPoint(0.80f, -0.98f, 0.14f),
				new WingPoint(0.54f, -0.74f, 0.16f),
				new WingPoint(0.30f, -1.16f, 0.12f),
				new WingPoint(0.10f, -0.54f, 0.18f)
		};

		SHAPES[DRAGON] = new WingPoint[]{
				new WingPoint(0.10f, 0.12f, 0.90f),
				new WingPoint(0.22f, 0.40f, 0.80f),
				new WingPoint(0.48f, 0.72f, 0.65f),
				new WingPoint(0.80f, 0.60f, 0.55f),
				new WingPoint(1.10f, 0.70f, 0.42f),
				new WingPoint(1.30f, 0.30f, 0.35f),
				new WingPoint(1.20f, -0.10f, 0.30f),
				new WingPoint(1.05f, -0.50f, 0.25f),
				new WingPoint(0.70f, -0.35f, 0.22f),
				new WingPoint(0.50f, -0.70f, 0.18f),
				new WingPoint(0.20f, -0.50f, 0.15f),
				new WingPoint(0.05f, -0.30f, 0.20f)
		};

		SHAPES[BUTTERFLY] = new WingPoint[]{
				new WingPoint(0.12f, 0.15f, 0.92f),
				new WingPoint(0.30f, 0.50f, 0.85f),
				new WingPoint(0.50f, 0.90f, 0.70f),
				new WingPoint(0.70f, 0.80f, 0.60f),
				new WingPoint(0.85f, 0.55f, 0.50f),
				new WingPoint(0.75f, 0.20f, 0.45f),
				new WingPoint(0.55f, -0.15f, 0.40f),
				new WingPoint(0.40f, -0.60f, 0.30f),
				new WingPoint(0.25f, -0.85f, 0.20f),
				new WingPoint(0.12f, -0.65f, 0.25f),
				new WingPoint(0.06f, -0.35f, 0.30f)
		};

		SHAPES[PHOENIX] = new WingPoint[]{
				new WingPoint(0.10f, 0.14f, 0.90f),
				new WingPoint(0.25f, 0.45f, 0.82f),
				new WingPoint(0.52f, 0.78f, 0.68f),
				new WingPoint(0.82f, 0.50f, 0.55f),
				new WingPoint(1.15f, 0.55f, 0.42f),
				new WingPoint(1.28f, 0.15f, 0.32f),
				new WingPoint(1.20f, -0.25f, 0.28f),
				new WingPoint(1.10f, -0.55f, 0.24f),
				new WingPoint(1.25f, -0.85f, 0.18f),
				new WingPoint(0.90f, -0.65f, 0.16f),
				new WingPoint(0.60f, -0.90f, 0.14f),
				new WingPoint(0.30f, -0.70f, 0.12f),
				new WingPoint(0.08f, -0.40f, 0.16f)
		};

		SHAPES[CRYSTAL] = new WingPoint[]{
				new WingPoint(0.15f, 0.10f, 0.85f),
				new WingPoint(0.40f, 0.35f, 0.75f),
				new WingPoint(0.70f, 0.60f, 0.60f),
				new WingPoint(1.00f, 0.40f, 0.50f),
				new WingPoint(0.85f, 0.10f, 0.45f),
				new WingPoint(1.10f, -0.15f, 0.35f),
				new WingPoint(0.90f, -0.45f, 0.30f),
				new WingPoint(0.65f, -0.30f, 0.25f),
				new WingPoint(0.45f, -0.60f, 0.20f),
				new WingPoint(0.20f, -0.40f, 0.22f),
				new WingPoint(0.08f, -0.15f, 0.30f)
		};

		SHAPES[MECHANICAL] = new WingPoint[]{
				new WingPoint(0.08f, 0.08f, 0.90f),
				new WingPoint(0.20f, 0.25f, 0.82f),
				new WingPoint(0.45f, 0.40f, 0.70f),
				new WingPoint(0.70f, 0.35f, 0.58f),
				new WingPoint(0.95f, 0.25f, 0.48f),
				new WingPoint(0.90f, 0.00f, 0.40f),
				new WingPoint(1.10f, -0.15f, 0.32f),
				new WingPoint(0.80f, -0.30f, 0.28f),
				new WingPoint(0.55f, -0.20f, 0.25f),
				new WingPoint(0.40f, -0.45f, 0.20f),
				new WingPoint(0.15f, -0.30f, 0.22f),
				new WingPoint(0.05f, -0.10f, 0.28f)
		};

		SHAPES[FAIRY] = new WingPoint[]{
				new WingPoint(0.10f, 0.12f, 0.90f),
				new WingPoint(0.25f, 0.38f, 0.82f),
				new WingPoint(0.42f, 0.65f, 0.68f),
				new WingPoint(0.55f, 0.70f, 0.58f),
				new WingPoint(0.60f, 0.45f, 0.50f),
				new WingPoint(0.50f, 0.15f, 0.42f),
				new WingPoint(0.38f, -0.10f, 0.35f),
				new WingPoint(0.30f, -0.35f, 0.28f),
				new WingPoint(0.18f, -0.45f, 0.22f),
				new WingPoint(0.08f, -0.25f, 0.26f)
		};

		SHAPES[DEMON] = new WingPoint[]{
				new WingPoint(0.10f, 0.12f, 0.88f),
				new WingPoint(0.25f, 0.38f, 0.80f),
				new WingPoint(0.55f, 0.65f, 0.65f),
				new WingPoint(0.85f, 0.50f, 0.52f),
				new WingPoint(1.15f, 0.55f, 0.40f),
				new WingPoint(1.25f, 0.20f, 0.32f),
				new WingPoint(1.10f, -0.10f, 0.28f),
				new WingPoint(1.30f, -0.45f, 0.22f),
				new WingPoint(1.15f, -0.70f, 0.18f),
				new WingPoint(0.85f, -0.55f, 0.16f),
				new WingPoint(0.55f, -0.85f, 0.14f),
				new WingPoint(0.25f, -0.65f, 0.12f),
				new WingPoint(0.08f, -0.35f, 0.18f)
		};
	}

	public final ModeSetting wingType = add(new ModeSetting("Wing Type", "Angelic",
			"Angelic", "Dragon", "Butterfly", "Phoenix", "Crystal", "Mechanical", "Fairy", "Demon"));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.3, 3.0, 0.1));
	public final NumberSetting height = add(new NumberSetting("Height", 1.38, 0.8, 2.5, 0.05));
	public final NumberSetting depth = add(new NumberSetting("Depth", 0.10, 0.0, 0.5, 0.01));
	public final BooleanSetting flapping = add(new BooleanSetting("Flapping", true));
	public final NumberSetting flapStrength = add(new NumberSetting("Flap Strength", 30.0, 5.0, 60.0, 1.0));
	public final NumberSetting flapSpeed = add(new NumberSetting("Flap Speed", 3.0, 0.5, 8.0, 0.5));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.86, 0.2, 1.0, 0.05));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFFFFF));
	public final BooleanSetting firstPerson = add(new BooleanSetting("First Person", false));

	public Wings() {
		super("Wings", "Animated 3D glowing wings on back", Category.COSMETICS, false);
	}

	public static Wings instance() {
		return ModuleManager.get(Wings.class);
	}

	public static WingPoint[] getShape(String type) {
		if (type == null) return SHAPES[ANGELIC];
		return switch (type) {
			case "Dragon" -> SHAPES[DRAGON];
			case "Butterfly" -> SHAPES[BUTTERFLY];
			case "Phoenix" -> SHAPES[PHOENIX];
			case "Crystal" -> SHAPES[CRYSTAL];
			case "Mechanical" -> SHAPES[MECHANICAL];
			case "Fairy" -> SHAPES[FAIRY];
			case "Demon" -> SHAPES[DEMON];
			default -> SHAPES[ANGELIC];
		};
	}

	public static int[] getRibIndices(WingPoint[] shape) {
		return shape.length <= 10 ? RIBS_SMALL : RIBS_DEFAULT;
	}

	public static final class WingPoint {
		public final float x, y, alphaMul;

		public WingPoint(float x, float y, float alphaMul) {
			this.x = x;
			this.y = y;
			this.alphaMul = alphaMul;
		}
	}
}
