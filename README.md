# Graphyte

Transforma os computadores do laboratório da escola em um assistente de IA gratuito, privado e sem internet.
Um PC roda o **coordenador** (este projeto, em Java). Os outros rodam o **Ollama** com um modelo pequeno.
Os alunos acessam pelo navegador do celular, na rede da escola.

## Como rodar

São dois papéis diferentes:

- **Coordenador** (um PC): roda este projeto e o PostgreSQL. Siga os passos 1 e 2.
- **PCs do laboratório**: rodam só o Ollama. Siga o passo 3.

Nos exemplos, `192.168.0.10` é o IP do coordenador. Troque pelo IP real. Para os endereços não mudarem,
reserve um IP fixo para cada PC no roteador.

A internet é necessária apenas para instalar os programas, baixar o modelo e, na primeira execução,
para o Maven baixar as bibliotecas.

### 1. PostgreSQL (no coordenador)

As tabelas são criadas sozinhas quando o programa abre (`recursos/schema.sql`).

#### Fedora

O banco roda em um contêiner do podman, com os dados guardados no volume `graphyte-dados`:

```bash
sudo dnf install java-25-openjdk-devel maven podman
podman run -d --name graphyte-pg -p 127.0.0.1:5432:5432 \
  -e POSTGRES_USER=graphyte -e POSTGRES_PASSWORD=graphyte -e POSTGRES_DB=graphyte \
  -v graphyte-dados:/var/lib/postgresql/data docker.io/library/postgres:17-alpine
```

Depois de reiniciar o computador, ligue o banco com `podman start graphyte-pg`.

#### Windows

