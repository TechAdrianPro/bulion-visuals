package pl.bulion.mixin.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.bulion.modules.hud.KeystrokesModule;

@Mixin(KeyBinding.class)
public class ClickCounterMixin {
	/** Tylko liczy zdarzenia myszy z pętli gry (-100 = lewy, -99 = prawy). */
	@Inject(method = "onKeyPressed(I)V", at = @At("HEAD"))
	private static void bulion$click(int code, CallbackInfo ci) {
		if ((code == -100 || code == -99) && MinecraftClient.getInstance().currentScreen == null) {
			KeystrokesModule.click(code + 100);
		}
	}
}
