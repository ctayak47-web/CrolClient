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
			super("watermark", module, 8f, 30f);
		}

		@Override
		public float width() {
			return measuredW;
		}

		@Override
		public float height() {
			return H;
		}

		private float valueSize() {
			return 6.6f;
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

			float vs = valueSize();
			float fpsW = m.fps.get() ? 14f + Text.width(String.valueOf(Math.max(0, mc.getFps())), vs) + 4f + Text.width("fps", vs) : 0f;
			float pingW = m.ping.get() ? 14f + Text.width(pingValue + "ms", vs) : 0f;
			float tpsW = m.tps.get() ? 14f + Text.width(String.format(Locale.ROOT, "%.1f", tpsValue), vs) + 2f + Text.width("tps", vs) : 0f;
			String coordStr = String.format(Locale.ROOT, "%d %d %d", (int) mc.player.getX(), (int) mc.player.getY(), (int) mc.player.getZ());
			float coordsW = m.coords.get() ? 14f + Text.width(coordStr, vs) : 0f;
			Runtime rt = Runtime.getRuntime();
			long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
			String memStr = usedMb + "M";
			float memW = m.memory.get() ? 14f + Text.width(memStr, vs) : 0f;

			float brandW = 0f;
			if (m.logo.get()) {
				brandW = 18f + Text.width("CrolClient", 7.4f);
			}
			float gap = 8f;
			float divW = m.dividers.get() ? 9f : 5f;
			float total = 10f + brandW;
			int segs = 0;
			total += fpsW + pingW + tpsW + coordsW + memW + (segs = (m.fps.get() ? 1 : 0) + (m.ping.get() ? 1 : 0) + (m.tps.get() ? 1 : 0) + (m.coords.get() ? 1 : 0) + (m.memory.get() ? 1 : 0)) * (m.dividers.get() ? 0f : gap);
			// every segment already carries a trailing gap of 8 in its width budget below
			total = 10f + (brandW > 0f ? brandW + divW : 4f) + (fpsW > 0f ? fpsW + divW : 0f) + (pingW > 0f ? pingW + divW : 0f) + (tpsW > 0f ? tpsW + divW : 0f)
				+ (coordsW > 0f ? coordsW + divW : 0f) + (memW > 0f ? memW + divW : 0f) + 6f;
			measuredW = Math.max(80f, total);

			if (m.glow.get()) {
				Draw.glow(g, 0f, 0f, measuredW, H, H * 0.5f, Theme.accent(0.4f), 0.22f * alpha);
			}
			Draw.panel(g, 0f, 0f, measuredW, H, corner(H), alpha);
			float cy = H * 0.5f;
			float x = 10f;
			int tc = Theme.withAlpha(Theme.textRgb(), alpha);
			int dc = Theme.withAlpha(Theme.textDimRgb(), alpha);

			if (m.logo.get()) {
				Draw.image(g, Ids.id("textures/ui/logo.png"), x, cy - 6.5f, 13f, 13f, 4f, Theme.withAlpha(0xFFFFFF, alpha));
				x += 17f;
				Text.draw(g, "CrolClient", x, cy - 0.45f * 7.4f, 7.4f, tc);
				x += Text.width("CrolClient", 7.4f) + 3f;
				if (m.dividers.get()) {
					x = divider(g, x + 2f, cy, alpha);
				} else {
					x += 4f;
				}
			}
			if (m.fps.get()) {
				rFps.set(String.valueOf(Math.max(0, mc.getFps())));
				rFps.update(dt);
				Draw.image(g, Ids.id("textures/ui/widgets/icons/fps.png"), x, cy - 5.5f, 11f, 11f, 3f, Theme.withAlpha(Theme.accentEnd(), alpha));
				x += 13f;
				rFps.draw(g, x, cy, vs, tc);
				x += rFps.width(vs) + 2.5f;
				Text.draw(g, "fps", x, cy - 0.45f * 6f, 6f, dc);
				x += Text.width("fps", 6f) + 3f;
				x = m.dividers.get() ? divider(g, x + 1f, cy, alpha) : x + gap - 3f;
			}
			if (m.ping.get()) {
				rPing.set(String.valueOf(pingValue));
				rPing.update(dt);
				Draw.image(g, Ids.id("textures/ui/widgets/icons/ping.png"), x, cy - 5.5f, 11f, 11f, 3f, Theme.withAlpha(Theme.accentEnd(), alpha));
				x += 13f;
				rPing.draw(g, x, cy, vs, tc);
				x += rPing.width(vs) + 1.5f;
				Text.draw(g, "ms", x, cy - 0.45f * 6f, 6f, dc);
				x += Text.width("ms", 6f) + 3f;
				x = m.dividers.get() ? divider(g, x + 1f, cy, alpha) : x + gap - 3f;
			}
			if (m.tps.get()) {
				rTps.set(String.format(Locale.ROOT, "%.1f", tpsValue));
				rTps.update(dt);
				Draw.image(g, Ids.id("textures/ui/widgets/icons/tps.png"), x, cy - 5.5f, 11f, 11f, 3f, Theme.withAlpha(Theme.accentEnd(), alpha));
				x += 13f;
				rTps.draw(g, x, cy, vs, tc);
				x += rTps.width(vs) + 1.5f;
				Text.draw(g, "tps", x, cy - 0.45f * 6f, 6f, dc);
				x += Text.width("tps", 6f) + 3f;
				x = m.dividers.get() ? divider(g, x + 1f, cy, alpha) : x + gap - 3f;
			}
			if (m.coords.get()) {
				rCoords.set(coordStr);
				rCoords.update(dt);
				Draw.image(g, Ids.id("textures/ui/widgets/icons/coords.png"), x, cy - 5.5f, 11f, 11f, 3f, Theme.withAlpha(Theme.accentEnd(), alpha));
				x += 13f;
				rCoords.draw(g, x, cy, vs, tc);
				x += rCoords.width(vs) + 3f;
				x = m.dividers.get() ? divider(g, x + 1f, cy, alpha) : x + gap - 3f;
			}
			if (m.memory.get()) {
				rMem.set(memStr);
				rMem.update(dt);
				Draw.image(g, Ids.id("textures/ui/widgets/icons/memory.png"), x, cy - 5.5f, 11f, 11f, 3f, Theme.withAlpha(Theme.accentEnd(), alpha));
				x += 13f;
				rMem.draw(g, x, cy, vs, tc);
				x += rMem.width(vs) + 3f;
			}
		}

		private float divider(GuiGraphics g, float x, float cy, float alpha) {
			Draw.fill(g, x, cy - 5f, 0.8f, 10f, 0.4f, Theme.withAlpha(0xFFFFFF, 0.14f * alpha));
			return x + 5f;
		}
	}
}
