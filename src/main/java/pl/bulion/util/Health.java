package pl.bulion.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityGroup;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.AttributeModifier;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.thrown.PotionEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PotionItem;
import net.minecraft.scoreboard.AbstractTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardCriterion;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import pl.bulion.Bulion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Najlepsze znane zdrowie. Kolejność źródeł: liczba pod nickiem, lista graczy (Tab), dopiski przy nicku, napisy nad głową,
 * dane encji. Te ostatnie serwery często fałszują (np. mustpvp losuje je przy każdym spotkaniu), więc ufamy im tylko,
 * dopóki zmieniają się zgodnie z ciosami i zgadzają z napisami. Gdy nie ma niczego pewnego, zdrowie jest szacowane z zauważonych ciosów i {@link #isEstimate}
 * zwraca true; takiej liczby nie wolno pokazywać jak pewnej.
 */
public final class Health {
	private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
	private static final Pattern HEALTH_NAME = Pattern.compile("[❤♥❥]|\\bhp\\b|health|heart|serc|zdrowi|[żz]yci", FLAGS);
	private static final String NUMBER = "(\\d{1,4}(?:[.,]\\d+)?)\\s*(?:(%)|/\\s*(\\d{1,4}(?:[.,]\\d+)?))?", UNIT = "(?:[❤♥❥]|hp\\b)";
	private static final Pattern BEFORE_UNIT = Pattern.compile(NUMBER + "\\s*" + UNIT, FLAGS), AFTER_UNIT = Pattern.compile(UNIT + "\\s*:?\\s*" + NUMBER, FLAGS);
	/** Tyle mocnych ciosów bez zmiany zdrowia (ponad te ze zmianą) oznacza, że serwer podaje fałszywe. */
	private static final int LYING_AT = -2, MAX_TRUST = 4;
	private static final int MAX_LOG_LINES = 40;
	private static final Pattern HEAD_NAME = Pattern.compile("head|głow", FLAGS);

	/** Jedzenie trwa 32 ticki; dwa mniej, bo początek i koniec dochodzą z opóźnieniem. */
	private static final int EAT_TICKS = 32, EAT_ENOUGH = 30;

	private static final class State {
		PlayerEntity player;
		float last, shown = -1, estimate, taken;
		boolean suspicious, hidden;
		int sinceDrop, hurt, pending, mismatch, sinceHurt, sinceAttack = 100;
		float attackDamage, pendingDamage;
		double nameTop;
		/** Jedzone jabłko lub pita mikstura oraz działanie: leczenie, złote serca i odporność (w tickach). */
		int eating, regen, regenEvery, goldLeft, resistance;
		ItemStack food;
		float gold;
	}

	private static final Map<Integer, State> STATES = new HashMap<Integer, State>();
	private static final List<ArmorStandEntity> LABELS = new ArrayList<ArmorStandEntity>();
	private static World world;
	/** Wiarygodność danych encji na tym serwerze: rośnie, gdy cios zabiera zdrowie, spada, gdy nie. */
	private static int trust;
	private static String server = "";
	/** Ciosy nic tu nie zabierają (np. sumo, boxing). */
	private static boolean harmless;
	private static int logged;
	private static long lastLog;

	private Health() {
	}

	/** Raz na tick: zbiera źródła i sprawdza, czy zdrowie graczy zmienia się po ciosach. */
	public static void tick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world != world) {
			world = mc.world;
			STATES.clear();
			harmless = false;
			// Świat zmienia się też przy każdym pojedynku; ocena dotyczy całego serwera.
			String now = mc.getCurrentServerEntry() == null ? "" : mc.getCurrentServerEntry().address;
			if (world != null && !now.equals(server)) {
				server = now;
				trust = 0;
			}
		}
		LABELS.clear();
		if (world == null) return;
		List<PlayerEntity> players = new ArrayList<PlayerEntity>();
		for (Object o : world.loadedEntities) {
			if (o instanceof PlayerEntity) {
				if (o != mc.player) players.add((PlayerEntity) o);
			} else if (o instanceof ArmorStandEntity && ((Entity) o).hasCustomName() && ((Entity) o).isCustomNameVisible()) {
				LABELS.add((ArmorStandEntity) o);
			}
		}
		for (PlayerEntity p : players) update(p, players);
		for (Iterator<State> it = STATES.values().iterator(); it.hasNext(); ) {
			State s = it.next();
			if (s.player.removed || world.getEntityById(s.player.getEntityId()) != s.player) it.remove();
		}
	}

	private static void update(PlayerEntity p, List<PlayerEntity> players) {
		float health = p.getHealth() + p.getAbsorption(), max = p.getMaxHealth();
		State s = STATES.get(p.getEntityId());
		if (s == null || s.player != p) {
			s = new State();
			s.player = p;
			s.last = health;
			s.estimate = max;
			s.sinceDrop = s.sinceHurt = 100;
			// Losowana wartość ma ułamek już na starcie; prawdziwa zwykle jest pełna albo okrągła.
			s.suspicious = Math.abs(health * 2 - Math.round(health * 2)) > 0.01F;
			STATES.put(p.getEntityId(), s);
		}
		s.sinceDrop++;
		s.sinceHurt++;
		s.sinceAttack++;
		if (health < s.last) s.sinceDrop = 0;
		s.last = health;
		if (p.hurtTime > s.hurt) {
			s.pendingDamage = s.sinceAttack <= 15 ? s.attackDamage : guessDamage(p, players);
			if (s.resistance > 0) s.pendingDamage *= 0.8F;
			// Najpierw schodzą złote serca, jak w grze.
			float absorbed = Math.min(s.gold, s.pendingDamage);
			s.gold -= absorbed;
			s.estimate -= s.pendingDamage - absorbed;
			s.taken += s.pendingDamage;
			s.pending = 10;
			s.sinceHurt = 0;
		} else if (s.sinceHurt > 0 && s.sinceHurt % 80 == 0) {
			// Zwykła regeneracja przy najedzeniu: pół serca co 4 sekundy.
			heal(s, 1);
		}
		consume(s);
		s.estimate = Math.max(1, Math.min(max, s.estimate));
		s.hurt = p.hurtTime;
		// Dane o zdrowiu mogą dojść chwilę przed animacją ciosu albo po niej. Pięść nic nie dowodzi (sumo).
		// Sztucznego gracza liczymy sami, więc nic nie mówi o serwerze.
		if (s.pending > 0 && --s.pending == 0 && s.pendingDamage >= 1.5F && p.getEntityId() >= 0) {
			trust = Math.max(-MAX_TRUST, Math.min(MAX_TRUST, trust + (s.sinceDrop > 14 ? -1 : 1)));
		}
		// Zniósł dużo więcej, niż da się przeżyć: tu się zdrowia po prostu nie traci.
		if (s.taken > max * 2.5F) harmless = true;
		if (harmless) s.estimate = max;

		s.nameTop = 0;
		s.shown = belowName(p, 2);
		if (s.shown < 0) s.shown = belowName(p, 0);
		if (s.shown < 0) s.shown = fromTeam(p, max);
		for (ArmorStandEntity label : LABELS) {
			double dx = label.x - p.x, dz = label.z - p.z, top = label.y + label.height + 0.5 - p.y - p.height;
			if (dx * dx + dz * dz > 0.5 || top < 0 || top > 2.5) continue;
			s.nameTop = Math.max(s.nameTop, top);
			if (s.shown < 0) s.shown = parse(label.getCustomName(), max);
		}

		float own = p.getHealth();
		// Popularne zabezpieczenie: każdy cudzy gracz ma zawsze dokładnie 1 punkt.
		boolean masked = own == 1 && max >= 20 && trust <= 0;
		// Napis przychodzi osobno od danych encji, więc krótka różnica jest normalna.
		s.mismatch = s.shown >= 0 && !agrees(s, own) ? s.mismatch + 1 : 0;
		if (s.mismatch > 20) trust = -MAX_TRUST;
		s.hidden = p.getEntityId() >= 0 && (Float.isNaN(own) || masked || s.suspicious && trust <= 0
				|| trust <= LYING_AT && !(harmless && own == max));
	}

	private static void heal(State s, float points) {
		s.estimate += points;
		s.taken = Math.max(0, s.taken - points);
	}

	/** Jabłka i pite mikstury: serwer pokazuje, że gracz używa przedmiotu i co trzyma, więc wiemy, kiedy skończył. */
	private static void consume(State s) {
		PlayerEntity p = s.player;
		ItemStack held = p.getStackInHand();
		// Flaga 4 to używanie przedmiotu (w tych mapowaniach błędnie nazwana isSwimming).
		boolean using = p.isSwimming() && held != null && (held.getItem() == Items.GOLDEN_APPLE
				|| held.getItem() == Items.POTION && !PotionItem.isThrowable(held.getData()));
		if (s.eating >= EAT_ENOUGH && !using) consumed(s);
		if (!using || s.food == null || s.food.getItem() != held.getItem() || s.food.getData() != held.getData()) s.eating = 0;
		if (using) {
			s.food = held;
			if (++s.eating >= EAT_TICKS) consumed(s);
		}
		if (s.regen > 0 && --s.regen % s.regenEvery == 0) heal(s, 1);
		if (s.goldLeft > 0 && --s.goldLeft == 0) s.gold = 0;
		if (s.resistance > 0) s.resistance--;
	}

	private static void consumed(State s) {
		s.eating = 0;
		if (s.food.getItem() == Items.POTION) {
			potion(s, Items.POTION.getCustomPotionEffects(s.food), 1);
			return;
		}
		// Działanie jak w 1.8: zwykłe leczy 2 serca, złota głowa 4, zaklęte do pełna; każde daje 2 złote serca.
		boolean enchanted = s.food.getData() > 0;
		boolean head = s.food.hasCustomName() && HEAD_NAME.matcher(s.food.getCustomName()).find();
		regenerate(s, enchanted ? 600 : head ? 200 : 100, enchanted ? 4 : 1);
		s.gold = 4;
		s.goldLeft = 2400;
		s.taken = Math.max(0, s.taken - 4);
		if (enchanted) s.resistance = 6000;
	}

	/** Silniejsze działanie wygrywa, takie samo tylko się przedłuża. */
	private static void regenerate(State s, int ticks, int amplifier) {
		int every = Math.max(1, 50 >> amplifier);
		if (s.regen > 0 && (every > s.regenEvery || every == s.regenEvery && ticks <= s.regen)) return;
		s.regen = ticks;
		s.regenEvery = every;
	}

	private static void potion(State s, List<StatusEffectInstance> effects, double strength) {
		if (effects == null) return;
		for (StatusEffectInstance e : effects) {
			if (e.getEffectId() == StatusEffect.INSTANT_HEALTH.id) heal(s, (int) (strength * (4 << e.getAmplifier()) + 0.5));
			else if (e.getEffectId() == StatusEffect.REGENERATION.id) regenerate(s, (int) (strength * e.getDuration() + 0.5), e.getAmplifier());
		}
		s.estimate = Math.max(1, Math.min(s.player.getMaxHealth(), s.estimate));
	}

	/** Rozbita mikstura: działa do 4 bloków, tym słabiej, im dalej (jak w grze). */
	public static void splash(BlockPos pos, int data) {
		if (world == null) return;
		List<StatusEffectInstance> effects = Items.POTION.getPotionEffects(data);
		if (effects == null || effects.isEmpty()) return;
		double x = pos.getX() + 0.5, y = pos.getY(), z = pos.getZ() + 0.5, nearest = 9;
		// Zdarzenie podaje tylko blok; lecąca mikstura mówi dokładniej, gdzie się rozbiła.
		for (Object o : world.loadedEntities) {
			if (!(o instanceof PotionEntity)) continue;
			PotionEntity potion = (PotionEntity) o;
			double d = potion.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
			if (d >= nearest) continue;
			nearest = d;
			x = potion.x;
			y = potion.y;
			z = potion.z;
		}
		for (State s : STATES.values()) {
			double d = s.player.squaredDistanceTo(x, y, z);
			if (d < 16) potion(s, effects, 1 - Math.sqrt(d) / 4);
		}
	}

	/** Złote serca w punktach; przy szacowanym zdrowiu też szacowane. */
	public static float gold(LivingEntity e) {
		State s = state(e);
		if (s != null && s.shown < 0 && s.hidden) return s.gold;
		// Napis liczy złote serca razem ze zwykłymi, np. 24 to pełne zdrowie i 2 złote serca.
		if (s != null && s.shown >= 0 && !(trust > LYING_AT && agrees(s, e.getHealth()))) return Math.max(0, s.shown - e.getMaxHealth());
		return Math.max(0, e.getAbsorption());
	}

	/** Punkty zdrowia (2 = jedno serce). */
	public static float of(LivingEntity e) {
		float own = e.getHealth();
		State s = state(e);
		if (s == null) return own;
		// Zgodne dane encji są dokładniejsze niż zaokrąglony napis; niezgodnym nie wierzymy.
		if (s.shown >= 0) return trust > LYING_AT && agrees(s, own) ? own : Math.min(s.shown, e.getMaxHealth());
		return s.hidden ? s.estimate : own;
	}

	/** Czy {@link #of} zwraca tylko szacunek, bo serwer ukrywa zdrowie. */
	public static boolean isEstimate(LivingEntity e) {
		State s = state(e);
		return s != null && s.shown < 0 && s.hidden;
	}

	/** Czy napis zgadza się z danymi encji: w punktach, razem ze złotymi sercami albo w całych sercach. */
	private static boolean agrees(State s, float own) {
		float gold = s.player.getAbsorption();
		return Math.abs(s.shown - own) <= 1.01F || Math.abs(s.shown - own - gold) <= 1.01F || s.shown <= 10 && Math.abs(s.shown * 2 - own) <= 1.01F;
	}

	/** Najwyższy napis serwera nad głową (bloki ponad głową) albo 0; serca rysujemy nad nim. */
	public static double nameTop(LivingEntity e) {
		State s = state(e);
		return s == null ? 0 : s.nameTop;
	}

	private static State state(LivingEntity e) {
		State s = e instanceof PlayerEntity ? STATES.get(e.getEntityId()) : null;
		return s != null && s.player == e ? s : null;
	}

	// --- Napisy serwera

	private static float belowName(PlayerEntity p, int slot) {
		if (p.world == null) return -1;
		Scoreboard board = p.world.getScoreboard();
		ScoreboardObjective objective = board.getObjectiveForSlot(slot);
		if (objective == null) return -1;
		String title = objective.getDisplayName().replaceAll("§.", "");
		boolean health = objective.getCriterion() == ScoreboardCriterion.HEALTH
				|| objective.getRenderType() == ScoreboardCriterion.RenderType.HEARTS || HEALTH_NAME.matcher(title).find();
		String name = p.getGameProfile().getName();
		if (!health || !board.playerHasObjective(name, objective)) return -1;
		int score = board.getPlayerScore(name, objective).getScore();
		// Zero u żywego gracza to wynik, którego serwer jeszcze nie ustawił.
		if (score <= 0) return -1;
		return title.contains("%") ? score / 100F * p.getMaxHealth() : score;
	}

	private static float fromTeam(PlayerEntity p, float max) {
		AbstractTeam team = p.getScoreboardTeam();
		if (!(team instanceof Team)) return -1;
		float value = parse(((Team) team).getSuffix(), max);
		return value >= 0 ? value : parse(((Team) team).getPrefix(), max);
	}

	/** „17❤”, „❤ 8.5”, „12/20 HP”, „85% ❤” -> punkty zdrowia; -1, gdy to nie zdrowie. */
	static float parse(String text, float max) {
		if (text == null) return -1;
		String plain = text.replaceAll("§.", "");
		Matcher m = BEFORE_UNIT.matcher(plain);
		if (!m.find()) {
			m = AFTER_UNIT.matcher(plain);
			if (!m.find()) return -1;
		}
		float value = Float.parseFloat(m.group(1).replace(',', '.'));
		if (m.group(2) != null) return value / 100 * max;
		if (m.group(3) != null) {
			float of = Float.parseFloat(m.group(3).replace(',', '.'));
			return of > 0 ? value / of * max : -1;
		}
		return value;
	}

	// --- Szacowanie

	/** Nasz cios w gracza; wołane przed wysłaniem ataku, więc widać jeszcze, czy to cios krytyczny. */
	public static void attacked(LivingEntity target) {
		PlayerEntity me = MinecraftClient.getInstance().player;
		State s = state(target);
		if (s == null || me == null) return;
		// Klikanie w czasie nietykalności nie zmienia obrażeń ciosu, który już trafił.
		if (s.player.hurtTime > 0 && s.sinceAttack <= 10) return;
		boolean critical = me.fallDistance > 0 && !me.onGround && !me.isClimbing() && !me.isTouchingWater()
				&& !me.hasStatusEffect(StatusEffect.BLINDNESS) && me.vehicle == null;
		s.attackDamage = damage(me, s.player, critical);
		s.sinceAttack = 0;
		log(s);
	}

	private static float guessDamage(PlayerEntity p, List<PlayerEntity> players) {
		PlayerEntity nearest = null;
		double best = 25;
		for (PlayerEntity other : players) {
			double d = other == p ? 25 : other.squaredDistanceTo(p);
			if (d < best && other.handSwinging) {
				best = d;
				nearest = other;
			}
		}
		// Bez bijącego obok to strzała, ogień albo upadek.
		return nearest == null ? 1.5F : damage(nearest, p, false);
	}

	private static float damage(PlayerEntity attacker, PlayerEntity target, boolean critical) {
		ItemStack weapon = attacker.getStackInHand();
		float damage = 1;
		if (weapon != null) {
			for (AttributeModifier m : weapon.getAttributes().get("generic.attackDamage")) damage += m.getAmount();
		}
		if (attacker.hasStatusEffect(StatusEffect.STRENGTH)) {
			damage *= 1 + 1.3F * (attacker.getEffectInstance(StatusEffect.STRENGTH).getAmplifier() + 1);
		}
		if (critical) damage *= 1.5F;
		if (weapon != null) damage += EnchantmentHelper.getAttackDamage(weapon, EntityGroup.DEFAULT);
		if (target.method_2611()) damage = (1 + damage) * 0.5F;
		damage *= (25 - Math.min(20, target.getArmorProtectionValue())) / 25F;
		int protection = Math.min(20, EnchantmentHelper.method_3524(target.getArmorStacks(), DamageSource.player(attacker)));
		return damage * (25 - protection) / 25F;
	}

	/** Kilka linii w logu mówi, skąd na danym serwerze bierze się zdrowie; bez nicków. */
	private static void log(State s) {
		long now = System.currentTimeMillis();
		if (logged >= MAX_LOG_LINES || now - lastLog < 3000 || s.player.getEntityId() < 0) return;
		lastLog = now;
		logged++;
		StringBuilder b = new StringBuilder();
		Scoreboard board = s.player.world.getScoreboard();
		for (int slot = 0; slot < 3; slot += 2) {
			ScoreboardObjective o = board.getObjectiveForSlot(slot);
			b.append(slot == 0 ? " tab=" : " podNickiem=").append(o == null ? "-" : o.getDisplayName() + "/" + o.getRenderType());
		}
		Bulion.LOG.info("Zdrowie: encja={}/{} napis={} szacunek={} ukryte={} wynik={} zaufanie={} bezObrazen={} napisyNadGlowa={}{}",
				s.player.getHealth(), s.player.getMaxHealth(), s.shown, s.estimate, s.hidden, of(s.player), trust, harmless, s.nameTop, b);
	}
}
