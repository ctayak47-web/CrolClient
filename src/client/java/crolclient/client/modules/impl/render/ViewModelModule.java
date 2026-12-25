package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.NumberSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Quaternionf;

/** ViewModel: X/Y/Z, Scale and RotX/RotY/RotZ for both hands (applied in ItemInHandRendererMixin). */
public final class ViewModelModule extends Module {
	public final NumberSetting mainX = add(new NumberSetting("Main X", 0.0, -1.0, 1.0, 0.01));
	public final NumberSetting mainY = add(new NumberSetting("Main Y", 0.0, -1.0, 1.0, 0.01));
	public final NumberSetting mainZ = add(new NumberSetting("Main Z", 0.0, -1.0, 1.0, 0.01));
	public final NumberSetting mainScale = add(new NumberSetting("Main Scale", 1.0, 0.5, 2.0, 0.01));
	public final NumberSetting mainRotX = add(new NumberSetting("Main RotX", 0.0, -90.0, 90.0, 1.0));
	public final NumberSetting mainRotY = add(new NumberSetting("Main RotY", 0.0, -90.0, 90.0, 1.0));
	public final NumberSetting mainRotZ = add(new NumberSetting("Main RotZ", 0.0, -90.0, 90.0, 1.0));
	public final NumberSetting offX = add(new NumberSetting("Off X", 0.0, -1.0, 1.0, 0.01));
	public final NumberSetting offY = add(new NumberSetting("Off Y", 0.0, -1.0, 1.0, 0.01));
	public final NumberSetting offZ = add(new NumberSetting("Off Z", 0.0, -1.0, 1.0, 0.01));
	public final NumberSetting offScale = add(new NumberSetting("Off Scale", 1.0, 0.5, 2.0, 0.01));
	public final NumberSetting offRotX = add(new NumberSetting("Off RotX", 0.0, -90.0, 90.0, 1.0));
	public final NumberSetting offRotY = add(new NumberSetting("Off RotY", 0.0, -90.0, 90.0, 1.0));
	public final NumberSetting offRotZ = add(new NumberSetting("Off RotZ", 0.0, -90.0, 90.0, 1.0));

	private static final Quaternionf Q_SCRATCH = new Quaternionf();

	public ViewModelModule() {
		super("ViewModel", "First-person hand position, scale and rotation", Category.RENDER);
	}

	public static ViewModelModule instance() {
		return crolclient.client.modules.ModuleManager.get(ViewModelModule.class);
	}

	public void apply(PoseStack pose, boolean offHandSwinging) {
		if (!enabled || pose == null) {
			return;
		}
		double x = mainX.getFloat() * 0.35 + (offHandSwinging ? offX.getFloat() * 0.35 : 0.0);
		double y = mainY.getFloat() * 0.35 + (offHandSwinging ? offY.getFloat() * 0.35 : 0.0);
		double z = mainZ.getFloat() * 0.35 + (offHandSwinging ? offZ.getFloat() * 0.35 : 0.0);
		float scale = mainScale.getFloat() * (offHandSwinging ? offScale.getFloat() : 1f);
		float rx = (float) Math.toRadians(mainRotX.getFloat() + (offHandSwinging ? offRotX.getFloat() : 0f));
		float ry = (float) Math.toRadians(mainRotY.getFloat() + (offHandSwinging ? offRotY.getFloat() : 0f));
		float rz = (float) Math.toRadians(mainRotZ.getFloat() + (offHandSwinging ? offRotZ.getFloat() : 0f));
		boolean any = Math.abs(x) + Math.abs(y) + Math.abs(z) > 1e-4 || Math.abs(scale - 1f) > 1e-4 || Math.abs(rx) + Math.abs(ry) + Math.abs(rz) > 1e-5;
		if (!any) {
			return;
		}
		// Move pivot to the screen-bottom center, transform, move back
		pose.translate(x, y, z);
		pose.translate(0.56, -0.52, -0.72);
		pose.mulPose(Q_SCRATCH.rotationXYZ(rx, ry, rz));
		pose.scale(scale, scale, scale);
		pose.translate(-0.56, 0.52, 0.72);
	}
}
