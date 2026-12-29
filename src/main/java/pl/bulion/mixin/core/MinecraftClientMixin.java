package pl.bulion.mixin.core;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.bulion.event.ClientHooks;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
	@Inject(method = "tick()V", at = @At("TAIL"))
	private void bulion$tick(CallbackInfo ci) {
		ClientHooks.tick();
	}

	/** Tylko pętla klawiatury w grze: ekrany też wołają handleKeyInput, więc nie wstrzykujemy się w nią samą. */
	@Inject(method = "tick()V", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/MinecraftClient;handleKeyInput()V"))
	private void bulion$key(CallbackInfo ci) {
		if (Keyboard.getEventKeyState() && !Keyboard.isRepeatEvent()) {
			ClientHooks.key(Keyboard.getEventKey());
		}
	}
}
