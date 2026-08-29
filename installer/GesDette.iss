; Script Inno Setup pour GesDette.
;
; Prérequis avant de compiler ce script : générer l'image d'application
; autonome (exécutable + runtime Java embarqué) avec jpackage. Depuis le
; dossier GesDette (celui qui contient pom.xml), après un `mvn clean compile` :
;
;   jar --create --file target\dist-input\GesDette-app.jar ^
;       --main-class com.entreprise.gesdette.Main -C target\classes .
;
;   (copier aussi dans target\dist-input les jars de dépendances : javafx-*,
;    mysql-connector-j, jbcrypt, openpdf, protobuf-java — voir target\dist-input
;    déjà préparé lors du packaging précédent)
;
;   jpackage --type app-image --name GesDette ^
;       --input target\dist-input ^
;       --main-jar GesDette-app.jar --main-class com.entreprise.gesdette.Main ^
;       --icon src\main\resources\images\icon.ico ^
;       --app-version 1.0.0 --vendor GesDette ^
;       --java-options "--module-path $APPDIR --add-modules javafx.base,javafx.controls,javafx.fxml,javafx.graphics" ^
;       --dest target\jpackage-output
;
; Puis placer un config.properties (modifiable) à côté de GesDette.exe dans
; target\jpackage-output\GesDette avant de compiler ce script.
;
; Compilation : ouvrir ce fichier dans Inno Setup Compiler puis "Build",
; ou en ligne de commande : ISCC.exe installer\GesDette.iss

#define MyAppName "GesDette"
#define MyAppVersion "1.0.0"
#define MyAppPublisher "MET-tech"
#define MyAppExeName "GesDette.exe"
#define MyAppImageDir "..\target\jpackage-output\GesDette"
#define MyAppIconFile "..\src\main\resources\images\icon.ico"

[Setup]
; GUID fixe : NE PAS changer entre les versions, il identifie l'application
; pour que les futures mises à jour se réinstallent par-dessus proprement
; au lieu de créer une seconde entrée dans "Programmes et fonctionnalités".
AppId={{B4B6E6A1-6C3F-4B7E-9C9E-2F6E6E9E6B4A}
AppName={#MyAppName}
AppVersion={#MyAppVersion}
AppPublisher={#MyAppPublisher}
DefaultDirName={autopf}\{#MyAppName}
DefaultGroupName={#MyAppName}
DisableProgramGroupPage=yes
OutputDir=Output
OutputBaseFilename=GesDette-Setup-{#MyAppVersion}
SetupIconFile={#MyAppIconFile}
UninstallDisplayIcon={app}\{#MyAppExeName}
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
ArchitecturesInstallIn64BitMode=x64compatible
PrivilegesRequired=admin

[Languages]
Name: "french"; MessagesFile: "compiler:Languages\French.isl"

[Tasks]
Name: "desktopicon"; Description: "Créer une icône sur le Bureau"; GroupDescription: "Icônes supplémentaires :"

[Files]
; L'appli complète (exécutable + runtime Java embarqué + jars).
Source: "{#MyAppImageDir}\app\*"; DestDir: "{app}\app"; Flags: recursesubdirs ignoreversion
Source: "{#MyAppImageDir}\runtime\*"; DestDir: "{app}\runtime"; Flags: recursesubdirs ignoreversion
Source: "{#MyAppImageDir}\{#MyAppExeName}"; DestDir: "{app}"; Flags: ignoreversion

; config.properties : onlyifdoesntexist -> une mise à jour ne doit jamais
; écraser les paramètres MySQL déjà configurés sur le poste du client.
Source: "{#MyAppImageDir}\config.properties"; DestDir: "{app}"; Flags: onlyifdoesntexist

; Script SQL et documentation fournis pour l'installation initiale de la base.
Source: "..\database\gesdette.sql"; DestDir: "{app}\database"; Flags: ignoreversion
Source: "..\README.md"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{group}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"
Name: "{group}\Configuration base de données"; Filename: "notepad.exe"; Parameters: """{app}\config.properties"""
Name: "{group}\Désinstaller {#MyAppName}"; Filename: "{uninstallexe}"
Name: "{autodesktop}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"; Tasks: desktopicon

[Run]
Filename: "{app}\{#MyAppExeName}"; Description: "Lancer {#MyAppName}"; Flags: nowait postinstall skipifsilent

[UninstallDelete]
; Nettoyage des fichiers générés par l'application à l'exécution (logs, etc.)
Type: filesandordirs; Name: "{app}\logs"
