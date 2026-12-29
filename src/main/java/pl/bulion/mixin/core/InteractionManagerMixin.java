package pl.bulion.mixin.core;

import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.bulion.event.ClientHooks;
import pl.bulion.modules.other.FakePlayerEntity;
import pl.bulion.modules.other.FakePlayerModule;

/** Prawdziwe encje: tylko obserwacja. Fake player: nic nie jest wysyłane, bo serwer go nie zna. */
@Mixin(ClientPlayerInteractionManager.class)
public class InteractionManagerMixin {
	@Inject(method = "attackEntity(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/entity/Entity;)V",
			at = @At("HEAD"), cancellable = true)
	private void bulion$attack(PlayerEntity player, Entity target, CallbackInfo ci) {
		ClientHooks.attack(target);
		if (target instanceof FakePlayerEntity) {
			FakePlayerModule.hit(player, (FakePlayerEntity) target);
			ci.cancel();
		}
	}

	@Inject(method = "interactEntity(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/entity/Entity;)Z",
			at = @At("HEAD"), cancellable = true)
	private void bulion$interact(PlayerEntity player, Entity target, CallbackInfoReturnable<Boolean> cir) {
		if (target instanceof FakePlayerEntity) cir.setReturnValue(false);
	}

	@Inject(method = "interactEntityAtLocation(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/entity/Entity;Lnet/minecraft/util/hit/BlockHitResult;)Z",
			at = @At("HEAD"), cancellable = true)
	private void bulion$interactAt(PlayerEntity player, Entity target, BlockHitResult hit, CallbackInfoReturnable<Boolean> cir) {
		if (target instanceof FakePlayerEntity) cir.setReturnValue(false);
	}
}
