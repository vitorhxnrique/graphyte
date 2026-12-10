#!/bin/bash
set -eE
cd "$(dirname "$(readlink -f "$0")")"
trap 'echo; echo "ERRO: a instalação parou aqui. Leia a mensagem acima, corrija e rode ./instalar.sh de novo."' ERR

ler_configuracao() {
    sed -n "s/^$1=//p" graphyte.properties | head -1
}

modelo=$(ler_configuracao ollama.modelo)
porta=$(ler_configuracao servidor.porta)

if command -v pacman > /dev/null; then
    distro=arch
elif command -v apt-get > /dev/null; then
    distro=ubuntu
else
    echo "Este instalador só funciona em distros baseadas em Arch ou Ubuntu."
    exit 1
fi

passo() {
    echo
    echo "==> $1"
}

esperar_ollama() {
    for _ in $(seq 30); do
        curl -s -o /dev/null http://127.0.0.1:11434 && return 0
        sleep 1
    done
    echo "O Ollama não ligou."
    return 1
}

instalar_pacotes() {
    local faltando=()
    for pacote in "$@"; do
        tem_pacote "$pacote" || faltando+=("$pacote")
    done
    if [ ${#faltando[@]} -eq 0 ]; then
        return
    fi
    if [ "$distro" = arch ]; then
        sudo pacman -S --needed "${faltando[@]}"
    else
        sudo apt-get update
        sudo DEBIAN_FRONTEND=noninteractive apt-get install -y "${faltando[@]}"
    fi
}

tem_pacote() {
    if [ "$distro" = arch ]; then
        pacman -Q "$1" > /dev/null 2>&1
    else
        dpkg-query -W -f '${Status}' "$1" 2> /dev/null | grep -q '^install ok installed$'
    fi
}

instalar_java() {
    if [ "$distro" = arch ]; then
        command -v javac > /dev/null || sudo pacman -S --needed jdk-openjdk
        return
    fi
    # Não basta ter o javac: o Java que vem com o Maven não abre janelas. E no Ubuntu 22.04 o padrão é o 11.
    local padrao
    padrao=$(apt-cache depends default-jdk 2> /dev/null | sed -n 's/.*Depends: openjdk-\([0-9]*\)-jdk$/\1/p')
    if [ "${padrao:-0}" -ge 21 ]; then
        instalar_pacotes default-jdk
    else
        instalar_pacotes openjdk-21-jdk
    fi
    local versao
    versao=$(javac -version 2>&1 | sed -n 's/^javac \([0-9]*\).*/\1/p')
    if [ "${versao:-0}" -lt 21 ]; then
        echo "O Graphyte precisa do Java 21 ou mais novo, e este PC está usando o ${versao:-desconhecido}."
        echo "Rode 'sudo update-alternatives --config java' e 'sudo update-alternatives --config javac' e escolha o 21."
        return 1
    fi
}

instalar_ollama() {
    if command -v ollama > /dev/null; then
        echo "O Ollama já está instalado."
    elif [ "$distro" = arch ]; then
        sudo pacman -S --needed ollama
    else
        instalar_pacotes curl zstd
        # Baixa inteiro antes de rodar: se a internet cair no meio, nada é instalado pela metade.
        local script
        script=$(mktemp)
        curl -fsSL https://ollama.com/install.sh -o "$script"
        sh "$script"
        rm -f "$script"
    fi
}

liberar_firewall() {
    if command -v ufw > /dev/null; then
        sudo ufw allow "$@"
    else
        echo "Este PC não usa ufw. Se ele tiver outro firewall, libere a porta nele."
    fi
}

baixar_modelo() {
    passo "Baixando a IA ($modelo). Na primeira vez demora"
    esperar_ollama
    ollama list | grep -q "^$modelo " || ollama pull "$modelo"
}

instalar_principal() {
    passo "Instalando os programas"
    instalar_pacotes maven postgresql curl
    instalar_ollama
    instalar_java

    passo "Ligando o banco de dados"
    # No Ubuntu, o pacote do PostgreSQL já vem com o banco criado.
    if [ "$distro" = arch ]; then
        sudo test -f /var/lib/postgres/data/PG_VERSION || sudo -iu postgres initdb -D /var/lib/postgres/data
    fi
    sudo systemctl enable --now postgresql
    for _ in $(seq 30); do
        pg_isready -q && break
        sleep 1
    done
    local consulta="SELECT 1 FROM pg_roles WHERE rolname = 'graphyte'"
    if [ "$(sudo -iu postgres psql -tAc "$consulta")" != 1 ]; then
        sudo -iu postgres psql -c "CREATE USER graphyte WITH PASSWORD 'graphyte'"
    fi
    consulta="SELECT 1 FROM pg_database WHERE datname = 'graphyte'"
    if [ "$(sudo -iu postgres psql -tAc "$consulta")" != 1 ]; then
        sudo -iu postgres psql -c "CREATE DATABASE graphyte OWNER graphyte"
    fi

    passo "Ligando a IA e liberando o site para os celulares"
    sudo systemctl enable --now ollama
    liberar_firewall "$porta/tcp"

    baixar_modelo

    passo "Preparando o Graphyte e criando o ícone"
    mvn -q package -DskipTests
    chmod +x graphyte.sh
    mkdir -p ~/.local/share/applications
    cat > ~/.local/share/applications/graphyte.desktop <<FIM
[Desktop Entry]
Type=Application
Name=Graphyte
Comment=IA local, sem internet
Exec="$PWD/graphyte.sh"
Icon=$PWD/recursos/icone.svg
Terminal=false
Categories=Utility;
FIM

    echo
    echo "PRONTO! Abra o Graphyte pelo menu de aplicativos."
}

instalar_ajudante() {
    instalar_pacotes curl
    echo
    echo "Deixe o Graphyte ligado no PC principal: a janela dele mostra o endereço."
    local principal
    while true; do
        read -rp "Endereço do PC principal (ex.: 192.168.0.10): " principal
        principal=${principal#http://}
        principal=${principal%%[:/]*}
        if [ -n "$principal" ] && ip route get "$principal" 2> /dev/null | grep -q ' via '; then
            echo "'$principal' é de outra rede. Use o outro endereço que aparece na janela do Graphyte."
            continue
        fi
        if [ -n "$principal" ] && curl -s -m 5 -o /dev/null "http://$principal:$porta"; then
            break
        fi
        echo "Não consegui abrir o Graphyte em '$principal'. Confira se ele está ligado e na mesma rede."
    done

    passo "Instalando a IA"
    instalar_ollama

    passo "Deixando a IA aceitar perguntas do PC principal"
    sudo mkdir -p /etc/systemd/system/ollama.service.d
    printf '[Service]\nEnvironment="OLLAMA_HOST=0.0.0.0"\n' | sudo tee /etc/systemd/system/ollama.service.d/graphyte.conf > /dev/null
    sudo systemctl daemon-reload
    sudo systemctl enable ollama
    sudo systemctl restart ollama
    liberar_firewall from "$principal" to any port 11434 proto tcp

    baixar_modelo

    local meu_ip
    meu_ip=$(ip route get "$principal" | sed -n 's/.* src \([0-9.]*\).*/\1/p')
    echo
    echo "PRONTO! Agora, no PC principal, abra o Graphyte, clique em Computadores > Novo computador e use:"
    echo
    echo "    IP: $meu_ip"
    echo "    Porta: 11434"
}

if [ "$EUID" -eq 0 ]; then
    echo "Rode sem sudo: ./instalar.sh"
    exit 1
fi

echo "=== Instalador do Graphyte ==="
opcao=$1
if [ -z "$opcao" ]; then
    echo
    echo "O que este PC vai ser?"
    echo "  1) PC principal: roda o Graphyte (só um PC)"
    echo "  2) PC ajudante: só responde perguntas"
    read -rp "Digite 1 ou 2: " opcao
fi

case "$opcao" in
    1) instalar_principal ;;
    2) instalar_ajudante ;;
    *) echo "Opção inválida. Digite 1 ou 2."; exit 1 ;;
esac