1. Instale o JDK 21 ou mais novo: `winget install EclipseAdoptium.Temurin.21.JDK`.
2. Baixe o [Maven](https://maven.apache.org/download.cgi), extraia e adicione a pasta `bin` à variável `Path`.
3. Instale o [PostgreSQL](https://www.postgresql.org/download/windows/) e anote a senha do usuário `postgres`.
4. Abra o **SQL Shell (psql)**, entre como `postgres` e rode:

```sql
CREATE USER graphyte WITH PASSWORD 'graphyte';
CREATE DATABASE graphyte OWNER graphyte;
```

#### CachyOS/Arch

```bash
sudo pacman -S postgresql
sudo -iu postgres initdb -D /var/lib/postgres/data
sudo systemctl enable --now postgresql
sudo -iu postgres psql -c "CREATE USER graphyte WITH PASSWORD 'graphyte';"
sudo -iu postgres psql -c "CREATE DATABASE graphyte OWNER graphyte;"
```

### 2. Iniciar o coordenador

Na pasta do projeto, em qualquer sistema:

```bash
mvn compile exec:java
```

Ele mostra os endereços para abrir no navegador, por exemplo `http://192.168.0.10:8080`.

Se os celulares não abrirem a página, libere a porta 8080 no coordenador:

- **Windows** (PowerShell como administrador):
  `New-NetFirewallRule -DisplayName "Graphyte - Site" -Direction Inbound -Protocol TCP -LocalPort 8080 -Action Allow`
- **Linux com ufw** (CachyOS): `sudo ufw allow 8080/tcp`
- **Linux com firewalld** (o Fedora Workstation já vem com ela liberada):
  `sudo firewall-cmd --permanent --add-port=8080/tcp && sudo firewall-cmd --reload`

No primeiro uso, o programa cria:

| Login   | Senha      | Tipo          |
|---------|------------|---------------|
| `admin` | `admin123` | Administrador |
| `bruno` | `123456`   | Professor     |
| `ana`   | `123456`   | Aluna         |
| `caio`  | `123456`   | Aluno         |

Troque essas senhas antes de usar na escola.

Para testar sem nenhum Ollama, mude para `provedor=simulado` no `graphyte.properties` **antes do primeiro
uso**: assim o programa cria 3 PCs fictícios.

### 3. Ollama (a IA local)

Instale o Ollama e baixe o mesmo modelo em cada PC que vai responder perguntas.

Se o coordenador também for responder, basta instalar e baixar o modelo nele: no primeiro uso ele é
cadastrado como "Este PC" (`127.0.0.1:11434`). Não precisa abrir a rede nem mexer no firewall.

**Atenção:** o Ollama não tem senha. Nos outros PCs, libere a porta 11434 **somente para o coordenador**.
Sem isso, qualquer aparelho da rede usa o modelo sem login e sem limite.

#### PCs com Windows

1. Instale com o [OllamaSetup.exe](https://ollama.com/download/windows).
2. No terminal, baixe o modelo: `ollama pull qwen2.5:1.5b`.
3. Feche o Ollama pelo ícone ao lado do relógio.
4. No menu Iniciar, procure **Editar as variáveis de ambiente para sua conta** e crie a variável
   `OLLAMA_HOST` com o valor `0.0.0.0`.
5. Abra o Ollama de novo pelo menu Iniciar. Se o Windows perguntar sobre o firewall, pode cancelar.
6. Abra o PowerShell **como administrador** e rode, trocando o IP pelo do coordenador:

```powershell
# desativa as regras que o Windows possa ter criado para o Ollama
Get-NetFirewallRule -DisplayName "ollama*" -Direction Inbound -ErrorAction SilentlyContinue | Disable-NetFirewallRule
# libera a porta somente para o coordenador
New-NetFirewallRule -DisplayName "Graphyte - Ollama" -Direction Inbound -Protocol TCP -LocalPort 11434 -RemoteAddress 192.168.0.10 -Action Allow
```

O Ollama é instalado para o usuário atual e inicia quando ele entra no Windows. Instale na conta usada no
laboratório e deixe a sessão aberta enquanto o Graphyte estiver em uso.

#### PCs com Fedora

```bash
sudo dnf install ollama
sudo systemctl enable --now ollama
ollama pull qwen2.5:1.5b
sudo systemctl edit ollama
```

No editor que abrir, escreva:

```
[Service]
Environment="OLLAMA_HOST=0.0.0.0"
```

Reinicie o Ollama e limite o acesso ao coordenador:

```bash
sudo systemctl restart ollama
sudo firewall-cmd --permanent --add-rich-rule='rule priority="-10" family="ipv4" source address="192.168.0.10" port port="11434" protocol="tcp" accept'
sudo firewall-cmd --permanent --add-rich-rule='rule priority="-5" family="ipv4" port port="11434" protocol="tcp" reject'
sudo firewall-cmd --reload
```

#### PCs com CachyOS/Arch

Instale o Ollama e baixe o modelo:

```bash
sudo pacman -S ollama
sudo systemctl enable --now ollama
ollama pull qwen2.5:1.5b
```

Se o `pacman` der erro 404, use `sudo pacman -Syu ollama`.

Deixe o Ollama aceitar perguntas da rede:

```bash
sudo mkdir -p /etc/systemd/system/ollama.service.d
printf '[Service]\nEnvironment="OLLAMA_HOST=0.0.0.0"\n' | sudo tee /etc/systemd/system/ollama.service.d/graphyte.conf
sudo systemctl daemon-reload
sudo systemctl restart ollama
```

Libere o firewall (`ufw`) somente para o coordenador, trocando o IP pelo dele:

```bash
sudo ufw allow from 192.168.0.10 to any port 11434 proto tcp
```

Confira com `sudo ufw status` se ele está ativo. Se aparecer `inactive`, o `ufw` não está protegendo a porta.

#### Conferir e cadastrar

No coordenador, o comando abaixo deve listar o modelo (no Windows, use `curl.exe`):

```bash
curl http://IP-DO-PC:11434/api/tags
```

Em qualquer outro computador, o mesmo comando deve falhar. Depois, cadastre o IP em
**Painel → Computadores**. Em **Perguntas ao mesmo tempo**, use um número menor nos PCs mais fracos e
maior nos mais fortes.

Para descobrir o IP de um PC, use `ip -4 -br addr` no Linux ou `ipconfig` no Windows. Os dois PCs precisam estar na
mesma rede.

Para ver o PC novo respondendo, edite os outros no painel e ponha **Ativo: Não**. Com todos livres, o `menos-ocupado`
escolhe sempre o primeiro da lista. Depois, volte todos para **Sim**.

## Configuração (`graphyte.properties`)

| Chave | O que faz |
|---|---|
| `servidor.porta` | Porta do site (padrão 8080) |
| `banco.url`, `banco.usuario`, `banco.senha` | Conexão com o PostgreSQL |
| `provedor` | `ollama` ou `simulado` |
| `ollama.modelo` | Modelo usado em todos os PCs |
| `ollama.timeoutSegundos` | Tempo máximo para um PC começar a responder |
| `ollama.promptSistema` | Instrução enviada ao modelo antes de cada pergunta |
| `balanceamento` | `menos-ocupado` (menor ocupação em relação à capacidade) ou `round-robin` |
| `worker.capacidade` | Capacidade usada quando um PC é cadastrado sem esse valor. Depois, cada PC é ajustado no painel |
| `monitor.intervaloSegundos` | De quanto em quanto tempo o coordenador verifica se cada PC está vivo |
| `simulado.hostsComFalha` | Hosts que falham de propósito no modo simulado, para mostrar o failover |
| `dados.demonstracao` | Cria os usuários de exemplo no primeiro uso |

## Testes

```bash
mvn test
```

São 54 testes JUnit 5 na pasta `testes/`: os do **DAO** usam um banco H2 em memória e os do **BO** usam esse banco
mais uma IA falsa. Eles não precisam do PostgreSQL nem do Ollama ligados.

## Arquitetura

```
View (view/)  →  BO (bo/)  →  DAO (dao/)  →  PostgreSQL
                    ↓
        balanceamento/ (Strategy)   provedor/ (Factory) → Ollama
```

- **vo/**: dados que passam entre as camadas (`Usuario` → `Aluno`, `Professor`, `Administrador`; `Turma`, `Worker`, `Pedido`).
- **dao/**: `Dao<T, ID>` → `DaoJdbc<T>` (abstrata) → `UsuarioDAO`, `TurmaDAO`, `WorkerDAO`, `PedidoDAO`.
- **bo/**: regras de negócio, permissões e o `Coordenador` (fila, distribuição, failover e monitor dos PCs).
- **view/**: servidor HTTP do JDK, login por sessão, chat com streaming, painel e CRUD.
- **Padrões de projeto**: Strategy (balanceamento), Factory (provedor de IA e estratégia),
  Observer (painel avisado quando um PC cai ou volta), Template Method (`ProvedorIABase`, `DaoJdbc`).

![Diagrama de classes](docs/diagrama-classes.png)
