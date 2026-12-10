# Gera o instalador do Windows em target\windows\Instalar-Graphyte.exe.
# Precisa de: JDK 21 ou mais novo, Maven, Inno Setup 6 e internet.
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
Set-Location (Split-Path $PSScriptRoot)

$postgresUrl = 'https://get.enterprisedb.com/postgresql/postgresql-18.7-1-windows-x64-binaries.zip'
$postgresSha256 = 'ead0bbc27fb678fa24dcf86b738981323042abd073c744103bf7f3aed23f9a33'
$saida = 'target\windows'

function Conferir($tarefa) {
    if ($LASTEXITCODE -ne 0) { throw "Falhou: $tarefa (código $LASTEXITCODE)." }
}

if (Test-Path $saida) { Remove-Item $saida -Recurse -Force }
New-Item "$saida\entrada" -ItemType Directory -Force | Out-Null

Write-Host '==> Compilando o Graphyte'
mvn -q package -DskipTests
Conferir 'compilar'
Copy-Item target\graphyte.jar, graphyte.properties "$saida\entrada"

Write-Host '==> Juntando o Java'
# O $APPDIR é trocado pela pasta do programa quando o Graphyte abre.
jpackage --type app-image --name Graphyte --dest $saida --input "$saida\entrada" `
    --main-jar graphyte.jar --main-class Main --icon windows\graphyte.ico `
    --java-options '-Dgraphyte.config=$APPDIR\graphyte.properties' `
    --java-options '-Dgraphyte.postgres=$APPDIR\pgsql'
Conferir 'juntar o Java'

Write-Host '==> Juntando o PostgreSQL'
$zip = "$saida\postgres.zip"
curl.exe -fsSL --retry 3 -o $zip $postgresUrl
Conferir 'baixar o PostgreSQL'
if ((Get-FileHash $zip -Algorithm SHA256).Hash -ne $postgresSha256) {
    throw 'O PostgreSQL baixado não é o esperado.'
}
# Só o servidor: o pacote completo tem 1 GB por causa do pgAdmin, que não é usado.
& "$env:SystemRoot\System32\tar.exe" -xf $zip -C "$saida\Graphyte\app" `
    pgsql/bin pgsql/lib pgsql/share pgsql/server_license.txt pgsql/commandlinetools_3rd_party_licenses.txt
Conferir 'extrair o PostgreSQL'
Get-ChildItem "$saida\Graphyte\app\pgsql\lib" -Recurse -Include *.lib, *.pdb | Remove-Item
Remove-Item $zip

# O PostgreSQL usa as bibliotecas do Visual C++, que um Windows recém-instalado pode não ter.
$vc = Get-ChildItem "$env:ProgramFiles\Microsoft Visual Studio\*\*\VC\Redist\MSVC\*\x64\Microsoft.VC*.CRT" |
    Where-Object FullName -NotMatch 'debug' | Sort-Object FullName | Select-Object -Last 1
if (-not $vc) { throw 'Não achei as bibliotecas do Visual C++ neste PC.' }
Copy-Item "$($vc.FullName)\*.dll" "$saida\Graphyte\app\pgsql\bin" -Force

Write-Host '==> Criando o instalador'
$iscc = "${env:ProgramFiles(x86)}\Inno Setup 6\ISCC.exe"
$modelo = (Select-String -Path graphyte.properties -Pattern '^ollama\.modelo=(.+)$').Matches[0].Groups[1].Value.Trim()
& $iscc /Q "/DModelo=$modelo" windows\graphyte.iss
Conferir 'criar o instalador'
Get-Item "$saida\Instalar-Graphyte.exe" | ForEach-Object { '{0} ({1:N0} MB)' -f $_.FullName, ($_.Length / 1MB) }
