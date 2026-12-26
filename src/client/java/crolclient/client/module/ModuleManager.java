package crolclient.client.module;

import crolclient.client.modules.cosmetics.*;
import crolclient.client.modules.hud.*;
import crolclient.client.modules.media.*;
import crolclient.client.modules.render.*;
import crolclient.client.modules.utility.*;
import crolclient.client.modules.world.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class ModuleManager {
	private static final List<Module> MODULES = new ArrayList<>();
	private static final List<Module> VIEW = Collections.unmodifiableList(MODULES);
	private static boolean initialized;

	private ModuleManager() {
	}

	public static void init() {
		if (initialized) return;
		initialized = true;

		// HUD (8)
		register(new GuiToggleButtonHud());
		register(new DynamicIslandHud());
		register(new WatermarkHud());
		register(new KeystrokesHud());
		register(new ArmorHud());
		register(new TargetHud());
		register(new CleanChat());
		register(new Crosshair());
		register(new PotionsHud());
		register(new CoordsHud());
		register(new GpsOrbit());
		register(new ArrayListHud());
		register(new DurabilityAlert());

		// RENDER (16)
		register(new JumpCircle());
		register(new Trails());
		register(new TargetESP());
		register(new TotemEffect());
		register(new KillEffect());
		register(new SwingAnimations());
		register(new ViewModel());
		register(new Zoom());
		register(new AspectRatio());
		register(new CameraTweaks());
		register(new Fullbright());
		register(new FakePlayer());
		register(new Predictions());
		register(new HitBubbles());
		register(new DamageNumbers());
		register(new Footprints());
		register(new HitboxVisualizer());
		register(new ProjectileWarning());
		register(new HitColor());
		register(new LandingImpact());
		register(new SpeedLines());
		register(new SwordTrail());
		register(new Afterimage());

		// WORLD (6)
		register(new ColorGrading());
		register(new CustomSky());
		register(new Fog());
		register(new TimeChanger());
		register(new ItemPhysics());
		register(new BlockOutline());
		register(new Snowfall());
		register(new Fireflies());
		register(new Aurora());
		register(new ShootingStars());
		register(new AmbientParticles());

		// COSMETICS (5)
		register(new ChinaHat());
		register(new Wings());
		register(new Aura());
		register(new ItemSkins());
		register(new Halo());
		register(new Cape3D());
		register(new Orbitals());
		register(new BackBlades());
		register(new DemonHorns());
		register(new Companion());
		register(new ShieldAura());
		register(new CustomArmor());
		register(new Crown3D());

		// UTILITY (6)
		register(new CommandBind());
		register(new AutoSprint());
		register(new AutoRespawn());
		register(new LockSlot());
		register(new NoOverlay());
		register(new StreamerHide());
		register(new FastSwap());
		register(new AutoGG());

		// MEDIA (2)
		register(new MediaPlayerModule());
		register(new SkyLyricsModule());
		register(new Playlist());
	}

	private static void register(Module module) {
		MODULES.add(module);
	}

	public static List<Module> all() { return VIEW; }

	public static List<Module> byCategory(Category category) {
		List<Module> out = new ArrayList<>();
		for (Module m : MODULES) {
			if (m.category == category) out.add(m);
		}
		return out;
	}

	public static List<Module> search(Category category, String query) {
		String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		List<Module> out = new ArrayList<>();
		for (Module m : MODULES) {
			if (category != null && q.isEmpty() && m.category != category) continue;
			if (!q.isEmpty()) {
				if (!m.name.toLowerCase(Locale.ROOT).contains(q) && !m.description.toLowerCase(Locale.ROOT).contains(q)) {
					continue;
				}
			}
			out.add(m);
		}
		return out;
	}

	@SuppressWarnings("unchecked")
	public static <T extends Module> T get(Class<T> type) {
		for (Module m : MODULES) {
			if (type.isInstance(m)) return (T) m;
		}
		return null;
	}

	public static void tickAll() {
		for (Module m : MODULES) {
			if (m.enabled) {
				try {
					m.onTick();
				} catch (Throwable ignored) {
				}
			}
		}
	}
}
