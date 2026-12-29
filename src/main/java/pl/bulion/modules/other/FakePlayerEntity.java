package pl.bulion.modules.other;

import com.mojang.authlib.GameProfile;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityGroup;
import net.minecraft.entity.attribute.AttributeModifier;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.player.OtherClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Sztuczny gracz istniejący tylko w świecie klienta; serwer o nim nie wie. */
public final class FakePlayerEntity extends OtherClientPlayerEntity {
	FakePlayerEntity(World world, GameProfile profile) {
		super(world, profile);
		// Nie blokuje stawiania bloków.
		inanimate = false;
	}

	/** Nie odpycha gracza, bo zmieniałoby to jego ruch widziany przez serwer. */
	@Override
	public boolean isPushable() {
		return false;
	}

	/** Zbroja się nie zużywa. */
	@Override
	protected void damageArmor(float amount) {
	}

	/** Lokalny cios: obrażenia liczone jak w 1.8, bez pakietów i bez wpływu na ruch atakującego. */
	void hitBy(PlayerEntity attacker, boolean mortal) {
		if (getHealth() <= 0) return;
		ItemStack weapon = attacker.getStackInHand();
		float damage = 1;
		if (weapon != null) {
			for (AttributeModifier m : weapon.getAttributes().get("generic.attackDamage")) damage += m.getAmount();
		}
		if (attacker.hasStatusEffect(StatusEffect.STRENGTH)) {
			damage *= 1 + 1.3F * (attacker.getEffectInstance(StatusEffect.STRENGTH).getAmplifier() + 1);
		}
		boolean critical = attacker.fallDistance > 0 && !attacker.onGround && !attacker.isClimbing()
				&& !attacker.isTouchingWater() && !attacker.hasStatusEffect(StatusEffect.BLINDNESS) && attacker.vehicle == null;
		if (critical) damage *= 1.5F;
		float sharpness = weapon == null ? 0 : EnchantmentHelper.getAttackDamage(weapon, EntityGroup.DEFAULT);
		damage += sharpness;

		if (critical) attacker.addCritParticles(this);
		if (sharpness > 0) attacker.addEnchantedHitParticles(this);
		// Pół sekundy nietykalności po ciosie, jak w grze.
		if (timeUntilRegen > 10) return;

		DamageSource source = DamageSource.player(attacker);
		damage = applyEnchantmentsToDamage(source, applyArmorDamage(source, damage));
		float left = getHealth() - damage;
		// Nieśmiertelny: zamiast zginąć, wraca do pełnego zdrowia.
		setHealth(left <= 0 && !mortal ? getMaxHealth() : left);
		timeUntilRegen = 20;
		hurtTime = maxHurtTime = 10;
		float pitch = (random.nextFloat() - random.nextFloat()) * 0.2F + 1;
		world.playSound(x, y, z, getHealth() <= 0 ? "game.player.die" : "game.player.hurt", 1, pitch, false);
	}
}
