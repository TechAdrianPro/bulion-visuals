package pl.bulion.mixin.core;

import net.minecraft.client.option.GameOptions;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.bulion.event.ClientHooks;
import pl.bulion.modules.FullBrightModule;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	/** Po narysowaniu świata, tuż przed ręką; macierz kamery jest jeszcze ustawiona. */
	@Inject(method = "renderWorld(IFJ)V", at = @At(value = "INVOKE_STRING",
			target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=hand"))
	private void bulion$renderWorld(int pass, float partialTicks, long limit, CallbackInfo ci) {
		ClientHooks.renderWorld(partialTicks);
	}

	/** Podmienia tylko odczyt gammy w lightmapie; options.txt pozostaje bez zmian. */
	@Redirect(method = "updateLightmap(F)V", at = @At(value = "FIELD",
			target = "Lnet/minecraft/client/option/GameOptions;gamma:F"))
	private float bulion$gamma(GameOptions options) {
		return FullBrightModule.gamma(options.gamma);
	}
}
