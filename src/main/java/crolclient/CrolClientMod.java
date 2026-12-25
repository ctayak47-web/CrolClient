package crolclient;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

public class CrolClientMod implements ModInitializer {
	public static final String MOD_ID = "crolclient";
	public static final String NAME = "CrolClient";
	public static final String VERSION = "1.0.0";

	@Override
	public void onInitialize() {
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
