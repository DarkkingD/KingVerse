#!/usr/bin/env bash
# Compile un .jar séparé pour chacune des 10 sources du pack darkking1.
#
# Pourquoi ce script existe : le SDK d'extension KingVerse (voir
# kingverse-extension.properties) ne référence qu'UNE SEULE classe
# (contentSourceClass) par jar. Ce module en contient 10 : il faut donc
# rebuild + swap le manifeste actif pour chacune, puis renommer le jar produit.
#
# Usage (depuis la racine du monorepo KingVerse) :
#   ./templates/darkking1/scripts/build-all.sh
#
# Résultat : templates/darkking1/build/libs/darkking1-<id>.jar pour chaque source.

set -euo pipefail

MODULE_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PROPS_DIR="$MODULE_DIR/src/main/resources/META-INF/properties"
ACTIVE_PROPS="$MODULE_DIR/src/main/resources/META-INF/kingverse-extension.properties"
OUT_DIR="$MODULE_DIR/build/libs"

# Racine du monorepo KingVerse = premier dossier parent contenant "gradlew".
# Ce script ne fait AUCUNE hypothèse sur la profondeur (ça dépend de où tu as
# placé darkking1/) : il remonte l'arborescence jusqu'à le trouver.
# Tu peux aussi forcer l'emplacement toi-même :
#   MONOREPO_ROOT=/chemin/vers/le/monorepo ./scripts/build-all.sh
find_monorepo_root() {
    local dir="$MODULE_DIR"
    while [ "$dir" != "/" ] && [ -n "$dir" ]; do
        if [ -f "$dir/gradlew" ]; then
            echo "$dir"
            return 0
        fi
        dir="$(dirname "$dir")"
    done
    return 1
}

if [ -n "${MONOREPO_ROOT:-}" ]; then
    ROOT="$MONOREPO_ROOT"
elif ROOT="$(find_monorepo_root)"; then
    :
else
    cat >&2 << 'EOF'
Impossible de trouver "gradlew" dans un dossier parent de darkking1/.

Ce module (darkking1) n'est qu'un SOUS-projet : pour le compiler, il doit
être placé à l'intérieur du monorepo complet de ton app KingVerse (celui qui
contient gradlew, settings.gradle.kts et le module extension-sdk — ce sont
justement les fichiers dont darkking1/build.gradle.kts a besoin via
`project(":extension-sdk")`). Le zip que tu as reçu ne contient QUE ce
sous-module, pas le monorepo entier.

Deux solutions :
  1. Si tu as déjà ce monorepo ailleurs sur ta machine : copie le dossier
     darkking1/ dedans (ex. sous templates/), adapte settings.gradle.kts pour
     y inclure ":templates:darkking1", puis relance ce script — ou indique le
     chemin directement :
       MONOREPO_ROOT="/chemin/vers/ton/monorepo" ./scripts/build-all.sh
  2. Si tu n'as pas encore ce monorepo : ce script ne peut rien compiler tant
     qu'il n'existe pas (extension-sdk est indispensable à la compilation).
EOF
    exit 1
fi

if [ ! -f "$ROOT/gradlew" ]; then
    echo "Erreur : $ROOT/gradlew introuvable (MONOREPO_ROOT invalide ?)." >&2
    exit 1
fi

echo "Monorepo détecté : $ROOT"
cd "$ROOT"

for props_file in "$PROPS_DIR"/kingverse-extension-*.properties; do
    id=$(basename "$props_file" | sed 's/kingverse-extension-//; s/\.properties$//')
    echo "== Build de la source '$id' =="

    cp "$props_file" "$ACTIVE_PROPS"
    ./gradlew ":templates:darkking1:jar" --rerun

    mv "$OUT_DIR/darkking1.jar" "$OUT_DIR/darkking1-$id.jar"
    echo "   -> $OUT_DIR/darkking1-$id.jar"
done

echo "Terminé : 10 jars générés dans $OUT_DIR"
