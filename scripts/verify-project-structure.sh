#!/bin/sh
#
# verify-project-structure.sh — Vérifie en quelques secondes, sans lancer Gradle, les
# classes d'erreurs structurelles qui ont déjà cassé la compilation de KingVerse à deux
# reprises : des dossiers de sourceSet mal placés à l'intérieur d'un autre sourceSet,
# ce qui pollue commonMain avec du code androidMain/desktopMain et casse Android ET
# Desktop simultanément (voir le README, section "Correction critique : expect/actual
# en conflit dans data-download").
#
# À exécuter avant tout `./gradlew build`, et particulièrement après avoir créé un
# nouveau module ou un nouveau fichier expect/actual :
#
#   sh scripts/verify-project-structure.sh
#
# Code de sortie 0 si tout est propre, 1 si au moins une anomalie est détectée
# (utilisable tel quel comme étape de CI).

set -u
cd "$(dirname "$0")/.." || exit 1

FAILED=0

echo "== 1. Dossiers de sourceSet imbriqués (src/*/src/*) =="
NESTED=$(find . -path "*/src/*/src/*" -type d 2>/dev/null | grep -v "/build/")
if [ -n "$NESTED" ]; then
    echo "  ANOMALIE : dossier 'src' trouvé à l'intérieur d'un autre 'src' :"
    echo "$NESTED" | sed 's/^/    /'
    echo "  -> C'est exactement la classe de bug qui a cassé data-download : un"
    echo "     androidMain/desktopMain créé par erreur DANS commonMain au lieu d'à côté."
    FAILED=1
else
    echo "  OK : aucun sourceSet imbriqué."
fi

echo
echo "== 2. Chemins de package dupliqués (dev/kingverse apparaissant deux fois) =="
DUP_PATH=$(find . -type f -name "*.kt" 2>/dev/null | grep -v "/build/" | grep -E "(dev/kingverse.*){2,}")
if [ -n "$DUP_PATH" ]; then
    echo "  ANOMALIE : chemin suspect (signature d'un dossier copié/collé au mauvais endroit) :"
    echo "$DUP_PATH" | sed 's/^/    /'
    FAILED=1
else
    echo "  OK : aucun chemin dupliqué."
fi

echo
echo "== 3. Plugin Android présent partout où androidTarget() est déclaré =="
BROKEN_ANDROID=0
for f in $(find . -name "build.gradle.kts" -not -path "./build.gradle.kts" -not -path "*/build/*"); do
    if grep -q "androidTarget()" "$f" 2>/dev/null && ! grep -q "androidLibrary\|androidApplication" "$f" 2>/dev/null; then
        echo "  ANOMALIE : $f déclare androidTarget() sans plugin Android."
        BROKEN_ANDROID=1
        FAILED=1
    fi
done
[ "$BROKEN_ANDROID" -eq 0 ] && echo "  OK : plugin Android cohérent partout."

echo
echo "== 4. Équilibrage des accolades/parenthèses (build.gradle.kts et *.kt) =="
UNBALANCED=0
for f in $(find . \( -name "build.gradle.kts" -o -name "*.kt" \) -not -path "*/build/*" 2>/dev/null); do
    OPEN=$(tr -cd '{' < "$f" | wc -c)
    CLOSE=$(tr -cd '}' < "$f" | wc -c)
    if [ "$OPEN" != "$CLOSE" ]; then
        echo "  ANOMALIE : $f ($OPEN '{' vs $CLOSE '}')"
        UNBALANCED=1
        FAILED=1
    fi
done
[ "$UNBALANCED" -eq 0 ] && echo "  OK : tous les fichiers sont équilibrés."

echo
echo "== 5. Cohérence sourceSet déclaré vs dossiers réels sur disque =="
python3 - << 'PYEOF'
import os, glob, sys

