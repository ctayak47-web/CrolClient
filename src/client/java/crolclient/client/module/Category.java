package crolclient.client.module;

public enum Category {
	HUD("HUD", "\uE002"),
	RENDER("RENDER", "\uE0BA"),
	WORLD("WORLD", "\uE3B9"),
	COSMETICS("COSMETICS", "\uE005"),
	WAYPOINTS("WAYPOINTS", "\uE006"),
	UTILITY("UTILITY", "\uE007"),
	MEDIA("MEDIA", "\uE004"),
	THEMES("THEMES", "\uE003");

	public final String title;
	public final String icon;

	Category(String title, String icon) {
		this.title = title;
		this.icon = icon;
	}
}
