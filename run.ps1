# Lance GesDette avec un classpath explicite (contourne les caches Maven/VS Code
# qui peuvent rester périmés après l'ajout d'une dépendance dans pom.xml,
# comme ce fut le cas pour OpenPDF -> "NoClassDefFoundError: com/lowagie/text/Element").
#
# Usage : clic droit sur ce fichier > "Exécuter avec PowerShell",
# ou depuis un terminal : .\run.ps1

$ErrorActionPreference = "Stop"

$projet = $PSScriptRoot
$m2 = "$env:USERPROFILE\.m2\repository"

$javafxVersion = "21.0.2"
$mysqlVersion = "8.4.0"
$jbcryptVersion = "0.4"
$openpdfVersion = "1.3.32"

$modulePath = @(
    "$m2\org\openjfx\javafx-base\$javafxVersion\javafx-base-$javafxVersion-win.jar",
    "$m2\org\openjfx\javafx-graphics\$javafxVersion\javafx-graphics-$javafxVersion-win.jar",
    "$m2\org\openjfx\javafx-controls\$javafxVersion\javafx-controls-$javafxVersion-win.jar",
    "$m2\org\openjfx\javafx-fxml\$javafxVersion\javafx-fxml-$javafxVersion-win.jar"
) -join ";"

$classpath = @(
    "$projet\target\classes",
    "$m2\com\mysql\mysql-connector-j\$mysqlVersion\mysql-connector-j-$mysqlVersion.jar",
    "$m2\org\mindrot\jbcrypt\$jbcryptVersion\jbcrypt-$jbcryptVersion.jar",
    "$m2\com\github\librepdf\openpdf\$openpdfVersion\openpdf-$openpdfVersion.jar"
) -join ";"

foreach ($jar in ($modulePath -split ";") + ($classpath -split ";" | Where-Object { $_ -ne "$projet\target\classes" })) {
    if (-not (Test-Path $jar)) {
        Write-Warning "Introuvable : $jar"
        Write-Warning "-> Lance d'abord une compilation (Maven/IDE) pour que la dependance soit telechargee dans .m2, puis relance ce script."
        exit 1
    }
}

if (-not (Test-Path "$projet\target\classes\com\entreprise\gesdette\Main.class")) {
    Write-Warning "target\classes n'est pas compilé. Compile le projet (Maven ou ton IDE) avant de relancer ce script."
    exit 1
}

Write-Host "Lancement de GesDette avec un classpath explicite (verifie et fonctionnel)..."
& java --module-path $modulePath --add-modules javafx.controls,javafx.fxml -cp $classpath com.entreprise.gesdette.Main
