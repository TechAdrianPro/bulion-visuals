<div align="center">

# Bulion Visuals

**Efekty wizualne PvP dla Minecrafta 1.8.8 i 1.8.9, na Legacy Fabric i Forge**

[![Build](https://github.com/TechAdrianPro/bulion-visuals/actions/workflows/build.yml/badge.svg)](https://github.com/TechAdrianPro/bulion-visuals/actions/workflows/build.yml)
![Minecraft 1.8.8 | 1.8.9](https://img.shields.io/badge/Minecraft-1.8.8%20%7C%201.8.9-e8a23d)
![Legacy Fabric | Forge](https://img.shields.io/badge/loader-Legacy%20Fabric%20%7C%20Forge-e8506a)
[![Licencja MIT](https://img.shields.io/badge/licencja-MIT-blue)](LICENSE)

![Menu moda](docs/images/menu.png)

</div>

> **English:** Bulion Visuals is a client-side visual PvP mod for Minecraft 1.8.8 and 1.8.9 on Legacy Fabric and Forge. Drop the jar for your loader into `mods` and press **Right Shift** in game. The menu can be switched to English in its bottom left corner.

## Funkcje

Mod ma 28 modułów. Każdy włączasz osobno, a do każdego możesz przypisać klawisz.

| Kategoria | Moduły |
|---|---|
| **HUD** | licznik FPS i CPS, klawisze, HUD celu, zbroja, mikstury, współrzędne i ping, scoreboard, lista modułów, własny celownik z edytorem pikseli |
| **Walka** | efekt zabójstwa, oznaczenie celu, serca nad głową, cząsteczki, bąbel i dźwięki trafień, hitboxy |
| **Gracz** | ślad, kręgi skoku, chiński kapelusz |
| **Świat** | podświetlenie bloku, pora dnia, mgła, pełna jasność, cząsteczki otoczenia |
| **Inne** | sztuczny gracz do testów, kolory menu, nowa czcionka |

- **Edytor HUD:** przeciągasz elementy myszą, a kółkiem lub narożnikiem zmieniasz ich rozmiar.
- **Menu po polsku i angielsku,** z wyszukiwarką i własnymi kolorami.
- **Serca nad głową** korzystają z liczby pod nickiem, listy graczy i napisów serwera. Gdy serwer ukrywa zdrowie, mod je szacuje i oznacza znakiem `~`.

### Podświetlenie bloku

![Style podświetlenia bloku: ramka, narożniki, skaner i biegnące światło](docs/images/block-highlight.png)

### Efekty zabójstwa

![Dziewięć efektów zabójstwa, każdy w trzech momentach animacji](docs/images/kill-effects.png)

## Instalacja

1. Zainstaluj loader dla swojej wersji gry: [Legacy Fabric](https://legacyfabric.net/) (loader 0.20.1 lub nowszy) albo [Forge](https://files.minecraftforge.net/).
2. Pobierz jeden plik z [wydań](https://github.com/TechAdrianPro/bulion-visuals/releases). Wydanie [nightly](https://github.com/TechAdrianPro/bulion-visuals/releases/tag/nightly) ma zawsze najnowszy build z gałęzi `main`.
3. Wrzuć go do folderu `mods` i włącz grę.

| Loader | Minecraft 1.8.8 | Minecraft 1.8.9 |
|---|---|---|
| Legacy Fabric | `bulion-visuals-legacy-fabric-1.8.8-*.jar` | `bulion-visuals-legacy-fabric-1.8.9-*.jar` |
| Forge | `bulion-visuals-forge-1.8.8-*.jar` | `bulion-visuals-forge-1.8.9-*.jar` |

Mod nie wymaga innych modów. Na Forge używaj Javy 8. Nie wrzucaj dwóch wersji naraz.

## Sterowanie

| Klawisz | Działanie |
|---|---|
| **Prawy Shift** | otwiera i zamyka menu |
| **Lewy przycisk** na przełączniku lub **prawy** na nazwie | włącza i wyłącza moduł |
| **Kółko myszy** | przewija menu, a w edytorze HUD zmienia rozmiar |
| **Prawy przycisk** w edytorze HUD | przywraca zwykły rozmiar |

Większość modułów jest na początku wyłączona. Ustawienia zapisują się w `config/bulion.json`.

## Uczciwa gra

Mod zmienia tylko to, co widzisz. Nie celuje, nie klika, nie zwiększa zasięgu, nie zmienia pakietów i nie pokazuje niczego przez ściany. Serwery mają jednak własne zasady, więc przed włączeniem serc nad głową lub hitboxów sprawdź regulamin.

## Budowanie

Potrzebujesz JDK 21.

```sh
git clone https://github.com/TechAdrianPro/bulion-visuals.git
cd bulion-visuals

# Legacy Fabric
./gradlew build -Pminecraft_version=1.8.9

# Forge (po zbudowaniu tej samej wersji dla Legacy Fabric; Linux lub macOS z GNU coreutils)
tools/build-forge.sh 1.8.9
```

Zamiast `1.8.9` możesz podać `1.8.8`. Gotowe pliki są w `build/libs/`.

Kod jest wspólny dla obu loaderów. Wersja na Forge powstaje z gotowego jara Legacy Fabric przez przepisanie nazw na SRG i dołączenie Mixin. GitHub Actions buduje wszystkie cztery warianty po każdej zmianie: push do `main` odświeża wydanie `nightly`, a tag `v*` tworzy zwykłe wydanie. Do obu dołączane są sumy SHA-256.

Opis API modułów i zasady dla programistów są w [AGENTS.md](AGENTS.md).

## Licencja

Kod jest na licencji [MIT](LICENSE). Do jara dołączone są:

- czcionka [Inter](https://github.com/rsms/inter), [SIL Open Font License 1.1](src/main/resources/assets/bulion/font/inter-LICENSE.txt),
- [Mixin](https://github.com/SpongePowered/Mixin) 0.7.11, MIT (tylko wersja na Forge).

Projekt nie jest powiązany z Mojang ani Microsoftem.
