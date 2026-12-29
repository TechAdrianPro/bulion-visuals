package pl.bulion.mixin.world;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.bulion.modules.world.CustomFogModule;

@Mixin(GameRenderer.class)
public class FogMixin {
	@Shadow private float viewDistance;
	@Shadow private boolean thickFog;
	@Shadow private float fogRed;
	@Shadow private float fogGreen;
	@Shadow private float fogBlue;

	/** Przed ustawieniem koloru czyszczenia ekranu, więc horyzont i mgła mają ten sam kolor. */
	@Inject(method = "updateFog(F)V", at = {
			@At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/GlStateManager;clearColor(FFFF)V"),
			// OptiFine na Forge zamienia to wywołanie na własne (nazwa zależy od jego wersji).
			@At(value = "INVOKE", target = "Lshadersmod/client/Shaders;setClearColor(FFFF)V", remap = false),
			@At(value = "INVOKE", target = "Lnet/optifine/shaders/Shaders;setClearColor(FFFF)V", remap = false)})
	private void bulion$fogColor(float partialTicks, CallbackInfo ci) {
		CustomFogModule module = CustomFogModule.active(partialTicks);
		if (module == null || !module.useColor() || thickFog) return;
		fogRed = module.tint(fogRed, 0);
		fogGreen = module.tint(fogGreen, 1);
		fogBlue = module.tint(fogBlue, 2);
	}

	@Inject(method = "renderFog(IF)V", at = @At("TAIL"))
	private void bulion$fogDistance(int pass, float partialTicks, CallbackInfo ci) {
		CustomFogModule module = CustomFogModule.active(partialTicks);
		if (module == null || thickFog) return;
		// Gęstej mgły wymiaru (Nether) i bossa nie osłabiamy.
		MinecraftClient mc = MinecraftClient.getInstance();
		Entity view = mc.getCameraEntity();
		if (mc.world.dimension.isFogThick((int) view.x, (int) view.z)) return;
		GlStateManager.fogMode(GL11.GL_LINEAR);
		// Przebieg -1 to niebo: gra zaczyna tam mgłę od zera.
		GlStateManager.fogStart(pass == -1 ? 0 : viewDistance * module.startFraction());
		GlStateManager.fogEnd(viewDistance * module.endFraction());
	}
}
