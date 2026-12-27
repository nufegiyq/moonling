#!/bin/bash
# Builds Lumi: the plugin, the Geyser extension and both packs. Needs Python 3 and Java 25 or newer (javac and jar).
# Usage: bash build.sh /path/to/your/paper-server
# That server must have been started once with Geyser installed, so its libraries are there to build against.
set -e
S=$(cd "${1:?the folder of your Paper server}" && pwd); cd "$(dirname "$0")"
G=$(ls "$S"/plugins/Geyser-*.jar | head -1); CP="$(find -L "$S/libraries" -name '*.jar' | tr '\n' ':')$G"
B=${JAVA_HOME:+$JAVA_HOME/bin/}
rm -rf plug/out ext/out; mkdir -p plug/out ext/out
python3 makejava.py        # draws her coat and shape, and writes both packs
"${B}javac" -nowarn -d plug/out -cp "$CP" plug/src/*.java
cp plug/plugin.yml plug/config.yml rig.txt moonling-java.zip plug/out/
"${B}jar" cf Moonling.jar -C plug/out .
"${B}javac" -nowarn -d ext/out -cp "$CP" ext/src/*.java
cp ext/extension.yml ext/out/
"${B}jar" cf MoonlingBedrock.jar -C ext/out .
echo "Done: Moonling.jar, MoonlingBedrock.jar, moonling.mcpack, moonstone_mapping.json, moonling-java.zip"
