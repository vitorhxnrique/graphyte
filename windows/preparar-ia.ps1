# Instala o Ollama e baixa o modelo da IA. Com -Principal, também deixa a IA aceitar perguntas daquele PC.
param(
    [Parameter(Mandatory)][string]$Modelo,
    [string]$Principal = '',
    [switch]$SemPausa
)
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$pastaDoOllama = "$env:LOCALAPPDATA\Programs\Ollama"

function Passo($texto) {
    Write-Host ''
    Write-Host "==> $texto"
}

function Achar-Ollama {
    if (Test-Path "$pastaDoOllama\ollama.exe") { return "$pastaDoOllama\ollama.exe" }
    $comando = Get-Command ollama.exe -ErrorAction SilentlyContinue
    if ($comando) { return $comando.Source }
}

function Testar-Ollama {
    try {
        Invoke-WebRequest 'http://127.0.0.1:11434' -UseBasicParsing -TimeoutSec 2 | Out-Null
        return $true
    } catch {
        return $false
    }
}

function Esperar-Ollama($segundos) {
    for ($i = 0; $i -lt $segundos; $i++) {
        if (Testar-Ollama) { return $true }
        Start-Sleep 1
    }
    return $false
}

function Instalar-Ollama {
    $instalador = Join-Path $env:TEMP 'OllamaSetup.exe'
    Write-Host 'Baixando o Ollama (uns 2 GB)...'
    curl.exe -fL --retry 3 -o $instalador https://ollama.com/download/OllamaSetup.exe
    if ($LASTEXITCODE -ne 0) { throw 'Não consegui baixar o Ollama. Confira a internet.' }
    $assinatura = Get-AuthenticodeSignature $instalador
    if ($assinatura.Status -ne 'Valid' -or $assinatura.SignerCertificate.Subject -notmatch 'Ollama') {
        Remove-Item $instalador
        throw 'O instalador do Ollama baixado não é o oficial.'
    }
    Write-Host 'Instalando o Ollama...'
    $processo = Start-Process $instalador '/VERYSILENT /SUPPRESSMSGBOXES /NORESTART' -PassThru
    # Espera só o instalador: no fim ele abre o Ollama, que fica ligado.
    $processo.WaitForExit()
    if ($processo.ExitCode -ne 0) { throw "O instalador do Ollama falhou (código $($processo.ExitCode))." }
    Remove-Item $instalador -ErrorAction SilentlyContinue
}

function Ligar-Ollama {
    if (Esperar-Ollama 5) { return }
    $ollama = Achar-Ollama
    $app = Join-Path (Split-Path $ollama) 'ollama app.exe'
    if (Test-Path $app) {
        Start-Process $app
        if (Esperar-Ollama 20) { return }
        Write-Host 'O aplicativo do Ollama não ligou a IA. Ligando direto...'
    }
    Start-Process $ollama 'serve' -WindowStyle Hidden
    if (-not (Esperar-Ollama 60)) { throw 'O Ollama não ligou.' }
}

function Aceitar-PerguntasDaRede {
    [Environment]::SetEnvironmentVariable('OLLAMA_HOST', '0.0.0.0', 'User')
    $env:OLLAMA_HOST = '0.0.0.0'
    Get-Process 'ollama app', 'ollama' -ErrorAction SilentlyContinue | Stop-Process -Force
    Start-Sleep 2
    Ligar-Ollama
    $escutando = Get-NetTCPConnection -LocalPort 11434 -State Listen -ErrorAction SilentlyContinue | Where-Object LocalAddress -In '0.0.0.0', '::'
    if (-not $escutando) {
        throw 'O Ollama não aceitou perguntas da rede. Abra o Ollama, entre em Settings e ligue "Expose Ollama to the network".'
    }
}

$codigo = 0
$registro = Join-Path $env:TEMP 'graphyte-ia.log'
try { Start-Transcript $registro -Force | Out-Null } catch { }
try {
    Passo 'Instalando a IA (Ollama)'
    if (Achar-Ollama) { Write-Host 'O Ollama já está instalado.' } else { Instalar-Ollama }
    Ligar-Ollama

    if ($Principal) {
        Passo 'Deixando a IA aceitar perguntas do PC principal'
        Aceitar-PerguntasDaRede
    }

    Passo "Baixando o modelo da IA ($Modelo)"
    $env:OLLAMA_HOST = '127.0.0.1'
    & (Achar-Ollama) pull $Modelo
    if ($LASTEXITCODE -ne 0) { throw 'Não consegui baixar o modelo. Confira a internet.' }

    Passo 'PRONTO!'
    if ($Principal) {
        $rota = Find-NetRoute -RemoteIPAddress $Principal
        $meuIp = ($rota | Where-Object IPAddress | Select-Object -First 1).IPAddress
        Write-Host 'Agora, no PC principal, abra o Graphyte, clique em Computadores > Novo computador e use:'
        Write-Host ''
        Write-Host "    IP: $meuIp"
        Write-Host '    Porta: 11434'
        if ($rota | Where-Object { $_.NextHop -and $_.NextHop -ne '0.0.0.0' }) {
            Write-Host ''
            Write-Host "ATENÇÃO: $Principal parece ser de outra rede. Confira se os dois PCs estão na mesma."
        }
    } else {
        Write-Host 'A IA está pronta.'
    }
} catch {
    $codigo = 1
    Write-Host ''
    Write-Host "ERRO: $($_.Exception.Message)"
    Write-Host 'Para tentar de novo, abra "Graphyte - preparar a IA" no menu Iniciar.'
}
try { Stop-Transcript | Out-Null } catch { }
if (-not $SemPausa -and ($codigo -ne 0 -or $Principal)) {
    Write-Host ''
    Read-Host 'Aperte Enter para fechar'
}
exit $codigo
