package crolclient.client.anim;

/**
 * Clean rewrite of row expand/slide animation inspired by Phobia's AnimatedRow.
 */
public final class AnimatedRow {
	public float progress;
	public float hover;
	public boolean visible = true;

	public void update(boolean targetVisible, boolean hovered) {
		this.visible = targetVisible;
		this.progress = AnimUtil.approach(this.progress, targetVisible ? 1f : 0f, 22f);
		this.hover = AnimUtil.approach(this.hover, hovered ? 1f : 0f, 26f);
	}

	public boolean isHidden() {
		return !visible && progress < 0.01f;
	}
}
