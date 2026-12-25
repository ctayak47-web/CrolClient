package crolclient.client.mixin;

import crolclient.client.gui.CrolPauseScreen;
import crolclient.client.gui.CrolTitleScreen;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.impl.render.FakePlayerModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Replaces vanilla Title/Pause screens with CrolClient screens and lets clicks hit the FakePlayer clone. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
	private void crol$setScreen(Screen screen, CallbackInfo ci) {
		if (screen == null) {
			return;
		}
		Class<?> type = screen.getClass();
		if (type == TitleScreen.class) {
			((Minecraft) (Object) this).setScreen(new CrolTitleScreen());
			ci.cancel();
		} else if (type == PauseScreen.class) {
			((Minecraft) (Object) this).setScreen(new CrolPauseScreen());
			ci.cancel();
		}
	}

	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
	private void crol$startAttack(CallbackInfoReturnable<Boolean> cir) {
		try {
			if (FakePlayerModule.onAttack()) {
				cir.setReturnValue(false);
			}
		} catch (Throwable ignored) {
		}
	}
}
