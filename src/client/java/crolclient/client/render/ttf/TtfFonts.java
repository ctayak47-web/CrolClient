package crolclient.client.render.ttf;

/** Lazy TTF font registry (pure-Java rasterizer, no AWT). */
public final class TtfFonts {
	private static TtfFont sfRegular;
	private static TtfFont sfMedium;
	private static TtfFont sfSemibold;
	private static TtfFont sfBold;
	private static TtfFont interRegular;
	private static TtfFont interSemibold;
	private static TtfFont icons;

	private TtfFonts() {
	}

	private static final String DIR = "/assets/crolclient/fonts/";

	public static TtfFont sfRegular() {
		if (sfRegular == null) {
			sfRegular = TtfFont.load("sf_regular", DIR + "sf_regular.ttf");
		}
		return sfRegular;
	}

	public static TtfFont sfMedium() {
		if (sfMedium == null) {
			sfMedium = TtfFont.load("sf_medium", DIR + "sf_medium.ttf");
		}
		return sfMedium;
	}

	public static TtfFont sfSemibold() {
		if (sfSemibold == null) {
			sfSemibold = TtfFont.load("sf_semibold", DIR + "sf_semibold.ttf");
		}
		return sfSemibold;
	}

	public static TtfFont sfBold() {
		if (sfBold == null) {
			sfBold = TtfFont.load("sf_bold", DIR + "sf_bold.ttf");
		}
		return sfBold;
	}

	public static TtfFont interRegular() {
		if (interRegular == null) {
			interRegular = TtfFont.load("inter_regular", DIR + "inter-latin-400.ttf");
		}
		return interRegular;
	}

	public static TtfFont interSemibold() {
		if (interSemibold == null) {
			interSemibold = TtfFont.load("inter_semibold", DIR + "inter-latin-600.ttf");
		}
		return interSemibold;
	}

	public static TtfFont icons() {
		if (icons == null) {
			icons = TtfFont.load("icons", DIR + "icons.ttf");
		}
		return icons;
	}

	public static void flushAll() {
		for (TtfFont f : new TtfFont[]{sfRegular, sfMedium, sfSemibold, sfBold, interRegular, interSemibold, icons}) {
			if (f != null) {
				f.flush();
			}
		}
	}
}
