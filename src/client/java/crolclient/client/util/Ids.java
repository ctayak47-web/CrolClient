package crolclient.client.util;

import net.minecraft.resources.Identifier;

public final class Ids {
	public static final String MOD_ID = "crolclient";

	private Ids() {
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
