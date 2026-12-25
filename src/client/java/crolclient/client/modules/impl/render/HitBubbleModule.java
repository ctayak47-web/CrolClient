package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.ColorSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.render.WorldFx;
import crolclient.client.theme.Theme;
import crolclient.client.util.Ids;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;

/**
 * HitBubble: spawns an expanding translucent bubble ring at the entity impact point
 * using the bundled hitbubble.png particle texture. Inspired by srcxueta's HitBubbleModule.
 */
public final class HitBubbleModule extends Module {
	public final BooleanSetting useTheme = add(new BooleanSetting("Theme Color", true));
	public final ColorSetting color = add(new ColorSetting("Color", 0x38BDF8), () -> !useTheme.get());
	public final NumberSetting size = add(new NumberSetting("Size", 1.8, 0.8, 3.8, 0.1));
	public final NumberSetting duration = add(new NumberSetting("Duration", 0.45, 0.2, 1.0, 0.05));

	private static final Identifier TEX_BUBBLE = Ids.id("textures/particles/hitbubble.png");

	public HitBubbleModule() {
		super("HitBubble", "Expanding bubble ring on hit", Category.RENDER);
	}

	public static HitBubbleModule instance() {
		return ModuleManager.get(HitBubbleModule.class);
	}

	public void onHit(LivingEntity target) {
		if (!enabled || target == null) {
			return;
		}
		int rgb = useTheme.get() ? Theme.accentEnd() : color.getRgb();
		float endSize = size.getFloat();
		float life = duration.getFloat();
		double y = target.getY() + target.getBbHeight() * 0.55;
		WorldFx.spawnRing(target.getX(), y, target.getZ(), life, 0.35f, endSize, TEX_BUBBLE, rgb);
	}
}
