package crolclient.client.modules;

public enum Category {
	HUD("HUD", "\uE001"),
	RENDER("Render", "\uE0BA"),
	COSMETICS("Cosmetics", "\uE004"),
	WORLD("World", "\uE002"),
	UTILITY("Utility", "\uE001"),
	WAYPOINTS("Waypoints", "\uE002"),
	MUSIC("Music", "\uE003");

	public final String title;
	public final String icon;

	Category(String title, String icon) {
		this.title = title;
		this.icon = icon;
	}
}
