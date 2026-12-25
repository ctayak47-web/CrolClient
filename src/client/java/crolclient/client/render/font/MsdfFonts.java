package crolclient.client.render.font;

import net.minecraft.resources.Identifier;

public final class MsdfFonts {
	public static final MsdfFont MAIN = MsdfFont.load(Identifier.fromNamespaceAndPath("crolclient", "textures/font/poppins.png"), "/assets/crolclient/font/poppins.json");

	public static final MsdfFont ICONS = MsdfFont.load(Identifier.fromNamespaceAndPath("crolclient", "textures/font/lucide.png"), "/assets/crolclient/font/lucide.json");

	public static final MsdfFont LOGO = MsdfFont.load(Identifier.fromNamespaceAndPath("crolclient", "textures/font/logo.png"), "/assets/crolclient/font/logo.json");

	private MsdfFonts() {
	}
}
