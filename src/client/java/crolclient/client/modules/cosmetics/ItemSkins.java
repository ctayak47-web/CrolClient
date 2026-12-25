package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.ModeSetting;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ItemSkins extends Module {
	private static final String[] SWORDS = new String[]{
		"None", "abominableblade", "abominablegreatsaber", "abominablescythe", "aciddemon", "amethyst_shuriken", "ancient_royal_great_sword", "aquantic_sacred_blade", "aquantictrident", "arcanethyst", "ashura_blade", "awakened_lichblade", "bloodedge", "bloodydeath", "bramblethorn", "brimstone_claymore", "cariansword", "chrono_blade", "corruptedmythicblade", "creationsplitter", "crescentrose", "cyberkatana", "cybermantisblade", "cybernetickatana", "cyberneticknife", "cyberneticsawblade", "cybersword", "dainsleif", "dark_blade", "dark_cleaver", "death_knight_dagger", "death_knight_sword", "demigodsunholyblade", "demigodsunholyhalberd", "demonicblade", "demoniccleaver", "demonlordsgreataxe", "demonlordsword", "divine_justice", "divine_reaper", "divineaxerhitta", "divinepunisher", "dragonslayingblade", "edgeoftheastralplane", "emberblade", "enigma", "epicsword", "estoc", "excalibur", "fallengodspear", "fallengodsword", "floral_longsword", "floral_sabre", "forest_guardian_glaive", "frostaxe", "frostblade", "frostscythe", "greenscythe", "hearthflame", "herosword", "holymoonlightsword", "hornetsneedle", "icewhisper", "jadehalberd", "katana", "legendarysword", "longsword", "magiscythe", "masamune", "mjolnir", "moltenblade", "moltensword", "muramasa", "mysticalspellblade", "mythicblade", "partisan", "pharaohs_treasure", "pheonixgrace", "powerfusehammer", "powerfusesword", "requiem_of_hell", "ribboncleaver", "righteous_relic", "riversofblood", "royalchakram", "royalrapier", "sabre", "scissorblade", "sculkcleaver", "sculkscythe", "sculksword", "sentinels_will", "silverine_blade", "soul_collector", "soul_devourer", "soulclaws", "souledge", "soulharvester", "soulrender", "soulstealer", "stars_edge", "steelsword", "stop_sign", "stormbringer", "storms_edge", "sunbreak", "tengensblade", "terrablade", "thousanddemondaggers", "thunderbrand", "thunderbringer", "toxic_longsword", "vampiricneedle", "wakizashi", "watcher_claymore", "watching_warglaive", "waxweaver", "whisperwind", "wickpiercer", "yoru"
	};

	public final ModeSetting sword = add(new ModeSetting("Sword", "katana", SWORDS));
	private static final Map<String, Identifier> ID_CACHE = new HashMap<>();

	public ItemSkins() {
		super("3D Swords", "119 client-side 3D sword models (assets/mre)", Category.COSMETICS, false);
	}

	public static ItemSkins instance() {
		return ModuleManager.get(ItemSkins.class);
	}

	public ItemStack replaceForRender(ItemStack stack) {
		if (!enabled || stack == null || stack.isEmpty() || !stack.is(ItemTags.SWORDS)) {
			return stack;
		}
		String sel = sword.get();
		if (sel == null || sel.equals("None")) {
			return stack;
		}
		Identifier modelId = ID_CACHE.computeIfAbsent(sel, n -> Identifier.fromNamespaceAndPath("mre", n));
		ItemStack copy = stack.copy();
		copy.set(DataComponents.ITEM_MODEL, modelId);
		return copy;
	}

	public static String[] swordNames() {
		return SWORDS;
	}

	public static ItemStack previewStack(String name) {
		ItemStack base = new ItemStack(Items.DIAMOND_SWORD);
		if (name == null || name.isEmpty() || "None".equals(name)) {
			return base;
		}
		Identifier modelId = ID_CACHE.computeIfAbsent(name, n -> Identifier.fromNamespaceAndPath("mre", n));
		base.set(DataComponents.ITEM_MODEL, modelId);
		return base;
	}
}
