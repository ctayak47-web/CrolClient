package crolclient.client.modules;

import crolclient.client.hud.HudManager;
import crolclient.client.modules.impl.cosmetics.CosmeticsCatalogModule;
import crolclient.client.modules.impl.cosmetics.CustomCapeModule;
import crolclient.client.modules.impl.cosmetics.GraffitiModule;
import crolclient.client.modules.impl.cosmetics.ItemSkinsModule;
import crolclient.client.modules.impl.cosmetics.PetModule;
import crolclient.client.modules.impl.cosmetics.WingsModule;
import crolclient.client.modules.impl.hud.ArmorHudModule;
import crolclient.client.modules.impl.utility.AutoSprintModule;
import crolclient.client.modules.impl.utility.PingMeterModule;
import crolclient.client.modules.impl.utility.SessionStatsModule;
import crolclient.client.modules.impl.hud.ArrayListModule;
import crolclient.client.modules.impl.hud.CleanChatModule;
import crolclient.client.modules.impl.hud.CommandBindModule;
import crolclient.client.modules.impl.hud.CooldownsModule;
import crolclient.client.modules.impl.hud.CoordinatesModule;
import crolclient.client.modules.impl.hud.DeathCoordsModule;
import crolclient.client.modules.impl.hud.HPAlertModule;
import crolclient.client.modules.impl.hud.SaturationBarModule;
import crolclient.client.modules.impl.hud.DynamicIslandModule;
import crolclient.client.modules.impl.hud.GuiToggleButtonModule;
import crolclient.client.modules.impl.hud.KeystrokesModule;
import crolclient.client.modules.impl.hud.PotionsModule;
import crolclient.client.modules.impl.hud.WatermarkModule;
import crolclient.client.modules.impl.media.MediaModule;
import crolclient.client.modules.impl.render.AspectRatioModule;
import crolclient.client.modules.impl.render.AuraModule;
import crolclient.client.modules.impl.render.BlockOutlineModule;
import crolclient.client.modules.impl.render.ChinaHatModule;
import crolclient.client.modules.impl.render.CrosshairModule;
import crolclient.client.modules.impl.render.FakePlayerModule;
import crolclient.client.modules.impl.render.FullbrightModule;
import crolclient.client.modules.impl.render.HitBubbleModule;
import crolclient.client.modules.impl.render.HitColorModule;
import crolclient.client.modules.impl.render.TNTTimerModule;
import crolclient.client.modules.impl.render.HitParticlesModule;
import crolclient.client.modules.impl.render.JumpCircleModule;
import crolclient.client.modules.impl.render.KillEffectModule;
import crolclient.client.modules.impl.render.SwingAnimationsModule;
import crolclient.client.modules.impl.render.TargetESPModule;
import crolclient.client.modules.impl.render.TotemEffectModule;
import crolclient.client.modules.impl.render.TrailsModule;
import crolclient.client.modules.impl.render.ViewModelModule;
import crolclient.client.modules.impl.render.ZoomModule;
import crolclient.client.modules.impl.world.AmbientParticlesModule;
import crolclient.client.modules.impl.world.ColorGradingModule;
import crolclient.client.modules.impl.world.WaypointsModule;
import crolclient.client.modules.impl.world.CustomSkyModule;
import crolclient.client.modules.impl.world.FogModule;
import crolclient.client.modules.impl.world.TimeChangerModule;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class ModuleManager {
	private static final List<Module> MODULES = new ArrayList<>();
	private static final List<Module> VIEW = Collections.unmodifiableList(MODULES);

	private ModuleManager() {
	}

	public static void init() {
		MODULES.clear();
		HudManager.clear();
		// HUD
		register(new GuiToggleButtonModule());
		register(new DynamicIslandModule());
		register(new WatermarkModule());
		register(new KeystrokesModule());
		register(new ArmorHudModule());
		register(new CleanChatModule());
		register(new CommandBindModule());
		register(new CoordinatesModule());
		register(new PotionsModule());
		register(new ArrayListModule());
		register(new DeathCoordsModule());
		register(new HPAlertModule());
		register(new SaturationBarModule());
		register(new CooldownsModule());
		// RENDER
		register(new JumpCircleModule());
		register(new TrailsModule());
		register(new TargetESPModule());
		register(new HitParticlesModule());
		register(new HitColorModule());
		register(new TotemEffectModule());
		register(new KillEffectModule());
		register(new SwingAnimationsModule());
		register(new ViewModelModule());
		register(new ZoomModule());
		register(new AspectRatioModule());
		register(new ChinaHatModule());
		register(new AuraModule());
		register(new BlockOutlineModule());
		register(new CrosshairModule());
		register(new HitBubbleModule());
		register(new WingsModule());
		register(new PetModule());
		register(new CustomCapeModule());
		register(new CosmeticsCatalogModule());
		register(new GraffitiModule());
		register(new ItemSkinsModule());
		register(new AutoSprintModule());
		register(new SessionStatsModule());
		register(new PingMeterModule());
		register(new TNTTimerModule());
		register(new FullbrightModule());
		register(new FakePlayerModule());
		// WORLD
		register(new ColorGradingModule());
		register(new CustomSkyModule());
		register(new FogModule());
		register(new TimeChangerModule());
		register(new AmbientParticlesModule());
		register(new WaypointsModule());
		// MEDIA
		register(new MediaModule());
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			for (Module module : MODULES) {
				module.tick();
			}
		});
	}

	public static void register(Module module) {
		MODULES.add(module);
		MODULES.sort(Comparator.comparing((Module m) -> m.category.ordinal()).thenComparing(m -> m.name.toLowerCase()));
	}

	public static List<Module> all() {
		return VIEW;
	}

	public static List<Module> of(Category category) {
		List<Module> out = new ArrayList<>();
		for (Module module : MODULES) {
			if (module.category == category) {
				out.add(module);
			}
		}
		return out;
	}

	public static <T extends Module> T get(Class<T> type) {
		for (Module module : MODULES) {
			if (module.getClass() == type) {
				return type.cast(module);
			}
		}
		return null;
	}
}
