package crolclient.client.mixin;

import crolclient.client.bind.BindManager;
import crolclient.client.modules.impl.hud.CommandBindModule;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keyboard input: module binds (HOLD/TOGGLE) and command binds. */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "keyPress", at = @At("HEAD"))
	private void crol$onKeyPress(long window, int action, KeyEvent event, CallbackInfo ci) {
		if (window == minecraft.getWindow().handle()) {
			BindManager.onKey(event.key(), action);
			CommandBindModule.onKey(event.key(), action);
		}
	}
}
