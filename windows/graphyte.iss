; Instalador do Graphyte para Windows. Quem chama este arquivo é o montar.ps1.
#ifndef Modelo
  #define Modelo "qwen2.5:1.5b"
#endif

[Setup]
AppId={{6F0B7C1E-5C0C-4E0E-9C0D-3B8B6E2A41D7}
AppName=Graphyte
AppVersion=1.0.0
DefaultDirName={autopf}\Graphyte
DisableDirPage=yes
DisableProgramGroupPage=yes
PrivilegesRequired=admin
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
MinVersion=10.0.17763
CloseApplications=no
SetupIconFile=graphyte.ico
UninstallDisplayIcon={app}\graphyte.ico
OutputDir=..\target\windows
OutputBaseFilename=Instalar-Graphyte
Compression=lzma2
SolidCompression=yes
WizardStyle=modern

[Languages]
Name: "pt"; MessagesFile: "compiler:Languages\BrazilianPortuguese.isl"

[InstallDelete]
Type: filesandordirs; Name: "{app}\app"; Check: EhPrincipal
Type: filesandordirs; Name: "{app}\runtime"; Check: EhPrincipal

[Dirs]
; Os dados ficam fora da pasta do usuário: o PostgreSQL não lida bem com acentos no caminho (C:\Users\João).
Name: "{commonappdata}\Graphyte"; Permissions: users-modify; Check: EhPrincipal

[Files]
Source: "..\target\windows\Graphyte\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs; Check: EhPrincipal
Source: "preparar-ia.ps1"; DestDir: "{app}"; Flags: ignoreversion
Source: "graphyte.ico"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{autoprograms}\Graphyte"; Filename: "{app}\Graphyte.exe"; Check: EhPrincipal
Name: "{autoprograms}\Graphyte - preparar a IA"; Filename: "{sys}\WindowsPowerShell\v1.0\powershell.exe"; Parameters: "{code:ParametrosDaIA}"; IconFilename: "{app}\graphyte.ico"

[Run]
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall delete rule name=""Graphyte (site)"""; Flags: runhidden; Check: EhPrincipal
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall add rule name=""Graphyte (site)"" dir=in action=allow protocol=TCP program=""{app}\Graphyte.exe"" remoteip=localsubnet profile=any"; Flags: runhidden; StatusMsg: "Liberando o site para os celulares..."; Check: EhPrincipal
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall delete rule name=""Graphyte (IA)"""; Flags: runhidden; Check: not EhPrincipal
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall add rule name=""Graphyte (IA)"" dir=in action=allow protocol=TCP localport=11434 remoteip={code:IpDoPrincipal} profile=any"; Flags: runhidden; StatusMsg: "Liberando a IA para o PC principal..."; Check: not EhPrincipal
; Como o usuário de verdade, e não o administrador: o Ollama se instala na conta de quem usa o PC.
Filename: "{sys}\WindowsPowerShell\v1.0\powershell.exe"; Parameters: "{code:ParametrosDaIA}"; Flags: runasoriginaluser; StatusMsg: "Preparando a IA. Na primeira vez demora, são uns 3 GB..."; Check: ComIA
Filename: "{app}\Graphyte.exe"; Description: "Abrir o Graphyte"; Flags: postinstall nowait skipifsilent; Check: EhPrincipal

[UninstallRun]
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall delete rule name=""Graphyte (site)"""; Flags: runhidden; RunOnceId: "FirewallSite"
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall delete rule name=""Graphyte (IA)"""; Flags: runhidden; RunOnceId: "FirewallIA"

[Code]
var
  PaginaTipo: TInputOptionWizardPage;
  PaginaIp: TInputQueryWizardPage;

procedure InitializeWizard;
begin
  PaginaTipo := CreateInputOptionPage(wpWelcome, 'O que este PC vai ser?',
    'O Graphyte usa um PC principal e quantos ajudantes você quiser.',
    'Escolha uma opção:', True, False);
  PaginaTipo.Add('PC principal: roda o Graphyte (só um PC)');
  PaginaTipo.Add('PC ajudante: só responde perguntas');
  if CompareText(ExpandConstant('{param:tipo|principal}'), 'ajudante') = 0 then
    PaginaTipo.SelectedValueIndex := 1
  else
    PaginaTipo.SelectedValueIndex := 0;

  PaginaIp := CreateInputQueryPage(PaginaTipo.ID, 'Qual é o PC principal?',
    'Deixe o Graphyte aberto no PC principal: o endereço aparece na aba Início.',
    'Os dois PCs precisam estar na mesma rede. Exemplo: 192.168.0.10');
  PaginaIp.Add('Endereço do PC principal:', False);
  PaginaIp.Values[0] := ExpandConstant('{param:principal|}');
end;

function EhPrincipal: Boolean;
begin
  Result := PaginaTipo.SelectedValueIndex = 0;
end;

function ComIA: Boolean;
begin
  Result := CompareText(ExpandConstant('{param:semia|nao}'), 'sim') <> 0;
end;

function IpDoPrincipal(Param: String): String;
var
  P: Integer;
begin
  Result := Trim(PaginaIp.Values[0]);
  if Pos('http://', Lowercase(Result)) = 1 then
    Delete(Result, 1, 7);
  P := Pos('/', Result);
  if P > 0 then
    Result := Copy(Result, 1, P - 1);
  P := Pos(':', Result);
  if P > 0 then
    Result := Copy(Result, 1, P - 1);
end;

function IpValido(Ip: String): Boolean;
var
  Resto, Parte: String;
  I, J, P, N: Integer;
begin
  Result := False;
  Resto := Ip + '.';
  for I := 1 to 4 do
  begin
    P := Pos('.', Resto);
    if (P < 2) or (P > 4) then
      Exit;
    Parte := Copy(Resto, 1, P - 1);
    for J := 1 to Length(Parte) do
      if (Parte[J] < '0') or (Parte[J] > '9') then
        Exit;
    N := StrToIntDef(Parte, -1);
    if (N < 0) or (N > 255) then
      Exit;
    Delete(Resto, 1, P);
  end;
  Result := Resto = '';
end;

function ParametrosDaIA(Param: String): String;
begin
  Result := '-NoProfile -ExecutionPolicy Bypass -File "' + ExpandConstant('{app}') + '\preparar-ia.ps1" -Modelo "{#Modelo}"';
  if not EhPrincipal then
    Result := Result + ' -Principal ' + IpDoPrincipal('');
  if WizardSilent then
    Result := Result + ' -SemPausa';
end;

function ShouldSkipPage(PageID: Integer): Boolean;
begin
  Result := (PageID = PaginaIp.ID) and EhPrincipal;
end;

function NextButtonClick(CurPageID: Integer): Boolean;
begin
  Result := True;
  if (CurPageID = PaginaIp.ID) and not IpValido(IpDoPrincipal('')) then
  begin
    SuppressibleMsgBox('Digite o endereço que aparece no PC principal. Exemplo: 192.168.0.10', mbError, MB_OK, IDOK);
    Result := False;
  end;
end;

function GraphyteAberto: Boolean;
var
  Codigo: Integer;
begin
  Result := Exec(ExpandConstant('{cmd}'), '/C tasklist /FI "IMAGENAME eq Graphyte.exe" | find /I "Graphyte.exe"',
    '', SW_HIDE, ewWaitUntilTerminated, Codigo) and (Codigo = 0);
end;

function PrepareToInstall(var NeedsRestart: Boolean): String;
var
  Codigo: Integer;
  PgCtl: String;
begin
  Result := '';
  if not EhPrincipal then
  begin
    if not IpValido(IpDoPrincipal('')) then
      Result := 'O endereço do PC principal não é válido.';
    Exit;
  end;
  if GraphyteAberto then
  begin
    Result := 'O Graphyte está aberto. Clique em "desligar" na janela dele e tente de novo.';
    Exit;
  end;
  { Se o Graphyte foi encerrado à força, o banco pode ter ficado ligado e travaria a atualização. }
  PgCtl := ExpandConstant('{app}\app\pgsql\bin\pg_ctl.exe');
  if FileExists(PgCtl) then
    Exec(PgCtl, 'stop -m fast -w -D "' + ExpandConstant('{commonappdata}\Graphyte\banco') + '"', '',
      SW_HIDE, ewWaitUntilTerminated, Codigo);
end;

function InitializeUninstall: Boolean;
begin
  Result := not GraphyteAberto;
  if not Result then
    SuppressibleMsgBox('O Graphyte está aberto. Clique em "desligar" na janela dele e tente de novo.', mbError, MB_OK, IDOK);
end;