modules = [os.path.dirname(f) for f in glob.glob("**/build.gradle.kts", recursive=True) if f != "build.gradle.kts"]
anomalies = []
for mod in sorted(modules):
    build_file = os.path.join(mod, "build.gradle.kts")
    content = open(build_file, encoding="utf-8").read()
    is_kmp = "kotlinMultiplatform" in content
    has_android = "androidTarget()" in content
    has_desktop = 'jvm("desktop")' in content

    expected = set()
    if is_kmp:
        expected |= {"commonMain", "commonTest"}
        if has_android:
            expected.add("androidMain")
        if has_desktop:
            expected.add("desktopMain")
    else:
        expected.add("main")

    src_dir = os.path.join(mod, "src")
    actual_dirs = set()
    if os.path.isdir(src_dir):
        actual_dirs = {d for d in os.listdir(src_dir) if os.path.isdir(os.path.join(src_dir, d))}

    unexpected = actual_dirs - expected
    if unexpected:
        anomalies.append((mod, unexpected))

if anomalies:
    print("  ANOMALIE : dossier(s) inattendu(s) par rapport aux cibles déclarées :")
    for mod, dirs in anomalies:
        print(f"    {mod} : {sorted(dirs)}")
    sys.exit(1)
else:
    print("  OK : structure des sourceSets cohérente sur tous les modules.")
PYEOF
[ $? -ne 0 ] && FAILED=1

echo
echo "== 6. Complétude heuristique du graphe Koin (types demandés vs types fournis) =="
echo "     (heuristique texte, pas un vrai vérificateur de types — les faux positifs"
echo "      sont possibles, mais un binding manquant comme celui d'ExtensionGateway"
echo "      qui a causé le crash au lancement doit être détecté ici)"
python3 - << 'PYEOF'
import re, glob, sys

# 1) Types fournis par les modules Koin : single<X>/factory<X>, ou single { X(...) }
#    (auto-binding par type concret), plus les qualifiers named() qu'on ignore (les
#    Dispatchers de core-common sont un cas particulier volontairement exclu).
provided = set()
module_files = glob.glob("**/*Module.kt", recursive=True)
module_bodies = {f: open(f, encoding="utf-8").read() for f in module_files}

for body in module_bodies.values():
    for m in re.finditer(r'single<(\w+)>|factory<(\w+)>', body):
        provided.add(m.group(1) or m.group(2))
    # single { ClassName(...) } sans <Interface> explicite -> ClassName lui-même est fourni
    for m in re.finditer(r'(?:single|factory)\s*\{\s*(\w+)\(', body):
        provided.add(m.group(1))
    # les initialisations "manuelles" comme DatabaseDriverFactory()/KingVerseDatabase(...)
    # dans les platform modules d'app-android / app-desktop comptent aussi comme fournies.

# On ajoute les bindings définis dans les fichiers d'application (platform modules),
# hors du pattern *Module.kt.
for f in glob.glob("app-*/src/**/*.kt", recursive=True):
    body = open(f, encoding="utf-8").read()
    for m in re.finditer(r'single(?:<\w+>)?\s*\{\s*(\w+)\(', body):
        provided.add(m.group(1))
    # single<Interface> { Impl(...) } : l'interface elle-même compte aussi comme fournie
    # (c'est le type que get() va demander côté consommateur, ex. BackgroundDownloadScheduler
    # dans KoinBootstrap.kt/Main.kt) — sans cette ligne, seul le type concret (Impl) était
    # enregistré, jamais l'interface, faux positif sur tout binding de plateforme typé.
    for m in re.finditer(r'single<(\w+)>\s*\{', body):
        provided.add(m.group(1))

# 2) Pour chaque classe instanciée dans un module Koin via get()/get(), on résout ses
#    paramètres de constructeur déclarés ailleurs dans le projet, et on vérifie que
#    chaque paramètre de type "get()" simple correspond à un type fourni.
all_kt = {}
for f in glob.glob("**/*.kt", recursive=True):
    if "/build/" in f:
        continue
    all_kt[f] = open(f, encoding="utf-8").read()

def find_constructor_params(class_name):
    for body in all_kt.values():
        m = re.search(r'class ' + re.escape(class_name) + r'\s*\(([^)]*(?:\([^)]*\)[^)]*)*)\)', body, re.DOTALL)
        if m:
            params_block = m.group(1)
            params = []
            for line in params_block.split(","):
                line = line.strip()
                if not line:
                    continue
                pm = re.search(r':\s*([\w.]+)', line)
                has_default = "=" in line
                if pm:
                    params.append((pm.group(1), has_default))
            return params
    return None

