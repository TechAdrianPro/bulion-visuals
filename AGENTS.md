# Bulion Visuals: przewodnik dla programistów

Kliencki mod wyłącznie wizualny. Id `bulion`, pakiet `pl.bulion`, Java 8 (bajtkod), budowany na JDK 21.

## Zasady (obowiązkowe)

- **Prawne:** nie używaj kodu, tekstur, fontów ani dźwięków z innych modów, jeśli ich licencja na to nie pozwala.
  Grafikę generuj w kodzie. Przy kodzie z innych projektów sprawdź licencję i podaj autora.
- **Tylko wizualne:** żadnego reach, aimbota, automatycznych kliknięć, zmiany pakietów ani widzenia
  przez ściany (test głębi w świecie zostaje włączony).
- Teksty w UI po polsku, z polskimi znakami (pliki UTF-8).

## Budowanie

    ./gradlew build                                  # Legacy Fabric 1.8.8
    ./gradlew build -Pminecraft_version=1.8.9        # Legacy Fabric 1.8.9

Na słabszym komputerze dodaj `--no-daemon --max-workers=1`. Jary trafiają do `build/libs/`.

Wersje: Loom 1.16.1 + legacy-looming 1.16.1, yarn `1.8.8+build.604`, loader 0.20.1, Gradle 9.4.0.
Legacy Fabric API **nie jest używane** (brak wydania dla 1.8.8).

## Sprawdzanie nazw w grze

Zmapowany (yarn) jar, po pierwszym buildzie:

    J=$(find ~/.gradle/caches/fabric-loom/minecraftMaven -name '*intermediary-1-v2-1.8.8*.jar' | head -1)
    javap -p -s -cp $J net.minecraft.client.MinecraftClient     # sygnatury i deskryptory
    javap -c -p -cp $J net.minecraft.client.render.GameRenderer # bajtkod (punkty mixinów)

Źródeł nie wygenerowano (`genSources` jest ciężkie pamięciowo).
Biblioteki gry są stare: Gson 2.2.4 (`new JsonParser().parse`), log4j 2.0-beta9, LWJGL 2.

## Podział plików

| Grupa | Rejestracja | Mixiny (config i pakiet) | Moduły |
|---|---|---|---|
| HUD | `modules/HudModules.java` | `bulion.hud.mixins.json`, `mixin/hud` | `modules/hud/` |
| Cząsteczki i trafienia | `modules/ParticleModules.java` | `bulion.particles.mixins.json`, `mixin/particles` | `modules/particles/` |
| Świat | `modules/WorldModules.java` | `bulion.world.mixins.json`, `mixin/world` | `modules/world/` |

Rdzeń (`Bulion`, `module`, `event`, `config`, `render`, `gui`, `mixin/core`) jest wspólny dla wszystkich modułów.
Mixiny dopisuj do tablicy `client` swojego configu; metody w mixinach nazywaj z prefiksem `bulion$`.

## API

`pl.bulion.module.Module(id, nazwa, opis, Category)`; kategorie `HUD`, `COMBAT`, `PLAYER`, `WORLD`, `OTHER`.
`id` jest kluczem w `config/bulion.json`, nie zmieniaj go po wydaniu. Protected `mc()` daje klienta.

Metody do nadpisania (wywoływane tylko dla włączonych modułów):

| Metoda | Kiedy |
|---|---|
| `onTick()` | koniec ticku, świat i gracz istnieją |
| `onRenderHud(float pt)` | po HUD gry (nie przy otwartym F3); w `HudModule` jest final |
| `onRenderWorld(float pt)` | po świecie, przed ręką |
| `onAttack(Entity)` | lokalny gracz atakuje |
| `onTargetGone(LivingEntity, GoneReason)` | cel zaatakowany w ostatnich 10 s: `DEATH` lub `DESPAWN` |
| `onJump()` | skok lokalnego gracza |
| `onKey(int)` | klawisz w grze, kody LWJGL |
| `onEnable()` / `onDisable()` | zmiana stanu; `onEnable` może zajść przy starcie, bez świata i GL |

Wyjątek `RuntimeException` w metodzie zdarzenia loguje się i wyłącza moduł.
Trwające efekty czyść w `onDisable()` i przy zmianie świata (`mc().world`).

Ustawienia (`module.setting`), dodawane przez `add(...)`, same się zapisują i mają edytor w menu:

- `BooleanSetting(id, nazwa, domyślna)`: `get()`
- `NumberSetting(id, nazwa, domyślna, min, max, krok)`: `get()`, `getFloat()`, `getInt()`
- `ModeSetting(id, nazwa, opcje...)`: `get()`, `is(s)`, `getIndex()` (pierwsza domyślna)
- `ColorSetting(id, nazwa, 0xAARRGGBB)`: `get()`

`HudModule(id, nazwa, opis, x, y)` (x, y: ułamek 0..1 ekranu): zaimplementuj `getWidth()`,
`getHeight()`, `draw(x, y, pt, editing)`. Przesuwanie i zapis pozycji działają same.
Przy `editing == true` pokaż przykładowe dane, żeby element nie miał zerowego rozmiaru.

Rysowanie (`pl.bulion.render`), każda metoda przywraca stan GL:

- `Render2D`: `rect`, `roundedRect`, `gradient`, `circle`, `ring`, `line`, `polyline`
- `Render3D` (tylko w `onRenderWorld`, współrzędne świata): `position(entity, pt)`,
  `billboard(x, y, z, bok, obrótStopnie, kolor)`, `polyline`, `circle`
- `Colors.fade(argb, f)`; własne rysowanie otaczaj
  `GlState s = GlState.capture(); try { ... } finally { s.restore(); }`
  (`GlState` nie obejmuje macierzy, tekstury 2D bindowanej ani scissora).

Przy wielu cząsteczkach `billboard` robi osobny draw call i odczyt stanu GL; ogranicz liczbę (rzędu setek).

## Przykład

```java
package pl.bulion.modules.world;

public class JumpRingModule extends Module {
    private final ColorSetting color = add(new ColorSetting("color", "Kolor", 0xFFE8A23D));
    private double[] at;
    private int age;

    public JumpRingModule() {
        super("jumpring", "Krąg skoku", "Okrąg pod nogami po skoku.", Category.WORLD);
    }

    @Override public void onJump() { at = Render3D.position(mc().player, 1); age = 0; }
    @Override public void onTick() { if (at != null && ++age > 20) at = null; }
    @Override protected void onDisable() { at = null; }

    @Override public void onRenderWorld(float pt) {
        if (at != null) Render3D.circle(at[0], at[1] + 0.05, at[2], 0.4 + (age + pt) * 0.05, 2,
                Colors.fade(color.get(), 1 - (age + pt) / 21F));
    }
}
// w WorldModules.register: manager.register(new JumpRingModule());
```

Sterowanie: prawy Shift otwiera menu; kółko przewija; klik w przełącznik (lub PPM w nazwę) włącza moduł;
przy ustawianiu klawisza Delete/Backspace usuwa, Esc anuluje; „Przesuń HUD” otwiera edytor pozycji.

## Napisy i zdrowie
- Napisy tylko przez `render/Fonts` (`draw`, `centered`, `width`, `trim`, `wrap`), nie przez `textRenderer`. Czcionka Inter, licencja SIL OFL 1.1 w `assets/bulion/font/inter-LICENSE.txt`.
- Każdy nowy polski napis musi mieć tłumaczenie w `Lang`.
- Cudze zdrowie tylko przez `util/Health.of(...)`; gdy `Health.isEstimate(...)` jest prawdą, to tylko szacunek i trzeba go oznaczyć „~”. Skąd serwer podaje zdrowie, mówią linie „Zdrowie:” w logu gry.

## Forge
Najpierw zwykłe budowanie dla danej wersji, potem `tools/build-forge.sh 1.8.8` albo `1.8.9`. Skrypt przepisuje nazwy z gotowego jara Fabric na SRG (`tools/ToForge.java`) i dołącza Mixin 0.7.11 (MIT).
- Kod tylko dla Forge: `src/forge`. HUD i celownik idą tam przez zdarzenia Forge, nie mixiny; nowy mixin w `InGameHud.render` na Forge nie zadziała.
- Kod startowy Fabrica: `pl.bulion.fabric`; reszta kodu nie może używać klas Fabrica.
- Obie wersje Forge mają identyczną zawartość; każdy z jarów działa na 1.8.8 i 1.8.9.

## Linie w świecie
Grubość z `GL11.glLineWidth` bywa ignorowana przez sterownik (zawsze 1 piksel). Grube linie rysuj przez `WorldDraw.thickLines()` i `thick(...)`/`boxThick(...)`.
