package crolclient.client.modules.impl.hud;

import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.render.font.Text;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

/**
 * ArrayList: clean sorted list of active modules tinted with the theme gradient
 * (adapted from angelvisuals & Svintus).
 */
public final class ArrayListModule extends Module {
	public final BooleanSetting showHud = add(new BooleanSetting("Include HUD", false));
	public final BooleanSetting sideBar = add(new BooleanSetting("Accent Bar", true));
	public final ArrayListHud hud;

	public ArrayListModule() {
		super("ArrayList", "Sorted list of active modules", Category.HUD);
		this.hud = new ArrayListHud(this);
		HudManager.register(hud);
	}

	public static ArrayListModule instance() {
		return ModuleManager.get(ArrayListModule.class);
	}

	public static final class ArrayListHud extends HudElement {
		private static final float FONT = 7.6f;
		private static final float ROW_H = 12.5f;
		private static final float PAD_X = 6.0f;
		private float measuredW = 84f;
		private float measuredH = 24f;

		public ArrayListHud(ArrayListModule m) {
			super("array_list", m, 520f, 128f);
		}

		@Override
		public float width() {
			return measuredW;
		}

		@Override
		public float height() {
			return measuredH;
		}

		@Override
		public void render(GuiGraphics g, float alpha) {
			ArrayListModule self = (ArrayListModule) module;
			boolean includeHud = self.showHud.get();
			boolean bar = self.sideBar.get();

			List<Module> active = new ArrayList<>();
			for (Module mod : ModuleManager.all()) {
				if (!mod.enabled || mod == self) {
					continue;
				}
				if (!includeHud && mod.category == Category.HUD) {
					continue;
				}
				active.add(mod);
			}
			if (active.isEmpty()) {
				measuredW = 64f;
				measuredH = 14f;
				return;
			}
			active.sort(Comparator.comparingDouble((Module m) -> Text.width(m.name, FONT)).reversed());

			float maxW = 48f;
			for (Module mod : active) {
				float w = Text.width(mod.name, FONT);
				if (w > maxW) maxW = w;
			}
			measuredW = maxW + PAD_X * 2f + (bar ? 3f : 0f);
			measuredH = active.size() * ROW_H;

			for (int i = 0; i < active.size(); i++) {
				Module mod = active.get(i);
				float tw = Text.width(mod.name, FONT);
				float rw = tw + PAD_X * 2f;
				float rx = measuredW - rw - (bar ? 2.5f : 0f);
				float ry = i * ROW_H;
				float phase = active.size() <= 1 ? 0f : i / (float) (active.size() - 1);
				int accent = Theme.accent(phase * 0.85f);

				Draw.panel(g, rx, ry, rw, ROW_H - 1.0f, 3.0f, alpha * 0.85f);
				if (bar) {
					SdfRenderer.rect(g, measuredW - 2.0f, ry + 1.0f, 2.0f, ROW_H - 3.0f, 1.0f, Theme.withAlpha(accent, alpha));
				}
				Text.draw(g, mod.name, rx + PAD_X, ry + 2.4f, FONT, Theme.withAlpha(accent, alpha));
			}
		}
	}
}
