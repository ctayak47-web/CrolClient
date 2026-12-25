package crolclient.client.render.ttf;

/**
 * Lazy TTF font registry (pure-Java rasterizer, no AWT). Only TrueType (glyf) fonts are used;
 * Inter is split into Latin + Cyrillic files and combined through the fallback chain.
 */
public final class TtfFonts {
	private static TtfFont sfRegular;
	private static TtfFont sfBold;
	private static TtfFont interRegular;
	private static TtfFont interBold;

	private TtfFonts() {
	}

	private static final String DIR = "/assets/crolclient/fonts/";

	public static synchronized TtfFont sfRegular() {
		if (sfRegular == null) {
			sfRegular = TtfFont.load("sf_regular", DIR + "sf_regular.ttf");
		}
		return sfRegular;
	}

	public static synchronized TtfFont sfBold() {
		if (sfBold == null) {
			sfBold = TtfFont.load("sf_bold", DIR + "sf_bold.ttf");
		}
		return sfBold;
	}

	public static synchronized TtfFont interRegular() {
		if (interRegular == null) {
			interRegular = TtfFont.load("inter_regular", DIR + "inter-latin-400.ttf");
			interRegular.fallback(TtfFont.load("inter_cyrillic_regular", DIR + "inter-cyrillic-400.ttf"));
		}
		return interRegular;
	}

	public static synchronized TtfFont interBold() {
		if (interBold == null) {
			interBold = TtfFont.load("inter_bold", DIR + "inter-latin-600.ttf");
			interBold.fallback(TtfFont.load("inter_cyrillic_bold", DIR + "inter-cyrillic-600.ttf"));
		}
		return interBold;
	}

	public static TtfFont forStyle(boolean bold, String family) {
		return switch (family == null ? "" : family) {
			case "INTER" -> bold ? interBold() : interRegular();
			default -> bold ? sfBold() : sfRegular();
		};
	}

	public static void flushAll() {
		for (TtfFont f : new TtfFont[]{sfRegular, sfBold, interRegular, interBold}) {
			if (f != null) {
				f.flush();
			}
		}
	}
}
