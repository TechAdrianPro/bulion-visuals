package pl.bulion.modules.other;

import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import pl.bulion.Bulion;
import pl.bulion.module.Category;
import pl.bulion.module.Module;
import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.module.setting.ModeSetting;

/** Sztuczny gracz do testowania efektów. Ataki na niego nie trafiają na serwer (InteractionManagerMixin). */
public final class FakePlayerModule extends Module {
	/** Ujemne id nie koliduje z encjami serwera. */
	private static final int ENTITY_ID = -188001;
	private static final int REGEN_DELAY = 60, RESPAWN_DELAY = 20;
	/** Od butów do hełmu, jak w ekwipunku gry. */
	private static final Item[][] ARMOR = {
			{Items.DIAMOND_BOOTS, Items.DIAMOND_LEGGINGS, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_HELMET},
			{Items.IRON_BOOTS, Items.IRON_LEGGINGS, Items.IRON_CHESTPLATE, Items.IRON_HELMET}};

	private final ModeSetting armor = add(new ModeSetting("armor", "Zbroja", "Jak moja", "Diamentowa", "Żelazna", "Brak"));
	private final BooleanSetting regen = add(new BooleanSetting("regen", "Regeneracja", true));
	private final BooleanSetting mortal = add(new BooleanSetting("mortal", "Może zginąć", false));
	private final BooleanSetting look = add(new BooleanSetting("look", "Patrzy na mnie", true));
	private final BooleanSetting invisible = add(new BooleanSetting("invisible", "Niewidzialność", false));

	private FakePlayerEntity fake;
	private int sinceHit, dead;

	public FakePlayerModule() {
		super("fakeplayer", "Fake player", "Sztuczny gracz do testowania efektów. Widzisz go tylko Ty.", Category.OTHER);
	}

	/** Lokalny cios, wołany zamiast wysłania ataku na serwer. */
	public static void hit(PlayerEntity attacker, FakePlayerEntity target) {
		FakePlayerModule m = (FakePlayerModule) Bulion.modules().get("fakeplayer");
		target.hitBy(attacker, m.mortal.get());
		m.sinceHit = 0;
	}

	@Override
	public void onTick() {
		if (mc().isPaused()) return;
		if (fake != null && fake.world != mc().world) fake = null;
		if (fake == null) {
			spawn();
			return;
		}
		if (fake.getHealth() <= 0) {
			// Najpierw zwykła animacja śmierci (20 ticków), potem przerwa.
			if (++dead < 20 + RESPAWN_DELAY) return;
			discard();
			spawn();
			return;
		}
		if (fake.removed || mc().world.getEntityById(ENTITY_ID) != fake) {
			discard();
			spawn();
			return;
		}
		sinceHit++;
		if (regen.get() && sinceHit > REGEN_DELAY && sinceHit % 10 == 0 && fake.getHealth() < fake.getMaxHealth()) {
			fake.setHealth(fake.getHealth() + 1);
		}
		equip();
		if (look.get()) lookAtPlayer();
	}

	private void spawn() {
		PlayerEntity player = mc().player;
		if (player.getHealth() <= 0) return;
		fake = new FakePlayerEntity(mc().world, player.getGameProfile());
		double angle = Math.toRadians(player.yaw);
		double dx = -Math.sin(angle), dz = Math.cos(angle);
		fake.refreshPositionAndAngles(player.x, player.y, player.z, player.yaw + 180, 0);
		// Do 3 bloków przed graczem, ale nie w ścianie ani za nią.
		double distance = 0;
		while (distance < 3 && fake.doesNotCollide(dx * (distance + 0.25), 0, dz * (distance + 0.25))) distance += 0.25;
		double x = player.x + dx * distance, z = player.z + dz * distance;
		fake.refreshPositionAndAngles(x, player.y, z, player.yaw + 180, 0);
		double drop = 0;
		while (drop < 6 && fake.doesNotCollide(0, -drop - 0.05, 0)) drop += 0.05;
		fake.refreshPositionAndAngles(x, player.y - drop, z, player.yaw + 180, 0);
		fake.onGround = true;
		fake.headYaw = fake.prevHeadYaw = fake.bodyYaw = fake.prevBodyYaw = fake.yaw;
		// Bajt 10: widoczne części skina (czapka, rękawy, płaszcz).
		fake.getDataTracker().setProperty(10, player.getDataTracker().getByte(10));
		fake.setHealth(fake.getMaxHealth());
		sinceHit = dead = 0;
		equip();
		mc().world.addEntity(ENTITY_ID, fake);
	}

	private void equip() {
		PlayerEntity player = mc().player;
		int mode = armor.getIndex();
		for (int i = 0; i < 4; i++) {
			if (mode == 0) set(fake.inventory.armor, i, player.inventory.armor[i]);
			else if (mode == 3) fake.inventory.armor[i] = null;
			else if (fake.inventory.armor[i] == null || fake.inventory.armor[i].getItem() != ARMOR[mode - 1][i]) {
				fake.inventory.armor[i] = new ItemStack(ARMOR[mode - 1][i]);
			}
		}
		set(fake.inventory.main, fake.inventory.selectedSlot, player.inventory.getMainHandStack());
		fake.setInvisible(invisible.get());
	}

	/** Kopiuje przedmiot tylko, gdy się zmienił. */
	private static void set(ItemStack[] slots, int i, ItemStack source) {
		if (!ItemStack.equalsAll(slots[i], source)) slots[i] = ItemStack.copyOf(source);
	}

	private void lookAtPlayer() {
		Entity player = mc().player;
		double dx = player.x - fake.x, dz = player.z - fake.z;
		double dy = player.y + player.getEyeHeight() - fake.y - fake.getEyeHeight();
		double flat = Math.sqrt(dx * dx + dz * dz);
		if (flat < 0.3) return;
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		// Najkrótszy obrót, bez okręcania się przy przejściu przez 180 stopni.
		fake.yaw += Math.IEEEremainder(yaw - fake.yaw, 360);
		fake.headYaw = fake.yaw;
		fake.pitch = (float) -Math.toDegrees(Math.atan2(dy, flat));
	}

	private void discard() {
		if (fake != null && fake.world instanceof ClientWorld && fake.world == mc().world) {
			((ClientWorld) fake.world).removeEntity(ENTITY_ID);
		}
		fake = null;
	}

	@Override
	protected void onDisable() {
		discard();
	}
}
