package pl.bulion.mixin.core;

import net.minecraft.client.render.WorldRenderer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.bulion.event.ClientHooks;

/** Tylko obserwacja: rozbicie mikstury, które gra i tak pokazuje graczowi. */
@Mixin(WorldRenderer.class)
public class WorldEventMixin {
	@Inject(method = "processWorldEvent(Lnet/minecraft/entity/player/PlayerEntity;ILnet/minecraft/util/math/BlockPos;I)V", at = @At("HEAD"))
	private void bulion$event(PlayerEntity player, int event, BlockPos pos, int data, CallbackInfo ci) {
		if (event == 2002) ClientHooks.potion(pos, data);
	}
}
