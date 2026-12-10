# Graphyte

Uma IA gratuita para a escola, que funciona sem internet. Os alunos perguntam pelo celular e os computadores
do laboratório respondem.

## Como rodar

Abra o terminal na pasta do projeto e rode:

```bash
mvn compile exec:java
```

Quando aparecer `Graphyte no ar!`, abra no navegador um dos endereços mostrados:

- **No próprio PC:** `http://localhost:8080`
- **No celular:** o endereço que começa com `192.168`. O celular precisa estar na mesma rede do PC.

Para desligar, aperte `Ctrl+C`.

| Login   | Senha      | Quem é        | O que acessa            |
|---------|------------|---------------|-------------------------|
| `ana`   | `123456`   | Aluna         | Chat                    |
| `caio`  | `123456`   | Aluno         | Chat                    |
| `bruno` | `123456`   | Professor     | Chat e painel           |
| `admin` | `admin123` | Administrador | Chat, painel e cadastros |

**Nunca rodou neste PC?** Faça antes a instalação abaixo.

## Instalação no PC principal (só uma vez)

O PC principal é o que roda o Graphyte. Precisa de internet só nesta parte.

**1. Instale os programas:**

```bash
sudo pacman -S jdk-openjdk maven postgresql ollama
```

**2. Ligue o banco de dados:**

```bash
sudo -iu postgres initdb -D /var/lib/postgres/data
sudo systemctl enable --now postgresql
```

**3. Crie o banco do Graphyte:**

```bash
sudo -iu postgres psql -c "CREATE USER graphyte WITH PASSWORD 'graphyte';"
sudo -iu postgres psql -c "CREATE DATABASE graphyte OWNER graphyte;"
```

**4. Ligue a IA e baixe o modelo** (quase 1 GB):

```bash
sudo systemctl enable --now ollama
ollama pull qwen2.5:1.5b
```

**5. Deixe os celulares acessarem o site:**

```bash
sudo ufw allow 8080/tcp
```

Pronto. Agora é só [rodar](#como-rodar).

## Colocar mais um PC para responder

O PC novo só precisa do Ollama. Os dois PCs precisam estar na mesma rede.

### No PC novo

**1. Instale a IA e baixe o modelo:**

```bash
sudo pacman -S ollama
sudo systemctl enable --now ollama
ollama pull qwen2.5:1.5b
```

**2. Deixe a IA aceitar perguntas da rede:**

```bash
sudo mkdir -p /etc/systemd/system/ollama.service.d
printf '[Service]\nEnvironment="OLLAMA_HOST=0.0.0.0"\n' | sudo tee /etc/systemd/system/ollama.service.d/graphyte.conf
sudo systemctl daemon-reload
sudo systemctl restart ollama
```

**3. Libere o firewall para o PC principal.** Troque `IP-DO-PC-PRINCIPAL` pelo endereço que o Graphyte mostra quando
liga, sem o `http://` e sem o `:8080`:

```bash
sudo ufw allow from IP-DO-PC-PRINCIPAL to any port 11434 proto tcp
```

**4. Veja o IP do PC novo** e anote o que começa com `192.168`, sem a `/` e o número do final:

```bash
ip -4 -br addr
```

### No PC principal

**5. Teste a conexão.** Troque `IP-DO-PC-NOVO` pelo que você anotou. Deve aparecer `qwen2.5:1.5b`:

```bash
curl http://IP-DO-PC-NOVO:11434/api/tags
```

**6. Cadastre o PC:** entre no site como `admin`, abra **Painel → Computadores**, preencha o nome e o IP e clique em
**Cadastrar**. Na aba **Laboratório**, a bolinha dele deve ficar verde.

## Se der problema

| Problema | O que fazer |
|---|---|
| `Problema com o banco de dados` | `sudo systemctl start postgresql` |
| `Não foi possível abrir o servidor web` | O Graphyte já está aberto em outro terminal. Feche o outro |
| O celular não abre o site | Confira se está na mesma rede e rode `sudo ufw allow 8080/tcp` |
| "Nenhum computador disponível" | `sudo systemctl start ollama` e espere 10 segundos |
| O `pacman` dá erro 404 | Use `sudo pacman -Syu` no lugar de `sudo pacman -S` |
| A bolinha do PC novo está vermelha | O motivo aparece embaixo do nome dele. Repita os passos 2 e 3 no PC novo |
| O PC novo nunca responde | Com todos livres, responde sempre o primeiro da lista. Para testar, edite o outro e ponha **Ativo: Não** |

## Sobre o código

```
View (view/)  →  BO (bo/)  →  DAO (dao/)  →  PostgreSQL
                    ↓
        balanceamento/ (Strategy)   provedor/ (Factory) → Ollama
```

- **view/**: site, login, chat e painel.
- **bo/**: regras de negócio e o `Coordenador`, que cuida da fila e escolhe o PC.
- **dao/**: acesso ao banco.
- **vo/**: dados que passam entre as camadas (`Usuario`, `Turma`, `Worker`, `Pedido`).
- **Padrões de projeto**: Strategy, Factory, Observer e Template Method.

Para rodar os 54 testes do BO e do DAO: `mvn test`. As configurações ficam em `graphyte.properties`.

![Diagrama de classes](docs/diagrama-classes.png)
