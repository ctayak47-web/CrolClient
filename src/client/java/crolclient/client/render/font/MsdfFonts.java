package crolclient.client.render.font;

import net.minecraft.resources.Identifier;

public final class MsdfFonts {
	public static final MsdfFont SF_REGULAR = MsdfFont.load(
		Identifier.fromNamespaceAndPath("crolclient", "fonts/sf_regular.png"),
		"/assets/crolclient/fonts/sf_regular.json"
	);
	public static final MsdfFont SF_MEDIUM = MsdfFont.load(
		Identifier.fromNamespaceAndPath("crolclient", "fonts/sf_medium.png"),
		"/assets/crolclient/fonts/sf_medium.json"
	);
	public static final MsdfFont ONEST = MsdfFont.load(
		Identifier.fromNamespaceAndPath("crolclient", "fonts/onest_regular.png"),
		"/assets/crolclient/fonts/onest_regular.json"
	);
	public static final MsdfFont GT = MsdfFont.load(
		Identifier.fromNamespaceAndPath("crolclient", "fonts/gt_regular.png"),
		"/assets/crolclient/fonts/gt_regular.json"
	);
	public static final MsdfFont POPPINS = MsdfFont.load(
		Identifier.fromNamespaceAndPath("crolclient", "textures/font/poppins.png"),
		"/assets/crolclient/font/poppins.json"
	);
	public static final MsdfFont ICONS = MsdfFont.load(
		Identifier.fromNamespaceAndPath("crolclient", "textures/font/lucide.png"),
		"/assets/crolclient/font/lucide.json"
	);
	public static final MsdfFont DELTA_ICONS = MsdfFont.load(
		Identifier.fromNamespaceAndPath("crolclient", "fonts/icons.png"),
		"/assets/crolclient/fonts/icons.json"
	);
	public static final MsdfFont LOGO = MsdfFont.load(
		Identifier.fromNamespaceAndPath("crolclient", "textures/font/logo.png"),
		"/assets/crolclient/font/logo.json"
	);

	private MsdfFonts() {
	}

	public static MsdfFont byFamily(String family) {
		if (family == null) {
			return SF_REGULAR;
		}
		return switch (family) {
			case "Poppins MSDF" -> POPPINS;
			case "SF Medium" -> SF_MEDIUM;
			case "Onest" -> ONEST;
			case "GT Regular" -> GT;
			case "Inter" -> SF_REGULAR; // Android/MobileGlues safe MSDF equivalent with full Cyrillic
			default -> SF_REGULAR;
		};
	}

	public static boolean hasCyrillic(String text) {
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c >= '\u0400' && c <= '\u04FF') {
				return true;
			}
		}
		return false;
	}
}
