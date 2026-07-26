# Compile un .jar separe pour chacune des 10 sources du pack darkking1.
# Equivalent PowerShell de build-all.sh -- a utiliser si tu veux eviter Git Bash
# (ex. si Git Bash resout un JAVA_HOME/PATH different de ta session PowerShell,
# qui elle fonctionne deja avec `./gradlew --version`).
#
# Usage (depuis n'importe ou) :
#   cd templates\darkking1\scripts
#   .\build-all.ps1
#
# Pour forcer la racine du monorepo au lieu de la detection automatique :
#   .\build-all.ps1 -MonorepoRoot "G:\king2\Nouveau dossier (2)\kingverse_project"

param(
    [string]$MonorepoRoot
)

$ErrorActionPreference = "Stop"

$ModuleDir = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$PropsDir  = Join-Path $ModuleDir "src\main\resources\META-INF\properties"
$ActiveProps = Join-Path $ModuleDir "src\main\resources\META-INF\kingverse-extension.properties"
$OutDir = Join-Path $ModuleDir "build\libs"

function Find-MonorepoRoot {
    param([string]$StartDir)
    $dir = $StartDir
    while ($dir) {
        if (Test-Path (Join-Path $dir "gradlew.bat")) {
            return $dir
        }
        $parent = Split-Path $dir -Parent
        if ($parent -eq $dir) { break }
        $dir = $parent
    }
    return $null
}

if (-not $MonorepoRoot) {
    $MonorepoRoot = Find-MonorepoRoot -StartDir $ModuleDir
}

if (-not $MonorepoRoot -or -not (Test-Path (Join-Path $MonorepoRoot "gradlew.bat"))) {
    Write-Error @"
Impossible de trouver gradlew.bat dans un dossier parent de darkking1/.

darkking1 doit se trouver a l'interieur du monorepo complet de ton app
KingVerse (celui qui contient gradlew.bat, settings.gradle.kts et le module
extension-sdk). Relance avec :
  .\build-all.ps1 -MonorepoRoot "chemin\vers\le\monorepo"
"@
    exit 1
}

Write-Host "Monorepo detecte : $MonorepoRoot"
Push-Location $MonorepoRoot
try {
    $propsFiles = Get-ChildItem -Path $PropsDir -Filter "kingverse-extension-*.properties"
    foreach ($propsFile in $propsFiles) {
        $id = $propsFile.Name -replace "^kingverse-extension-", "" -replace "\.properties$", ""
        Write-Host "== Build de la source '$id' =="

        Copy-Item $propsFile.FullName $ActiveProps -Force
        & .\gradlew.bat ":templates:darkking1:jar" --rerun
        if ($LASTEXITCODE -ne 0) {
            throw "Echec du build Gradle pour la source '$id' (code $LASTEXITCODE)"
        }

        $builtJar = Join-Path $OutDir "darkking1.jar"
        $renamedJar = Join-Path $OutDir "darkking1-$id.jar"
        Move-Item $builtJar $renamedJar -Force
        Write-Host "   -> $renamedJar"
    }
    Write-Host "Termine : $($propsFiles.Count) jars generes dans $OutDir"
}
finally {
    Pop-Location
}
