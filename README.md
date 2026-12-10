# Graphyte


![Hexagon](imgs/hexagono_animado.gif)

##

Uma IA gratuita e privada, que funciona sem internet. As pessoas perguntam pelo celular e os computadores da rede
respondem. Serve para escolas, empresas, bibliotecas ou até em casa.

## Como usar

O Graphyte tem duas partes:

| Parte | Onde fica | Para que serve |
|---|---|---|
| **Programa** | No PC principal | Gerenciar tudo: computadores, usuários e perguntas |
| **Site** | No navegador do celular ou de outro PC | Só fazer perguntas |

1. Abra o **Graphyte** pelo menu de aplicativos e espere aparecer **● No ar**. Deixe a janela aberta.
2. No celular, na mesma rede, abra o endereço que aparece na aba **Início** e entre com um destes logins:

| Login   | Senha    | Tipo     | Perguntas por dia |
|---------|----------|----------|-------------------|
| `user1` | `user1`  | Comum    | 20                |
| `user2` | `user2`  | Comum    | 20                |
| `user3` | `user3`  | Avançado | 100               |

3. Para desligar, clique em **Desligar**. O site sai do ar para todos.

### Conversas

Cada pessoa pode ter várias conversas no site, e a IA lembra do que já foi dito em cada uma. Para mudar de assunto,
clique em **nova**: a IA responde melhor quando os assuntos não se misturam.

A IA lembra só das últimas 10 perguntas, ou menos se forem muito longas. Apagar uma conversa não devolve as perguntas
do dia.

## Tipos de usuário

| Tipo | Onde usa | O que pode fazer |
|---|---|---|
| **Comum** | No site | Fazer até 20 perguntas por dia e ver as próprias conversas |
| **Avançado** | No site | O mesmo, com até 100 perguntas por dia |
| **Administrador** | No programa | Cadastrar computadores e usuários e ver as perguntas de todos |

O administrador não tem login: é quem está usando o programa no PC principal. Para criar mais logins, use a aba
**Usuários**.

**O Graphyte não está no menu?** Instale primeiro.

## Como instalar

### No Windows 10 ou 11

Baixe o [**Instalar-Graphyte.exe**](https://github.com/vitorhxnrique/graphyte/releases/latest/download/Instalar-Graphyte.exe),
abra e siga as telas. Ele pergunta se o PC vai ser o **principal** ou um
**ajudante**, e faz o resto sozinho. Precisa de internet só na instalação, porque baixa uns 3 GB de IA.

- O Windows avisa que o fornecedor é desconhecido: clique em **Mais informações → Executar assim mesmo**.
- Para atualizar, instale o novo por cima. Os usuários e as conversas continuam.

### No Linux (Arch e derivados)

```bash
git clone https://github.com/vitorhxnrique/graphyte
cd graphyte
./instalar.sh
```

Ele pergunta o que o PC vai ser:

| Opção | Quando escolher |
|---|---|
| **1) PC principal** | É o que roda o Graphyte. Só um PC |
| **2) PC ajudante** | Só responde perguntas. Quantos quiser |

### Colocar um PC ajudante (Deve ser realizado sempre ao trocar de rede)

1. Deixe o Graphyte **ligado no PC principal**. Os dois PCs precisam estar na mesma rede.
2. No PC ajudante, rode o instalador e escolha **2** (no Windows, **PC ajudante**).
3. Quando ele pedir, digite o endereço que aparece na janela do Graphyte do PC principal.
4. No final, ele mostra um IP. No programa do PC principal, abra **Computadores → Novo computador** e cadastre esse IP.

Na lista, a situação dele deve mudar para **Online** em até 10 segundos.

Para ver o ajudante respondendo, edite os outros PCs e desmarque **Ativo**, porque com todos livres responde sempre
o primeiro da lista. Depois, marque de novo.

## Trocar o modelo da IA

Na aba **Início**, escolha outro em **Modelo da IA**. A lista mostra os modelos baixados e quantos PCs têm cada um.
Só responde quem tem o modelo escolhido.

Alguns modelos sabem **pensar antes de responder**: demoram mais, mas acertam mais nas perguntas difíceis. Com um deles
em uso, quem pergunta pode marcar essa opção no site, embaixo da pergunta.

Para baixar um modelo novo, rode em cada PC, com internet:

```bash
ollama pull nome-do-modelo
```

## Se der problema

| Problema | O que fazer |
|---|---|
| A janela diz que o Graphyte já está aberto | Feche o outro, na janela ou no terminal |
| A janela fala de problema com o banco | Rode `./instalar.sh` de novo e escolha **1** |
| O celular não abre o site | Confira se está na mesma rede. Se a janela mostra dois endereços, tente o outro |
| "Nenhum computador disponível" | Veja o motivo na aba **Computadores** |
| O ajudante está offline | Rode `./instalar.sh` **nele** de novo, escolha **2** e confira se o IP mostrado é o mesmo da aba **Computadores** |
| O PC mudou de rede | Os IPs mudam. Rode `./instalar.sh` de novo no ajudante e corrija o IP dele na aba **Computadores** |
| A primeira resposta demora | É normal: a IA está sendo carregada. As próximas são rápidas |
| O `pacman` dá erro 404 | Rode `sudo pacman -Syu` e depois `./instalar.sh` de novo |

Também dá para abrir pelo terminal: `mvn compile exec:java`.

## Sobre o código

```
View (view/)  →  BO (bo/)  →  DAO (dao/)  →  PostgreSQL
                    ↓
        balanceamento/ (Strategy)   provedor/ (Factory) → Ollama
```

- **view/**: o site (login e chat). **view/janela/**: o programa, que usa a biblioteca FlatLaf na aparência.
- **bo/**: regras de negócio e o `Coordenador`, que cuida da fila e escolhe o PC.
- **dao/**: acesso ao banco.
- **vo/**: dados que passam entre as camadas (`Usuario`, `Worker`, `Conversa`, `Pedido`, `Preferencia`).
- **Padrões de projeto**: Strategy, Factory, Observer e Template Method.

Para rodar os 71 testes: `mvn test`. As configurações ficam em `graphyte.properties`.

No Windows, o PostgreSQL e o Java vêm dentro do programa, e o banco fica em `C:\ProgramData\Graphyte`. O instalador é
gerado pelo GitHub a cada mudança (aba **Actions**) ou, num Windows, por `windows\montar.ps1`.

![Diagrama de classes](docs/diagrama-classes.png)
