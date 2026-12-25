package crolclient.client.modules;

public enum Category {
	HUD("HUD", "\uE001"),
	RENDER("Render", "\uE0BA"),
	WORLD("World", "\uE002"),
	MEDIA("Media", "\uE003");

	public final String title;
	public final String icon;

	Category(String title, String icon) {
		this.title = title;
		this.icon = icon;
	}
}
