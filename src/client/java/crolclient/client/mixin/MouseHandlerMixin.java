package crolclient.client.mixin;

import crolclient.client.audio.SoundManager;
import crolclient.client.bind.BindManager;
import crolclient.client.gui.ClickGuiScreen;
import crolclient.client.modules.impl.hud.CommandBindModule;
import crolclient.client.modules.impl.hud.GuiToggleButtonModule;
import crolclient.client.modules.impl.render.ZoomModule;
import crolclient.client.util.CpsTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mouse input: CPS, key/mouse binds, floating "C" button, CommandBind touch buttons, Zoom touch button. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	private static boolean crol$guiButtonPressed;
	private static boolean crol$zoomPressed;

	@Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
	private void crol$onMouseButton(long window, MouseButtonInfo buttonInfo, int action, CallbackInfo ci) {
		if (window != minecraft.getWindow().handle()) {
			return;
		}
		int button = buttonInfo.button();
		CpsTracker.onMouseButton(button, action);
		BindManager.onMouse(button, action);
		CommandBindModule.onMouse(button, action);
		MouseHandler self = (MouseHandler) (Object) this;
		double mx;
		double my;
		try {
			mx = self.getScaledXPos(minecraft.getWindow());
			my = self.getScaledYPos(minecraft.getWindow());
		} catch (Throwable ignored) {
			return;
		}
		if (action == GLFW.GLFW_PRESS) {
			if (minecraft.screen == null && minecraft.player != null && minecraft.options != null && !minecraft.options.hideGui) {
				GuiToggleButtonModule tg = GuiToggleButtonModule.instance();
				if (tg != null && tg.enabled && tg.showButton.get() && tg.button.hitTest(mx, my)) {
					crol$guiButtonPressed = true;
					ci.cancel();
					minecraft.setScreen(new ClickGuiScreen());
					SoundManager.settingsOpen();
					return;
				}
				if (CommandBindModule.onHudClick(mx, my)) {
					ci.cancel();
					return;
				}
				if (ZoomModule.onHudPress(mx, my)) {
					crol$zoomPressed = true;
					ci.cancel();
					return;
				}
			}
		} else if (action == GLFW.GLFW_RELEASE) {
			if (crol$guiButtonPressed) {
				crol$guiButtonPressed = false;
				ci.cancel();
				return;
			}
			if (crol$zoomPressed) {
				crol$zoomPressed = false;
				ZoomModule.onHudRelease();
				ci.cancel();
			}
		}
	}
}
