# Graphyte

Uma IA gratuita para a escola, que funciona sem internet. Os alunos perguntam pelo celular e os computadores
do laboratório respondem.

## Como usar

1. Abra o **Graphyte** pelo menu de aplicativos. A janela dele aparece e o site abre sozinho no navegador.
2. Para usar no celular, conecte na mesma rede do PC e abra o endereço que aparece na janela.
3. Para desligar, clique em **Desligar**.

| Login   | Senha      | Quem é        | O que acessa             |
|---------|------------|---------------|--------------------------|
| `ana`   | `123456`   | Aluna         | Chat                     |
| `caio`  | `123456`   | Aluno         | Chat                     |
| `bruno` | `123456`   | Professor     | Chat e painel            |
| `admin` | `admin123` | Administrador | Chat, painel e cadastros |

**O Graphyte não está no menu?** Instale primeiro.

## Como instalar (só uma vez em cada PC)

Precisa do CachyOS e de internet. O instalador pede a sua senha e faz o resto sozinho.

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

### Colocar um PC ajudante

1. Deixe o Graphyte **ligado no PC principal**. Os dois PCs precisam estar na mesma rede.
2. No PC ajudante, rode o instalador e escolha **2**.
3. Quando ele pedir, digite o endereço que aparece na janela do Graphyte do PC principal.
4. No final, ele mostra um IP. No site, entre como `admin`, abra **Painel → Computadores** e cadastre esse IP.

Na aba **Laboratório**, a bolinha dele deve ficar verde em até 10 segundos.

Para ver o ajudante respondendo, edite os outros PCs no painel e ponha **Ativo: Não**, porque com todos livres responde
sempre o primeiro da lista. Depois, volte para **Sim**.

## Se der problema

| Problema | O que fazer |
|---|---|
| A janela diz que o Graphyte já está aberto | Feche o outro, na janela ou no terminal |
| A janela fala de problema com o banco | Rode `./instalar.sh` de novo e escolha **1** |
| O celular não abre o site | Confira se está na mesma rede. Se a janela mostra dois endereços, tente o outro |
| "Nenhum computador disponível" | Veja o motivo em **Painel → Laboratório** |
| O ajudante está offline | Rode `./instalar.sh` **nele** de novo, escolha **2** e confira se o IP mostrado é o mesmo do painel |
| Mudou de rede (de casa para a escola) | Os IPs mudam. Rode `./instalar.sh` de novo no ajudante e corrija o IP dele no painel |
| A primeira resposta demora | É normal: a IA está sendo carregada. As próximas são rápidas |
| O `pacman` dá erro 404 | Rode `sudo pacman -Syu` e depois `./instalar.sh` de novo |

Também dá para ligar pelo terminal, sem a janela: `mvn compile exec:java`.

## Sobre o código

```
View (view/)  →  BO (bo/)  →  DAO (dao/)  →  PostgreSQL
                    ↓
        balanceamento/ (Strategy)   provedor/ (Factory) → Ollama
```

- **view/**: janela do programa, site, login, chat e painel.
- **bo/**: regras de negócio e o `Coordenador`, que cuida da fila e escolhe o PC.
- **dao/**: acesso ao banco.
- **vo/**: dados que passam entre as camadas (`Usuario`, `Turma`, `Worker`, `Pedido`).
- **Padrões de projeto**: Strategy, Factory, Observer e Template Method.

Para rodar os 54 testes do BO e do DAO: `mvn test`. As configurações ficam em `graphyte.properties`.

![Diagrama de classes](docs/diagrama-classes.png)
