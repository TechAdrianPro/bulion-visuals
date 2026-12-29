#!/bin/bash
# Jar na Forge z gotowego jara Fabric. Najpierw: ./gradlew build -Pminecraft_version=WERSJA
# Użycie: tools/build-forge.sh 1.8.8|1.8.9
set -euo pipefail
cd "$(dirname "$0")/.."
V=$1; MOD=$(sed -n 's/^mod_version=//p' gradle.properties)
case $V in 1.8.8) F=1.8.8-11.15.0.1655
	SRG=c52c6479413a3779fc745553fa1ca5de17ac0982a6cb1accfff841f93ccc93eb
	FORGE=d4c30ba1022b74b397ddfd9944839fa86b37809b044ffb158761696301750a04;;
1.8.9) F=1.8.9-11.15.1.2318-1.8.9
	SRG=ea6fdd37e68569a378fd149b0ab7cfede1de7fa3e794f4ed81f9018366fbdc51
	FORGE=596512ad5f12f95d8a3170321543d4455d23b8fe649c68580c5f828fe74f6668;;
*) echo "Nieznana wersja $V"; exit 1;; esac
C=build/forge-cache; W=build/forge-$V; mkdir -p $C; rm -rf "$W"; mkdir -p "$W/all"
# Pobiera raz i zawsze sprawdza sumę, żeby do jara nie trafił podmieniony plik.
get() {
	[ -s "$1" ] || { curl -sfL --retry 3 -m 120 -o "$1.tmp" "$2"; mv "$1.tmp" "$1"; }
	echo "$3  $1" | sha256sum -c --quiet -
}
get $C/srg-$V.zip https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp/$V/mcp-$V-srg.zip $SRG
get $C/forge-$V.jar https://maven.minecraftforge.net/net/minecraftforge/forge/$F/forge-$F-universal.jar $FORGE
get $C/mixin.jar https://repo.spongepowered.org/repository/maven-public/org/spongepowered/mixin/0.7.11-SNAPSHOT/mixin-0.7.11-20180703.121122-1.jar da3d6e47b9c12b5a312d89b67bc27e2429d823c09cde8a90299e9fdcc4eefc20
G=~/.gradle; LOOM=$G/caches/fabric-loom
lib() { find $G -name "$1" | sort | tail -1; }
CP="$(lib 'tiny-remapper-0.13*.jar'):$(lib 'mapping-io-*.jar')"
for a in asm asm-commons asm-tree asm-util asm-analysis; do CP="$CP:$(lib "$a-9.*[0-9].jar")"; done
GAME=$(find $LOOM/minecraftMaven -name "*v2-intermediary-$V*.jar" | head -1)
MIXIN=$(find $G/caches -name 'sponge-mixin-*.jar' ! -name '*sources*' | sort | tail -1)
# Różnice względem Fabrica: bez wejścia Fabric i dwóch mixinów zastąpionych zdarzeniami.
unzip -q build/libs/bulion-visuals-$V-$MOD.jar -d $W/in
rm -r $W/in/pl/bulion/fabric $W/in/fabric.mod.json $W/in/META-INF $W/in/pl/bulion/mixin/core/InGameHudMixin.class $W/in/pl/bulion/mixin/hud/CrosshairMixin.class
jar cfM $W/in.jar -C $W/in .
java -Xmx400m -cp "$CP" tools/ToForge.java $LOOM/$V/legacy-intermediary-1-v2.tiny $C/srg-$V.zip "$GAME" $W/in.jar $W/srg.jar "$MIXIN"
unzip -q $C/mixin.jar -d $W/all -x 'META-INF/MANIFEST.MF' 'META-INF/MUMFREY.*' 'META-INF/services/javax*' LICENSE.txt
unzip -p $C/mixin.jar LICENSE.txt > $W/all/LICENSE-Mixin.txt
unzip -qo $W/srg.jar -d $W/all; cp $W/in/*.json $W/all/; cp -r $W/in/assets $W/all/; cp LICENSE $W/all/
python3 -I - "$W/all" <<'P'
import json,sys,glob
for f in glob.glob(sys.argv[1]+'/bulion*.mixins.json'):
    j=json.load(open(f))
    for k in ('client','mixins'):
        if k in j: j[k]=[c for c in j[k] if c not in('InGameHudMixin','CrosshairMixin')]
    # OptiFine i inne mody zmieniają te same klasy: brak jednego miejsca wyłącza efekt zamiast psuć start gry.
    j['required']=False; j['minVersion']='0.7'; j['injectors']={'defaultRequire':0}
    json.dump(j,open(f,'w'),indent=2)
P
mkdir -p $W/src; cp -r src/forge/java/. $W/src/; sed -i "s/@VERSION@/$MOD/" $W/src/pl/bulion/forge/*.java
sed "s/@VERSION@/$MOD/" src/forge/resources/mcmod.info > $W/all/mcmod.info
javac -encoding UTF-8 --release 8 -Xlint:-options -proc:none -cp "$W/srg.jar:$C/forge-$V.jar" -d $W/all $(find $W/src -name '*.java')
printf 'TweakClass: org.spongepowered.asm.launch.MixinTweaker\nTweakOrder: 0\nMixinConfigs: bulion.mixins.json,bulion.hud.mixins.json,bulion.particles.mixins.json,bulion.world.mixins.json\nFMLCorePluginContainsFMLMod: true\nForceLoadAsMod: true\n' > $W/mf
if grep -rqa "net/minecraft/class_" $W/all/pl; then echo "Zostały nieprzetłumaczone nazwy"; exit 1; fi
O=build/libs/bulion-visuals-forge-$V-$MOD.jar; rm -f $O
jar cfm $O $W/mf -C $W/all .
ls -l $O
