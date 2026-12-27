; One installer for every Windows PC: it holds the app for Intel and AMD (x64) and for
; Qualcomm Snapdragon (ARM64), and puts the right one in place.
; ISCC /DVersion=1.0.9 /DX64=folder /DArm64=folder /O<out> flick.iss
[Setup]
AppId={{B4F1C2D7-8A3E-4C69-9F52-6D0E7A1B3C84}
AppName=Flick
AppVersion={#Version}
AppVerName=Flick {#Version}
AppPublisher=Mohamed Ahmed Hassan
AppPublisherURL=https://github.com/mhassan9021/Flick
AppSupportURL=https://github.com/mhassan9021/Flick/issues
VersionInfoVersion={#Version}
DefaultDirName={autopf}\Flick
DefaultGroupName=Flick
DisableProgramGroupPage=yes
DisableDirPage=auto
; No administrator needed: it installs for the person who runs it.
PrivilegesRequired=lowest
PrivilegesRequiredOverridesAllowed=dialog
MinVersion=10.0.17763
ArchitecturesAllowed=x64compatible or arm64
ArchitecturesInstallIn64BitMode=x64compatible or arm64
Uninstallable=not IsPortableUpdate
CreateUninstallRegKey=not IsPortableUpdate
UninstallDisplayIcon={app}\flick.exe
UninstallDisplayName=Flick
SetupIconFile=..\..\assets\flick.ico
WizardStyle=modern
WizardSmallImageFile=small.bmp
Compression=lzma2/ultra64
SolidCompression=yes
; the copy that finishes an update has no window that could be asked to close
CloseApplications=force
RestartApplications=yes
OutputBaseFilename=Flick-Setup-{#Version}
LicenseFile=..\..\LICENSE

[Tasks]
Name: desktopicon; Description: "Put Flick on the desktop"; Check: not IsPortableUpdate

[Files]
Source: "{#Arm64}\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs; Check: IsArm64
Source: "{#X64}\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs solidbreak; Check: not IsArm64

[InstallDelete]
; an installed copy is not a portable one
Type: files; Name: "{app}\flick.portable"; Check: not IsPortableUpdate

[Icons]
Name: "{autoprograms}\Flick"; Filename: "{app}\flick.exe"; Check: not IsPortableUpdate
Name: "{autodesktop}\Flick"; Filename: "{app}\flick.exe"; Tasks: desktopicon

[Registry]
Root: HKA; Subkey: "Software\Classes\flick"; ValueType: string; ValueData: "URL:Flick"; Flags: uninsdeletekey; Check: not IsPortableUpdate
Root: HKA; Subkey: "Software\Classes\flick"; ValueType: string; ValueName: "URL Protocol"; ValueData: ""; Check: not IsPortableUpdate
Root: HKA; Subkey: "Software\Classes\flick\DefaultIcon"; ValueType: string; ValueData: "{app}\flick.exe,0"; Check: not IsPortableUpdate
Root: HKA; Subkey: "Software\Classes\flick\shell\open\command"; ValueType: string; ValueData: """{app}\flick.exe"" ""%1"""; Check: not IsPortableUpdate
; the app writes this one itself, for its notifications
Root: HKA; Subkey: "Software\Classes\AppUserModelId\Flick.Desktop"; ValueType: none; Flags: dontcreatekey uninsdeletekey; Check: not IsPortableUpdate

[Run]
Filename: "{app}\flick.exe"; Description: "Open Flick"; Flags: nowait postinstall skipifsilent
; an update from inside the app opens it again
Filename: "{app}\flick.exe"; Flags: nowait; Check: ReopenAfterUpdate

[Code]
function IsPortableUpdate: Boolean;
begin
  Result := ExpandConstant('{param:PORTABLEUPDATE|0}') = '1';
end;

function ReopenAfterUpdate: Boolean;
begin
  Result := WizardSilent and (ExpandConstant('{param:NOREOPEN|0}') <> '1');
end;
