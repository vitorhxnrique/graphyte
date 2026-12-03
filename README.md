# Graphyte

Transforma os computadores do laboratório da escola em um assistente de IA gratuito, privado e sem internet.
Um PC roda o **coordenador** (este projeto, em Java). Os outros rodam o **Ollama** com um modelo pequeno.
Os alunos acessam pelo navegador do celular, na rede da escola.

## Como rodar

### 1. PostgreSQL (no PC do coordenador)

No CachyOS/Arch, na primeira vez:

```bash
sudo pacman -S postgresql
sudo -iu postgres initdb -D /var/lib/postgres/data
sudo systemctl enable --now postgresql
```

Criar o usuário e o banco do Graphyte:

```bash
sudo -iu postgres psql -c "CREATE USER graphyte WITH PASSWORD 'graphyte';"
sudo -iu postgres psql -c "CREATE DATABASE graphyte OWNER graphyte;"
```

As tabelas são criadas sozinhas quando o programa abre (`recursos/schema.sql`).

### 2. Iniciar o coordenador

```bash
mvn compile exec:java
```

Ele mostra os endereços para abrir no navegador, por exemplo `http://192.168.0.10:8080`.

No primeiro uso, o programa cria:

| Login   | Senha      | Tipo          |
|---------|------------|---------------|
| `admin` | `admin123` | Administrador |
| `bruno` | `123456`   | Professor     |
| `ana`   | `123456`   | Aluna         |
| `caio`  | `123456`   | Aluno         |

Com `provedor=simulado`, ele também cria 3 PCs fictícios. Assim dá para testar sem nenhum Ollama.

### 3. Ollama (a IA local)

O `graphyte.properties` já vem com `provedor=ollama`. No PC do coordenador (CachyOS/Arch):

```bash
sudo pacman -S ollama
sudo systemctl enable --now ollama
ollama pull qwen2.5:1.5b
```

No primeiro uso, o Graphyte cadastra esse PC como worker "Este PC" (`127.0.0.1:11434`).

Para os outros PCs do laboratório, instale o Ollama, baixe o mesmo modelo e libere o acesso pela rede
com `sudo systemctl edit ollama`:

```
[Service]
Environment="OLLAMA_HOST=0.0.0.0"
```

Depois rode `sudo systemctl restart ollama` e cadastre o IP do PC em **Painel → Computadores**.

Para testar sem Ollama, use `provedor=simulado`.

## Configuração (`graphyte.properties`)

| Chave | O que faz |
|---|---|
| `servidor.porta` | Porta do site (padrão 8080) |
| `banco.url`, `banco.usuario`, `banco.senha` | Conexão com o PostgreSQL |
| `provedor` | `ollama` ou `simulado` |
| `ollama.modelo` | Modelo usado em todos os PCs |
| `ollama.timeoutSegundos` | Tempo máximo para um PC começar a responder |
| `ollama.promptSistema` | Instrução enviada ao modelo antes de cada pergunta |
| `balanceamento` | `menos-ocupado` ou `round-robin` |
| `worker.capacidade` | Quantas perguntas cada PC atende ao mesmo tempo. As outras esperam na fila |
| `monitor.intervaloSegundos` | De quanto em quanto tempo o coordenador verifica se cada PC está vivo |
| `simulado.hostsComFalha` | Hosts que falham de propósito no modo simulado, para mostrar o failover |
| `dados.demonstracao` | Cria os usuários de exemplo no primeiro uso |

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
