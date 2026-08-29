# Construit l'image d'application autonome de GesDette (exécutable +
# runtime Java embarqué) dans target\jpackage-output\GesDette, prête à être
# empaquetée par le script Inno Setup GesDette.iss.
#
# N'utilise PAS `mvn package` (le plugin shade a besoin de beaucoup de
# mémoire pour fusionner les jars JavaFX et peut planter sur les postes peu
# dotés en RAM) : on construit un jar simple puis on assemble le classpath
# nous-mêmes à partir du dépôt Maven local, ce qui est plus léger.
#
# Prérequis : un JDK 17+ avec jpackage (fourni depuis le JDK 14), et que
# les dépendances aient déjà été téléchargées dans ~\.m2 (via un premier
# `mvn compile` ou `mvn javafx:run`).
#
# Usage : depuis n'importe où : .\installer\build-app-image.ps1

$ErrorActionPreference = "Stop"

$projet = Split-Path -Parent $PSScriptRoot
$m2 = "$env:USERPROFILE\.m2\repository"

$javafxVersion = "21.0.2"
$mysqlVersion = "8.4.0"
$protobufVersion = "3.25.1"
$jbcryptVersion = "0.4"
$openpdfVersion = "1.3.32"
$appVersion = "1.0.0"

Write-Host "Compilation des sources..."
$mvnCandidats = @(
    "C:\Tools\apache-maven-3.9.9\bin\mvn.cmd",
    "$env:USERPROFILE\dev\apache-maven\bin\mvn.cmd",
    "mvn.cmd", "mvn"
)
$mvn = $mvnCandidats | Where-Object { Get-Command $_ -ErrorAction SilentlyContinue -CommandType Application, ExternalScript } | Select-Object -First 1
if (-not $mvn) { $mvn = $mvnCandidats | Where-Object { Test-Path $_ } | Select-Object -First 1 }
if (-not $mvn) { throw "Maven introuvable. Ajuste la variable `$mvnCandidats dans ce script." }

& $mvn "-f" "$projet\pom.xml" "-q" "compile"
if ($LASTEXITCODE -ne 0) { throw "La compilation a échoué (code $LASTEXITCODE)." }

Write-Host "Construction du jar applicatif..."
$distInput = Join-Path $projet "target\dist-input"
New-Item -ItemType Directory -Force -Path $distInput | Out-Null
Get-ChildItem $distInput -Filter *.jar -ErrorAction SilentlyContinue | Remove-Item -Force

$appJar = Join-Path $distInput "GesDette-app.jar"
& jar --create --file $appJar --main-class com.entreprise.gesdette.Main -C "$projet\target\classes" .
if ($LASTEXITCODE -ne 0) { throw "La création du jar a échoué." }

Write-Host "Copie des dépendances..."
$jars = @(
    "org\openjfx\javafx-base\$javafxVersion\javafx-base-$javafxVersion-win.jar",
    "org\openjfx\javafx-base\$javafxVersion\javafx-base-$javafxVersion.jar",
    "org\openjfx\javafx-graphics\$javafxVersion\javafx-graphics-$javafxVersion-win.jar",
    "org\openjfx\javafx-graphics\$javafxVersion\javafx-graphics-$javafxVersion.jar",
    "org\openjfx\javafx-controls\$javafxVersion\javafx-controls-$javafxVersion-win.jar",
    "org\openjfx\javafx-controls\$javafxVersion\javafx-controls-$javafxVersion.jar",
    "org\openjfx\javafx-fxml\$javafxVersion\javafx-fxml-$javafxVersion-win.jar",
    "org\openjfx\javafx-fxml\$javafxVersion\javafx-fxml-$javafxVersion.jar",
    "com\mysql\mysql-connector-j\$mysqlVersion\mysql-connector-j-$mysqlVersion.jar",
    "com\google\protobuf\protobuf-java\$protobufVersion\protobuf-java-$protobufVersion.jar",
    "org\mindrot\jbcrypt\$jbcryptVersion\jbcrypt-$jbcryptVersion.jar",
    "com\github\librepdf\openpdf\$openpdfVersion\openpdf-$openpdfVersion.jar"
)
foreach ($jar in $jars) {
    $source = Join-Path $m2 $jar
    if (-not (Test-Path $source)) { throw "Dépendance introuvable : $source (lance `mvn compile` d'abord pour la télécharger)." }
    Copy-Item $source -Destination $distInput -Force
}

Write-Host "Génération de l'image d'application (jpackage)..."
$jpackageOutput = Join-Path $projet "target\jpackage-output"
if (Test-Path $jpackageOutput) {
    Get-Process GesDette -ErrorAction SilentlyContinue | Stop-Process -Force
    Start-Sleep -Milliseconds 500
    Remove-Item -Recurse -Force $jpackageOutput
}
New-Item -ItemType Directory -Force -Path $jpackageOutput | Out-Null

& jpackage `
    --type app-image `
    --name GesDette `
    --input $distInput `
    --main-jar GesDette-app.jar `
    --main-class com.entreprise.gesdette.Main `
    --icon "$projet\src\main\resources\images\icon.ico" `
    --app-version $appVersion `
    --vendor "GesDette" `
    --java-options "--module-path `$APPDIR --add-modules javafx.base,javafx.controls,javafx.fxml,javafx.graphics" `
    --dest $jpackageOutput
if ($LASTEXITCODE -ne 0) { throw "jpackage a échoué (code $LASTEXITCODE) - vérifie qu'il y a assez de mémoire libre." }

$configCible = Join-Path $jpackageOutput "GesDette\config.properties"
if (-not (Test-Path $configCible)) {
    @"
# Parametres de connexion a la base de donnees MySQL
# Modifiez ces valeurs pour pointer vers le serveur MySQL de votre reseau,
# puis relancez GesDette (aucune reinstallation necessaire).
db.host=localhost
db.port=3306
db.name=gesdette
db.user=root
db.password=
"@ | Set-Content -Path $configCible -Encoding utf8
}

Write-Host ""
Write-Host "Image d'application prête : $jpackageOutput\GesDette" -ForegroundColor Green
Write-Host "Ouvre installer\GesDette.iss dans Inno Setup Compiler et clique sur Build," -ForegroundColor Green
Write-Host "ou lance : ISCC.exe installer\GesDette.iss" -ForegroundColor Green
