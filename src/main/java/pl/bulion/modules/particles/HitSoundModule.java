package pl.bulion.modules.particles;

import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.module.setting.ModeSetting;
import pl.bulion.module.setting.NumberSetting;

/** Dźwięk trafienia z zasobów gry, odtwarzany tylko lokalnie. */
public final class HitSoundModule extends EffectModule {
	/** Kolejność jak w opcjach ustawienia „Dźwięk”; nazwy z sounds.json 1.8. */
	private static final Identifier[] SOUNDS = {
			new Identifier("random.orb"),
			new Identifier("random.pop"),
			new Identifier("random.successful_hit"),
			new Identifier("note.pling"),
			new Identifier("note.harp"),
			new Identifier("random.click"),
			new Identifier("mob.chicken.plop")
	};

	private final ModeSetting sound = add(new ModeSetting("sound", "Dźwięk",
			"Dzyń", "Pyk", "Trafienie", "Nutka", "Harfa", "Klik", "Plum"));
	private final NumberSetting volume = add(new NumberSetting("volume", "Głośność", 0.5, 0.05, 1, 0.05));
	private final NumberSetting pitch = add(new NumberSetting("pitch", "Ton", 1, 0.5, 2, 0.05));
	private final BooleanSetting vary = add(new BooleanSetting("vary", "Losowe wahania tonu", true));

	/** Najwyżej jeden dźwięk na tick. */
	private boolean played;

	public HitSoundModule() {
		super("hit_sound", "Dźwięki trafień", "Lokalny dźwięk przy ataku.");
	}

	@Override
	public void onAttack(Entity target) {
		if (played || !isCombatTarget(target)) return;
		played = true;
		float p = pitch.getFloat() * (vary.get() ? between(0.92F, 1.08F) : 1F);
		double[] at = hitPoint(target);
		mc().getSoundManager().play(new PositionedSoundInstance(SOUNDS[sound.getIndex()], volume.getFloat(),
				Math.max(0.5F, Math.min(2F, p)), (float) at[0], (float) at[1], (float) at[2]));
	}

	@Override
	public void onTick() {
		played = false;
	}

	@Override
	protected void clear() {
		played = false;
	}

	@Override
	protected boolean isIdle() {
		return true;
	}

	@Override
	protected void draw(ParticleBatch batch, float pt) {
	}
}
