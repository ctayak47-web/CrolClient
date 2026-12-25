package crolclient.client.mixin;

import com.mojang.blaze3d.audio.Channel;
import com.mojang.blaze3d.audio.Library;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents vanilla crash "IllegalStateException: Tried to release unknown channel"
 * when loading/switching worlds on Android OpenSL / OpenAL Soft backends.
 */
@Mixin(Library.class)
public abstract class SoundLibraryMixin {
	@Inject(
		method = "releaseChannel",
		at = @At(value = "NEW", target = "java/lang/IllegalStateException"),
		cancellable = true,
		require = 0
	)
	private void crolclient$ignoreUnknownChannel(Channel channel, CallbackInfo ci) {
		ci.cancel();
	}
}
