package pl.bulion.mixin.world;

import net.minecraft.client.render.WorldRenderer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.bulion.modules.world.BlockOverlayModule;

@Mixin(WorldRenderer.class)
public class BlockOutlineMixin {
	@Inject(method = "drawBlockOutline(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/util/hit/BlockHitResult;IF)V",
			at = @At("HEAD"), cancellable = true)
	private void bulion$outline(PlayerEntity player, BlockHitResult hit, int pass, float partialTicks, CallbackInfo ci) {
		BlockOverlayModule module = BlockOverlayModule.active();
		if (module == null) return;
		module.draw(player, hit, pass, partialTicks);
		ci.cancel();
	}
}
