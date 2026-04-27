#!/bin/bash
# ============================================================
#  run.sh — Compilation et lancement de l'enchère JADE
#  Usage : ./run.sh
# ============================================================

# Chemin vers jade.jar — modifier si nécessaire
JADE_JAR="lib/jade.jar"

# Vérifications préalables
if [ ! -f "$JADE_JAR" ]; then
    echo "❌ jade.jar introuvable dans ./lib/"
    echo "   → Téléchargez JADE depuis https://jade.tilab.com/"
    echo "   → Placez jade.jar dans le dossier lib/"
    exit 1
fi

echo "=== Compilation ==="
mkdir -p bin
javac -cp "$JADE_JAR" -d bin src/auction/*.java

if [ $? -ne 0 ]; then
    echo "❌ Erreur de compilation"
    exit 1
fi
echo "✔ Compilation réussie"

echo ""
echo "=== Lancement de l'enchère ==="
java -cp "bin:$JADE_JAR" auction.AuctionLauncher
