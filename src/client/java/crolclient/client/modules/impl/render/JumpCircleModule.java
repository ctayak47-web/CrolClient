package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.render.WorldFx;

/** JumpCircle: circle.png quad ring on jump. */
public final class JumpCircleModule extends Module {
	public final BooleanSetting onlyJump = add(new BooleanSetting("Only Jump", true));
	private boolean wasOnGround;

	public JumpCircleModule() {
		super("JumpCircle", "Expanding circle.png quad when you jump", Category.COSMETICS);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	@Override
	protected void onTick() {
		if (mc.player == null) {
			return;
		}
		boolean ground = mc.player.onGround();
		if (ground) {
			wasOnGround = true;
		} else if (wasOnGround && (!onlyJump.get() || mc.player.getDeltaMovement().y > 0.08)) {
			wasOnGround = false;
			WorldFx.spawnJumpRing(mc.player.getX(), mc.player.getY(), mc.player.getZ());
		}
	}
}