problems = []
for body in module_bodies.values():
    # Repérage du nom de classe instanciée dans chaque bloc single/factory, puis
    # extraction des arguments par comptage de profondeur de parenthèses (une regex
    # naïve du type [^)]* échoue dès que les arguments contiennent eux-mêmes des
    # parenthèses, ce qui est TOUJOURS le cas ici puisque get() en contient).
    for m in re.finditer(r'(?:single|factory)(?:<\w+>)?\s*\{\s*(\w+)\(', body):
        class_name = m.group(1)
        start = m.end()  # juste après la parenthèse ouvrante de ClassName(
        depth = 1
        i = start
        while i < len(body) and depth > 0:
            if body[i] == '(':
                depth += 1
            elif body[i] == ')':
                depth -= 1
            i += 1
        args = body[start:i - 1]

        if "get(" not in args:
            continue  # pas de dépendance à vérifier (ex: constructeur sans arg)
        params = find_constructor_params(class_name)
        if not params:
            continue  # classe non trouvée en local (ex: type externe) -> hors périmètre heuristique
        n_positional_get = len(re.findall(r'get\(\)', args))
        for i2 in range(min(n_positional_get, len(params))):
            param_type, has_default = params[i2]
            simple_type = param_type.split("<")[0]
            if has_default:
                continue
            if simple_type in ("String", "Int", "Long", "Boolean", "Float", "Double"):
                continue
            if simple_type not in provided:
                problems.append((class_name, simple_type))

if problems:
    print("  ANOMALIE possible : type demandé par un constructeur mais jamais fourni par un module Koin :")
    for cls, t in sorted(set(problems)):
        print(f"    {cls} attend '{t}', introuvable parmi les bindings Koin détectés.")
    sys.exit(1)
else:
    print("  OK (heuristique) : tous les paramètres de constructeur résolus via get() semblent fournis.")
PYEOF
[ $? -ne 0 ] && FAILED=1

echo
echo "== 7. Classe Application déclarée dans AndroidManifest.xml =="
python3 - << 'PYEOF'
import re, glob, os, sys

# Cherche toute classe Kotlin qui étend android.app.Application dans app-android.
app_class = None
app_class_file = None
for f in glob.glob("app-android/**/*.kt", recursive=True):
    body = open(f, encoding="utf-8").read()
    m = re.search(r'class (\w+)\s*:\s*Application\s*\(', body)
    if m:
        app_class = m.group(1)
        app_class_file = f
        break

if app_class is None:
    print("  OK : aucune classe Application personnalisée trouvée (rien à vérifier).")
    sys.exit(0)

manifest_path = "app-android/src/main/AndroidManifest.xml"
if not os.path.isfile(manifest_path):
    print(f"  ANOMALIE : {manifest_path} introuvable.")
    sys.exit(1)

manifest = open(manifest_path, encoding="utf-8").read()
# On accepte android:name=".AppClass" ou le nom pleinement qualifié.
pattern = r'android:name\s*=\s*"\.?' + re.escape(app_class) + r'"'
if re.search(pattern, manifest):
    print(f"  OK : {app_class} ({app_class_file}) est bien déclarée dans {manifest_path}.")
else:
    print(f"  ANOMALIE CRITIQUE : la classe '{app_class}' ({app_class_file}) étend Application")
    print(f"    mais AndroidManifest.xml ne la déclare pas via android:name sur <application>.")
    print(f"    Conséquence réelle déjà observée : Application.onCreate() (donc initKoin())")
    print(f"    n'est jamais exécuté -> crash immédiat au lancement (voir README).")
    sys.exit(1)
PYEOF
[ $? -ne 0 ] && FAILED=1

echo
if [ "$FAILED" -eq 0 ]; then
    echo "=== Toutes les vérifications structurelles sont passées. ==="
    exit 0
else
    echo "=== Au moins une anomalie détectée — corriger avant de lancer ./gradlew build. ==="
    exit 1
fi
