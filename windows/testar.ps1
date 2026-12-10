# Instala o Graphyte de verdade e confere se funciona. Roda no GitHub: num PC seu, ele mexe no Graphyte instalado.
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
Set-Location (Split-Path $PSScriptRoot)
$passos = @()

trap {
    $texto = @("linha $($_.InvocationInfo.ScriptLineNumber): $($_.Exception.Message)", 'passou por:') + $passos
    foreach ($arquivo in Get-ChildItem "$env:ProgramData\Graphyte\*.log" -ErrorAction SilentlyContinue) {
        $texto += "--- $($arquivo.Name)"
        $texto += Get-Content $arquivo.FullName -Tail 4 -ErrorAction SilentlyContinue
        Copy-Item $arquivo.FullName target\windows -ErrorAction SilentlyContinue
    }
    $texto += '--- processos'
    $texto += Get-Process ollama* -ErrorAction SilentlyContinue | ForEach-Object { "$($_.Id) $($_.ProcessName) $($_.StartTime)" }
    $texto += Get-NetTCPConnection -LocalPort 11434 -ErrorAction SilentlyContinue | ForEach-Object { "$($_.LocalAddress) $($_.State)" }
    foreach ($arquivo in "$env:TEMP\graphyte-ia.log", "$env:LOCALAPPDATA\Ollama\app.log", "$env:LOCALAPPDATA\Ollama\server.log") {
        $texto += "--- $arquivo"
        $texto += Get-Content $arquivo -Tail 20 -ErrorAction SilentlyContinue | ForEach-Object { $_.Substring(0, [Math]::Min(250, $_.Length)) }
    }
    Write-Host ('::error::' + (($texto -join "`n") -replace '%', '%25' -replace "`r", '' -replace "`n", '%0A'))
    exit 1
}
$site = 'http://127.0.0.1:8080'
$programa = "$env:ProgramFiles\Graphyte\Graphyte.exe"

function Exigir($condicao, $texto) {
    if (-not $condicao) { throw "FALHOU: $texto" }
    Write-Host "ok: $texto"
    $script:passos += "ok: $texto"
}

function Instalar($opcoes) {
    $p = Start-Process target\windows\Instalar-Graphyte.exe "/VERYSILENT /SUPPRESSMSGBOXES /NORESTART /LOG=target\windows\instalar.log $opcoes" -PassThru
    $p.WaitForExit()
    Exigir ($p.ExitCode -eq 0) "instalador terminou ($opcoes)"
}

function Abrir {
    Start-Process $programa
    for ($i = 0; $i -lt 90; $i++) {
        try { Invoke-WebRequest $site -UseBasicParsing -TimeoutSec 2 | Out-Null; return } catch { Start-Sleep 1 }
    }
    throw 'FALHOU: o site não abriu.'
}

function Forcar-Fechamento {
    Get-Process Graphyte -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
    Start-Sleep 2
}

function Postar($rota, $dados) {
    $corpo = [Text.Encoding]::UTF8.GetBytes(($dados | ConvertTo-Json -Compress))
    $r = Invoke-WebRequest "$site$rota" -Method Post -Body $corpo -ContentType 'application/json' -WebSession $sessao -UseBasicParsing -TimeoutSec 240
    if ($r.Content -is [byte[]]) { return [Text.Encoding]::UTF8.GetString($r.Content) }
    return $r.Content
}

$sessao = New-Object Microsoft.PowerShell.Commands.WebRequestSession
Instalar ''
Exigir (Get-NetFirewallRule -DisplayName 'Graphyte (site)' -ErrorAction SilentlyContinue) 'firewall liberado'
Exigir ((Invoke-WebRequest 'http://127.0.0.1:11434/api/tags' -UseBasicParsing).Content -match 'qwen2.5:1.5b') 'modelo baixado'

Abrir
Exigir ((Postar '/api/login' @{login = 'user1'; senha = 'user1'}) -match 'user1') 'login do user1'

$resposta = ''
for ($i = 0; $i -lt 6 -and $resposta -notmatch '"fim"'; $i++) {
    if ($i) { Start-Sleep 10 }
    $resposta = Postar '/api/perguntar' @{conversa = $null; pergunta = 'Quanto é 2 + 2? Responda só o número.'; pensar = $false}
}
Write-Host $resposta
Exigir ($resposta -match '"fim"') 'a IA respondeu'

$conversas = (Invoke-WebRequest "$site/api/conversas" -WebSession $sessao -UseBasicParsing).Content
Exigir ($conversas.Length -gt 5) 'conversa guardada'

Forcar-Fechamento
Abrir
$sessao = New-Object Microsoft.PowerShell.Commands.WebRequestSession
Postar '/api/login' @{login = 'user1'; senha = 'user1'} | Out-Null
$depois = (Invoke-WebRequest "$site/api/conversas" -WebSession $sessao -UseBasicParsing).Content
Exigir ($depois -eq $conversas) 'conversa continua lá depois de fechar à força'

$p = Start-Process target\windows\Instalar-Graphyte.exe '/VERYSILENT /SUPPRESSMSGBOXES /NORESTART /SEMIA=sim' -PassThru
$p.WaitForExit()
Exigir ($p.ExitCode -ne 0) 'instalador se recusa a atualizar com o Graphyte aberto'

Forcar-Fechamento
Instalar '/SEMIA=sim'
Abrir
$sessao = New-Object Microsoft.PowerShell.Commands.WebRequestSession
Exigir ((Postar '/api/login' @{login = 'user1'; senha = 'user1'}) -match 'user1') 'funciona depois de atualizar'
Forcar-Fechamento

Instalar '/TIPO=ajudante /PRINCIPAL=192.168.0.10'
$regra = Get-NetFirewallRule -DisplayName 'Graphyte (IA)' | Get-NetFirewallAddressFilter
Exigir ($regra.RemoteAddress -eq '192.168.0.10') 'firewall do ajudante só aceita o principal'
Exigir (Get-NetTCPConnection -LocalPort 11434 -State Listen -ErrorAction SilentlyContinue | Where-Object LocalAddress -In '0.0.0.0', '::') 'IA do ajudante aceita a rede'

$p = Start-Process target\windows\Instalar-Graphyte.exe '/VERYSILENT /SUPPRESSMSGBOXES /NORESTART /TIPO=ajudante /PRINCIPAL=abc' -PassThru
$p.WaitForExit()
Exigir ($p.ExitCode -ne 0) 'endereço inválido é recusado'
Write-Host 'TUDO CERTO'
