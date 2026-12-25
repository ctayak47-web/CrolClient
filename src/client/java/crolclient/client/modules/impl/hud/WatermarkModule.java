package crolclient.client.modules.impl.hud;

import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.render.font.Text;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.Ids;
import crolclient.client.util.RollingText;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Top-left watermark: logo, FPS, Ping, TPS, Coords, Memory with dividers, glow and RollingText. */
public final class WatermarkModule extends Module {
	public final BooleanSetting logo = add(new BooleanSetting("Logo", true));
	public final BooleanSetting fps = add(new BooleanSetting("FPS", true));
	public final BooleanSetting ping = add(new BooleanSetting("Ping", true));
	public final BooleanSetting tps = add(new BooleanSetting("TPS", true));
	public final BooleanSetting coords = add(new BooleanSetting("Coords", false));
	public final BooleanSetting memory = add(new BooleanSetting("Memory", false));
	public final BooleanSetting dividers = add(new BooleanSetting("Dividers", true));
	public final BooleanSetting glow = add(new BooleanSetting("Glow", true));
	public final WatermarkHud watermark;

	public WatermarkModule() {
		super("Watermark", "Top-left client watermark", Category.HUD);
		this.watermark = new WatermarkHud(this);
		HudManager.register(watermark);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	public static WatermarkModule instance() {
		return crolclient.client.modules.ModuleManager.get(WatermarkModule.class);
	}

	public static final class WatermarkHud extends HudElement {
		private static final float H = 22f;
		private static final float VALUE_SIZE = 6.6f;
		private static final float LABEL_SIZE = 6.0f;
		private static final float BRAND_SIZE = 7.4f;
		private final RollingText rFps = new RollingText();
		private final RollingText rPing = new RollingText();
		private final RollingText rTps = new RollingText();
		private final RollingText rCoords = new RollingText();
		private final RollingText rMem = new RollingText();
		private float measuredW = 160f;
		private long lastGameTime = -1;
		private long lastTimeNs = System.nanoTime();
		private float tpsValue = 20f;
		private int pingValue;

		public WatermarkHud(WatermarkModule module) {
			super("watermark", module, 8f, 34f);
		}

		@Override
		public float width() {
			return measuredW;
		}

		@Override
		public float height() {
			return H;
		}

		@Override
		public void render(GuiGraphics g, float alpha) {
			WatermarkModule m = (WatermarkModule) module;
			Minecraft mc = mc();
			float dt = HudManager.dt();
			if (mc.player == null || mc.level == null) {
				return;
			}
			// TPS from game time delta
			long now = System.nanoTime();
			long gt = mc.level.getGameTime();
			if (lastGameTime >= 0) {
				long dgt = gt - lastGameTime;
				float real = (float) Math.max(0.05, (now - lastTimeNs) / 1e9);
				float t = Math.min(20f, (float) (dgt / real));
				tpsValue += (t - tpsValue) * Math.min(1f, real * 3f);
			}
			lastGameTime = gt;
			lastTimeNs = now;

			pingValue = 0;
			try {
				if (mc.getConnection() != null) {
					var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
					if (info != null) {
						pingValue = info.getLatency();
					}
				}
			} catch (Throwable ignored) {
			}

			// Update RollingText BEFORE measuring so measuredW matches the exact rendered width.
			String fpsStr = String.valueOf(Math.max(0, mc.getFps()));
			String pingStr = String.valueOf(pingValue);
			String tpsStr = String.format(Locale.ROOT, "%.1f", tpsValue);
			String coordStr = String.format(Locale.ROOT, "%d %d %d", (int) mc.player.getX(), (int) mc.player.getY(), (int) mc.player.getZ());
			Runtime rt = Runtime.getRuntime();
			long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
			String memStr = usedMb + "M";

			if (m.fps.get()) {
				rFps.set(fpsStr);
				rFps.update(dt);
			}
			if (m.ping.get()) {
				rPing.set(pingStr);
				rPing.update(dt);
			}
			if (m.tps.get()) {
				rTps.set(tpsStr);
				rTps.update(dt);
			}
			if (m.coords.get()) {
				rCoords.set(coordStr);
				rCoords.update(dt);
			}
			if (m.memory.get()) {
				rMem.set(memStr);
				rMem.update(dt);
			}

			float gap = 8f;
			float divAdvance = m.dividers.get() ? 7f : gap;
			float padX = 10f;
			float w = padX;
			boolean hasPrev = false;

			if (m.logo.get()) {
				w += 17f + Text.width("CrolClient", BRAND_SIZE) + 2f;
				hasPrev = true;
			}
			if (m.fps.get()) {
				if (hasPrev) w += divAdvance;
				w += 13f + Math.max(rFps.width(VALUE_SIZE), Text.width(fpsStr, VALUE_SIZE)) + 2.5f + Text.width("fps", LABEL_SIZE) + 2f;
				hasPrev = true;
			}
			if (m.ping.get()) {
				if (hasPrev) w += divAdvance;
				w += 13f + Math.max(rPing.width(VALUE_SIZE), Text.width(pingStr, VALUE_SIZE)) + 2f + Text.width("ms", LABEL_SIZE) + 2f;
				hasPrev = true;
			}
			if (m.tps.get()) {
				if (hasPrev) w += divAdvance;
				w += 13f + Math.max(rTps.width(VALUE_SIZE), Text.width(tpsStr, VALUE_SIZE)) + 2f + Text.width("tps", LABEL_SIZE) + 2f;
				hasPrev = true;
			}
			if (m.coords.get()) {
				if (hasPrev) w += divAdvance;
				w += 13f + Math.max(rCoords.width(VALUE_SIZE), Text.width(coordStr, VALUE_SIZE)) + 2f;
				hasPrev = true;
			}
			if (m.memory.get()) {
				if (hasPrev) w += divAdvance;
				w += 13f + Math.max(rMem.width(VALUE_SIZE), Text.width(memStr, VALUE_SIZE)) + 2f;
			}
			w += padX;
			measuredW = Math.max(84f, w);

			if (m.glow.get()) {
				Draw.glow(g, 0f, 0f, measuredW, H, H * 0.5f, Theme.accent(0.4f), 0.22f * alpha);
			}
			Draw.panel(g, 0f, 0f, measuredW, H, corner(H), alpha);

			float cy = H * 0.5f;
			float x = padX;
			int tc = Theme.withAlpha(Theme.textRgb(), alpha);
			int dc = Theme.withAlpha(Theme.textDimRgb(), alpha);
			hasPrev = false;

			if (m.logo.get()) {
				Draw.image(g, Ids.id("textures/ui/logo.png"), x, cy - 6.5f, 13f, 13f, 4f, Theme.withAlpha(0xFFFFFF, alpha));
				x += 17f;
				Text.draw(g, "CrolClient", x, cy - 0.45f * BRAND_SIZE, BRAND_SIZE, tc);
				x += Text.width("CrolClient", BRAND_SIZE) + 2f;
				hasPrev = true;
			}
			if (m.fps.get()) {
				if (hasPrev) x = sep(g, x, cy, m.dividers.get(), gap, alpha);
				Draw.image(g, Ids.id("textures/ui/widgets/icons/fps.png"), x, cy - 5.5f, 11f, 11f, 3f, Theme.withAlpha(Theme.accentEnd(), alpha));
				x += 13f;
				rFps.draw(g, x, cy, VALUE_SIZE, tc);
				x += Math.max(rFps.width(VALUE_SIZE), Text.width(fpsStr, VALUE_SIZE)) + 2.5f;
				Text.draw(g, "fps", x, cy - 0.45f * LABEL_SIZE, LABEL_SIZE, dc);
				x += Text.width("fps", LABEL_SIZE) + 2f;
				hasPrev = true;
			}
			if (m.ping.get()) {
				if (hasPrev) x = sep(g, x, cy, m.dividers.get(), gap, alpha);
				Draw.image(g, Ids.id("textures/ui/widgets/icons/ping.png"), x, cy - 5.5f, 11f, 11f, 3f, Theme.withAlpha(Theme.accentEnd(), alpha));
				x += 13f;
				rPing.draw(g, x, cy, VALUE_SIZE, tc);
				x += Math.max(rPing.width(VALUE_SIZE), Text.width(pingStr, VALUE_SIZE)) + 2f;
				Text.draw(g, "ms", x, cy - 0.45f * LABEL_SIZE, LABEL_SIZE, dc);
				x += Text.width("ms", LABEL_SIZE) + 2f;
				hasPrev = true;
			}
			if (m.tps.get()) {
				if (hasPrev) x = sep(g, x, cy, m.dividers.get(), gap, alpha);
				Draw.image(g, Ids.id("textures/ui/widgets/icons/tps.png"), x, cy - 5.5f, 11f, 11f, 3f, Theme.withAlpha(Theme.accentEnd(), alpha));
				x += 13f;
				rTps.draw(g, x, cy, VALUE_SIZE, tc);
				x += Math.max(rTps.width(VALUE_SIZE), Text.width(tpsStr, VALUE_SIZE)) + 2f;
				Text.draw(g, "tps", x, cy - 0.45f * LABEL_SIZE, LABEL_SIZE, dc);
				x += Text.width("tps", LABEL_SIZE) + 2f;
				hasPrev = true;
			}
			if (m.coords.get()) {
				if (hasPrev) x = sep(g, x, cy, m.dividers.get(), gap, alpha);
				Draw.image(g, Ids.id("textures/ui/widgets/icons/coords.png"), x, cy - 5.5f, 11f, 11f, 3f, Theme.withAlpha(Theme.accentEnd(), alpha));
				x += 13f;
				rCoords.draw(g, x, cy, VALUE_SIZE, tc);
				x += Math.max(rCoords.width(VALUE_SIZE), Text.width(coordStr, VALUE_SIZE)) + 2f;
				hasPrev = true;
			}
			if (m.memory.get()) {
				if (hasPrev) x = sep(g, x, cy, m.dividers.get(), gap, alpha);
				Draw.image(g, Ids.id("textures/ui/widgets/icons/memory.png"), x, cy - 5.5f, 11f, 11f, 3f, Theme.withAlpha(Theme.accentEnd(), alpha));
				x += 13f;
				rMem.draw(g, x, cy, VALUE_SIZE, tc);
			}
		}

		private float sep(GuiGraphics g, float x, float cy, boolean drawLine, float gap, float alpha) {
			if (drawLine) {
				Draw.fill(g, x + 2.6f, cy - 5f, 0.8f, 10f, 0.4f, Theme.withAlpha(0xFFFFFF, 0.14f * alpha));
				return x + 7f;
			}
			return x + gap;
		}
	}
}
