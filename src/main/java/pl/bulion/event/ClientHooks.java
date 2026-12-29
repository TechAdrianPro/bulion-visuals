package pl.bulion.event;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.input.Keyboard;
import pl.bulion.Bulion;
import pl.bulion.gui.MenuScreen;
import pl.bulion.util.Health;

/** Wejście zdarzeń z mixinów rdzenia. Moduły nie wywołują tego bezpośrednio. */
public final class ClientHooks {
	private static final TargetTracker TRACKER = new TargetTracker();

	/** Menu otwieramy po pętli klawiatury, inaczej ekran dostałby to samo zdarzenie i od razu się zamknął. */
	private static boolean openMenu;

	private ClientHooks() {
	}

	public static void tick() {
		TRACKER.tick();
		Health.tick();
		MinecraftClient mc = MinecraftClient.getInstance();
		if (openMenu) {
			openMenu = false;
			if (mc.currentScreen == null && mc.world != null) mc.setScreen(new MenuScreen());
		}
		if (mc.world != null && mc.player != null) Bulion.modules().tick();
	}

	public static void key(int key) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (key == Keyboard.KEY_NONE || mc.currentScreen != null || mc.world == null) return;
		if (key == Keyboard.KEY_RSHIFT) {
			openMenu = true;
			return;
		}
		Bulion.modules().key(key);
	}

	public static void renderHud(float partialTicks) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player != null && !mc.options.debugEnabled) Bulion.modules().renderHud(partialTicks);
	}

	public static void renderWorld(float partialTicks) {
		if (MinecraftClient.getInstance().world != null) Bulion.modules().renderWorld(partialTicks);
	}

	public static void attack(Entity target) {
		if (target == null) return;
		if (target instanceof LivingEntity) {
			Health.attacked((LivingEntity) target);
			TRACKER.attacked((LivingEntity) target);
		}
		Bulion.modules().attack(target);
	}

	public static void potion(BlockPos pos, int data) {
		Health.splash(pos, data);
	}

	public static void jump(LivingEntity entity) {
		if (entity == MinecraftClient.getInstance().player) Bulion.modules().jump();
	}
}
