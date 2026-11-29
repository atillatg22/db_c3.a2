# Sistema de Biblioteca Escolar

Aplicação de console em Java que controla alunos, livros e empréstimos de uma biblioteca escolar sobre o **MongoDB**, com migração automática dos dados do banco relacional da etapa anterior.

<kbd>Java 11+</kbd> <kbd>MongoDB 4.4</kbd> <kbd>Oracle 21c XE</kbd> <kbd>PostgreSQL</kbd> <kbd>mongodb-driver-sync 5.14</kbd> <kbd>Linux</kbd>

**Vídeo demonstrativo:** _adicionar o link do YouTube aqui_

**Grupo:** Atilla Tayller Gama da Rocha e Luiz Henrique Becalli de Faria ([papéis](#autores))

## Sumário

- [Sobre a disciplina](#sobre-a-disciplina)
- [A proposta do professor](#a-proposta-do-professor)
- [O trabalho](#o-trabalho)
- [Como executar no Linux](#como-executar-no-linux)
- [Como usar](#como-usar)
- [Problemas comuns](#problemas-comuns)
- [Modelagem](#modelagem)
- [Arquitetura](#arquitetura)
- [Decisões técnicas](#decisões-técnicas)
- [Demonstração](#demonstração)
- [Uso de IA](#uso-de-ia)
- [Autores](#autores)

## Sobre a disciplina

**Banco de Dados**, FAESA, semestre 2026/2, prof. Howard Roatti.

A disciplina tem dois trabalhos práticos em sequência sobre o mesmo sistema:

- **C2 (relacional):** o sistema foi construído sobre um banco relacional, com SQL escrito à mão.
- **C3 (não relacional, este repositório):** o mesmo sistema passa a usar o MongoDB. O SQL dá lugar a consultas em documentos, e os dados da C2 são levados para o MongoDB por um script de migração.

## A proposta do professor

Em resumo, com as nossas palavras (o edital completo está em [`docs/referencias/C3_Edital_MongoDB.pdf`](docs/referencias/C3_Edital_MongoDB.pdf)):

- **Reaproveitar o projeto da C2**, trocando o acesso ao banco relacional pelo MongoDB, com pelo menos duas coleções relacionadas.
- **Diagrama relacional** com atributos, chaves, obrigatoriedade e relacionamentos, mesmo com o banco sendo não relacional.
- **Script de criação das coleções:** ler as tabelas da C2 no **Oracle** e criar no MongoDB uma coleção com o nome de cada tabela, com os documentos correspondentes.
- **Programa com menu** (relatórios, inserir, remover, atualizar e sair). A tela de abertura mostra o nome do sistema, os integrantes e quantos documentos cada coleção tem.
- **Relatórios:** pelo menos um com agrupamento (sumarização) e um com junção de coleções.
- **Inserir, remover e atualizar** escolhendo a entidade e o documento. A remoção confere se há documentos dependentes em outra coleção, e a atualização exibe o documento alterado. Depois de cada ação o programa pergunta se o usuário quer continuar.
- **Consultas na linguagem nativa do MongoDB:** só a biblioteca de conexão, sem ferramentas que montem as consultas.
- **Entrega no GitHub:** código organizado, script das coleções, diagrama, vídeo e este README explicando como rodar no Linux.

## O trabalho

O **Sistema de Biblioteca Escolar** registra os alunos, o acervo de livros (com a quantidade de exemplares) e os empréstimos: quem levou qual livro, quando, a data prevista de devolução e a devolução real.

Ele é a evolução do nosso projeto da C2 em PostgreSQL ([repositório da C2](https://github.com/lhbecalli/ProjetoDB_C2/tree/atilla)). As classes de modelo, as telas e o fluxo dos menus continuam os mesmos. Mudaram a conexão, os controllers e os relatórios, que agora usam o driver oficial do MongoDB. O script de migração também é novo.

**Funcionalidades:**

- **Migração** (`migracao.CriarColecoes`): lê `tb_alunos`, `tb_livros` e `tb_emprestimos` no Oracle (ou no PostgreSQL, com `--postgres`), recria as coleções com índices únicos e compara os totais da origem com os do MongoDB.
- **Tela de abertura** com o total de documentos de cada coleção.
- **Quatro relatórios:**
  - total de empréstimos por aluno (`$group`);
  - total de empréstimos por livro, com os exemplares disponíveis (`$group`);
  - empréstimos com o nome do aluno e o título do livro (`$lookup`);
  - empréstimos em atraso, com os dias de atraso (`$lookup`).
- **Inserir, remover e atualizar** alunos, livros e empréstimos, com as regras de negócio da C2 (matrícula única, exemplar disponível, datas coerentes) e remoção em cascata confirmada pelo usuário.

## Como executar no Linux

### Pré-requisitos

- JDK 11 ou superior
- `git` e `curl` (o `curl` baixa os drivers na primeira execução)
- VM da disciplina, com o MongoDB rodando pelo Docker Compose
- O Oracle da VM (origem da migração), com o usuário `system`

No Debian/Ubuntu, instale o Java e as ferramentas:

```bash
sudo apt update
sudo apt install default-jdk git curl
javac -version
```

O `javac -version` precisa mostrar a versão 11 ou superior.

### 1. Ligar os bancos

Ligue a VM e, dentro dela, suba os containers:

```bash
cd ~/database_services
docker compose up -d
docker compose ps
```

No `docker compose ps`, os serviços `mongo` e `oracle` devem aparecer com `STATUS` `Up`: o MongoDB é usado pelo sistema e o Oracle pela migração. Um aviso sobre o atributo `version` ser obsoleto vem do arquivo da VM e pode ser ignorado.

### 2. Baixar o projeto

```bash
git clone https://github.com/atillatg22/db_c3.a2.git
cd db_c3.a2
chmod +x executar.sh
```

Todos os comandos a seguir são executados da raiz do projeto: o programa procura o `config.local.properties` e a pasta `sql/` a partir da pasta atual.

### 3. Configurar a conexão

```bash
cp config.exemplo.properties config.local.properties
```

Abra o `config.local.properties` e preencha com os dados dos bancos da VM. Esse arquivo fica fora do Git.

| Chave | O que informar |
|---|---|
| `mongo.uri` | Troque `USUARIO` e `SENHA` pelos dados do MongoDB da VM |
| `mongo.banco` | Nome do banco do sistema: `biblioteca` |
| `ora.url` | Endereço, porta e nome do serviço do Oracle (só para a migração) |
| `ora.usuario` | Usuário do Oracle |
| `ora.senha` | Senha do Oracle |
| `pg.url`, `pg.usuario`, `pg.senha` | PostgreSQL da C2 (só para a migração com `--postgres`) |

**Credenciais da VM da disciplina.** Os containers da VM do professor são criados pelo `~/database_services/docker-compose.yml` com as credenciais padrão abaixo. Elas valem só dentro dessa VM de laboratório. Se o seu ambiente for outro, use as do seu `docker-compose.yml`.

| Banco | Usuário | Senha | Observação |
|---|---|---|---|
| MongoDB | `mongoadmin` | `secret` | com `authSource=admin` na URI |
| Oracle | `system` | `oracle` | serviço `XEPDB1` |
| PostgreSQL | `postgres` | `postgres` | só com `--postgres` |

Com elas, rodando **dentro da VM**, o arquivo fica assim:

```properties
mongo.uri=mongodb://mongoadmin:secret@localhost:27017/?authSource=admin
mongo.banco=biblioteca
ora.url=jdbc:oracle:thin:@//localhost:1521/XEPDB1
ora.usuario=system
ora.senha=oracle
# so para a migracao com --postgres; o banco do final da URL precisa existir
pg.url=jdbc:postgresql://localhost:5432/db_projetodb
pg.usuario=postgres
pg.senha=postgres
```

Na VM da disciplina, o Oracle é o 21c Express Edition: use o serviço `XEPDB1` (`ora.url=jdbc:oracle:thin:@//localhost:1521/XEPDB1`) e o usuário `system`. As tabelas ficam no schema `SYSTEM`. Escolhemos o `system` de propósito: é um ambiente de laboratório, e criar um usuário próprio seria mais um passo manual antes de rodar o projeto.

Se o programa roda **dentro da VM**, mantenha `localhost` nos endereços. Se roda em **outra máquina**, troque `localhost` pelo IP da VM (o comando `hostname -I`, executado na VM, mostra os endereços dela).

### 4. Testar a conexão

```bash
./executar.sh teste.TesteConexao
```

Na primeira execução o script baixa os drivers para a pasta `lib/`. O teste conecta no MongoDB, mostra a versão do servidor e termina com `RESULTADO: OK`. Ele só faz leituras.

### 5. Criar as coleções (migração)

O script `migracao.CriarColecoes` conecta no Oracle, lê as tabelas da C2 e cria as coleções `tb_alunos`, `tb_livros` e `tb_emprestimos` no MongoDB.

> **Atenção:** as três coleções do banco informado em `mongo.banco` são apagadas e recriadas a cada execução. O que foi cadastrado pelo sistema se perde.

Primeiro, prepare as tabelas no Oracle (scripts da pasta `sql/oracle/`):

```bash
./executar.sh migracao.CriarColecoes --preparar-relacional
```

Pode rodar sempre antes da migração. Na primeira vez ele cria e popula as tabelas (`Tabelas criadas e dados de exemplo inseridos.`). Nas seguintes, avisa `As tabelas ja existem no Oracle. Nada foi alterado.` e não mexe em nada.

Essa opção só mexe no banco relacional. O usuário informado em `ora.usuario` precisa existir antes. No Oracle a criação de tabelas não entra na transação: se algum comando falhar no meio, o script apaga as tabelas que criou nessa execução e mostra o erro. Corrija o problema e rode de novo.

Depois, faça a migração:

```bash
./executar.sh migracao.CriarColecoes
```

No final o script compara o total de linhas de cada tabela com o total de documentos de cada coleção.

Antes de apagar as coleções, o script confere a origem. Se as três tabelas estiverem vazias, ou se houver empréstimos mas `tb_alunos` ou `tb_livros` estiver vazia, a migração é recusada e o MongoDB não é alterado. Se só `tb_emprestimos` estiver vazia, a migração segue com um aviso.

| Opção | O que faz |
|---|---|
| (sem opção) | Lê o Oracle e recria as coleções no MongoDB |
| `--preparar-relacional` | Cria e popula as tabelas no Oracle |
| `--exemplo` | Recria as coleções com dados de exemplo, sem usar banco relacional |
| `--postgres` | Junto das duas primeiras, usa o PostgreSQL (banco da C2) no lugar do Oracle |

A C2 deste grupo foi feita em PostgreSQL. Para migrar direto dele, rode `./executar.sh migracao.CriarColecoes --postgres`.

### 6. Executar o sistema

```bash
./executar.sh
```

O script compila o projeto e inicia o sistema.

Para usar outro banco sem editar o arquivo de configuração (por exemplo, para testes):

```bash
JAVA_OPTS=-Dmongo.banco=biblioteca_teste ./executar.sh
```

#### Alternativa com Maven

Em vez do `executar.sh`, é possível usar o Maven, que precisa estar instalado (`sudo apt install maven`):

```bash
mvn compile exec:java
```

## Como usar

Ao iniciar, o sistema mostra o nome da aplicação, o total de documentos de cada coleção e os integrantes do grupo. Depois, exibe o menu principal:

| Opção | O que faz |
|---|---|
| 1 - Relatorios | Totais por aluno e por livro (agrupamento), empréstimos com aluno e livro e empréstimos em atraso (junção) |
| 2 - Inserir documentos | Escolha a entidade e informe cada atributo |
| 3 - Remover documentos | Escolha a entidade e o documento pelo id, e confirme. Se um aluno ou livro tiver empréstimos, o sistema pergunta se deve removê-los também |
| 4 - Atualizar documentos | Escolha a entidade e o documento pelo id, e altere os atributos. Nos textos e datas, Enter mantém o valor atual; em outros campos o sistema pergunta antes se você quer alterar. O documento atualizado é exibido ao final |
| 0 - Sair | Encerra o programa |

Depois de inserir, remover ou atualizar, o sistema pergunta se você deseja repetir a ação. Se responder não, volta ao menu principal. Não confirmar uma remoção também volta ao menu principal. Datas usam o formato `dd/mm/aaaa`. Na atualização, para apagar um campo opcional de texto (e-mail ou gênero), digite `-`.

Regras aplicadas pelo programa:

- não existem dois alunos com a mesma matrícula;
- a quantidade de exemplares não pode ser negativa, nem menor que o número de empréstimos em aberto do livro;
- o ano de publicação, se informado, vai de 1 até o ano atual;
- a devolução, prevista ou real, não pode ser antes da data do empréstimo;
- a data de devolução não pode ser depois de hoje;
- um livro só pode ser emprestado se houver exemplar disponível;
- ao remover um aluno ou livro com empréstimos, eles só são apagados se você confirmar. Caso contrário, nada é removido.

## Problemas comuns

As duas primeiras mensagens aparecem no sistema. O teste de conexão e a migração mostram o erro original do driver, em inglês (por exemplo, `Timed out while waiting for a server`). Os erros do Oracle começam com o código `ORA-`.

| Mensagem | O que conferir |
|---|---|
| `O MongoDB nao respondeu em 5 segundos` | VM ligada, containers em execução e endereço em `mongo.uri` |
| `O MongoDB recusou o usuario ou a senha` | Usuário e senha em `mongo.uri` (e o `authSource=admin`) |
| `Nao foi possivel ler config.local.properties` | Refaça o passo 3, na raiz do projeto |
| `A chave ora.url nao foi preenchida` (ou outra chave) | Preencha a chave indicada no `config.local.properties` (passo 3) |
| `ORA-12514` (serviço desconhecido) | Nome do serviço no fim de `ora.url`: na VM da disciplina é `XEPDB1` |
| `ORA-01017` (usuário ou senha inválidos) | `ora.usuario` e `ora.senha` |
| `ORA-00942` (tabela ou visão não existe) | As tabelas ainda não existem no Oracle: rode o `--preparar-relacional` (passo 5) |
| Erro de conexão com o Oracle (`IO Error`, `Connection refused`) | O serviço `oracle` está `Up` no `docker compose ps` (passo 1)? O Oracle pode levar alguns minutos para aceitar conexões depois de ligado |

## Modelagem

O diagrama relacional (item 3 do edital) mostra as tabelas da C2, que viraram as coleções da C3 com os mesmos nomes de campos:

![Diagrama relacional](docs/diagrama_relacional.png)

| Coleção | Campos | Índices |
|---|---|---|
| `tb_alunos` | `id_aluno`, `nome`, `matricula`, `turma`, `email` (opcional) | únicos em `id_aluno` e `matricula` |
| `tb_livros` | `id_livro`, `titulo`, `autor`, `genero` (opcional), `ano_publicacao` (opcional), `quantidade_exemplares` | único em `id_livro` |
| `tb_emprestimos` | `id_emprestimo`, `id_aluno`, `id_livro`, `data_emprestimo`, `data_prevista_devolucao`, `data_devolucao` | único em `id_emprestimo`; simples em `id_aluno` e `id_livro` |

**Relacionamentos:** um aluno tem vários empréstimos e um livro aparece em vários empréstimos (1:N). O empréstimo guarda `id_aluno` e `id_livro` como referência, e o programa garante a integridade, já que o MongoDB não tem chave estrangeira.

Exemplo de documento de `tb_emprestimos` (um empréstimo em aberto):

```json
{
  "id_emprestimo": 5,
  "id_aluno": 4,
  "id_livro": 4,
  "data_emprestimo": ISODate("2026-11-04T00:00:00Z"),
  "data_prevista_devolucao": ISODate("2026-11-18T00:00:00Z"),
  "data_devolucao": null
}
```

O esquema completo, com tipos e regras de cada campo, está no [`CONTRATO_BANCO.md`](CONTRATO_BANCO.md).

## Arquitetura

O código segue as camadas do projeto de exemplo do professor:

- **`tela`**: interface de console;
- **`controller`**: regras de negócio e acesso às coleções;
- **`conexion`**: um `MongoClient` único para o programa todo;
- **`model`**: entidades.

Os relatórios ficam em `reports`, e a migração em `migracao`.

```mermaid
flowchart LR
    subgraph MIG["Migração: migracao.CriarColecoes"]
        ORA[("Oracle XEPDB1<br/>tabelas da C2")]
        PG[("PostgreSQL<br/>opcional: --postgres")]
        FR["FonteRelacional<br/>lê as 3 tabelas inteiras"]
        VER{"verificarOrigem"}
        REC["drop + createCollection<br/>índices únicos + insertMany<br/>compara os totais"]
        ORA -->|JDBC| FR
        PG -.->|JDBC| FR
        FR --> VER
        VER -->|origem válida| REC
    end

    MDB[("MongoDB 4.4<br/>banco biblioteca")]
    REC --> MDB

    subgraph APP["Sistema: principal.Principal"]
        U(["Usuário"])
        P["Principal + Menu"]
        S["SplashScreen"]
        T["Telas<br/>Aluno, Livro, Emprestimo"]
        C["Controllers<br/>Aluno, Livro, Emprestimo"]
        R["Relatorios"]
        U --> P
        P --> S
        P --> T
        P --> R
        T --> C
    end

    S -->|countDocuments| MDB
    C -->|"find, insertOne, updateOne, deleteOne, deleteMany"| MDB
    R -->|"aggregate: $group, $lookup"| MDB
```

### Estrutura de pastas

| Pasta | Conteúdo |
|---|---|
| `src/model` | Classes das entidades (`Aluno`, `Livro`, `Emprestimo`) |
| `src/conexion` | Conexão com o MongoDB (e com Oracle e PostgreSQL, usada pela migração) |
| `src/controller` | Acesso às coleções e regras de negócio |
| `src/migracao` | Script de criação das coleções |
| `src/reports` | Relatórios com `aggregate` |
| `src/tela` | Telas de console e leitura dos dados |
| `src/utils` | Montagem dos menus e splash screen |
| `src/principal` | Classe `Principal`, ponto de entrada |
| `src/teste` | Teste de conexão |
| `sql/` | Scripts das tabelas da C2 e dos dados de exemplo (`sql/oracle/` para o Oracle) |
| `docs/` | Diagrama relacional, edital e capturas de tela (`docs/imagens/`) |

## Decisões técnicas

- **Referência em vez de documento embutido.** O empréstimo guarda `id_aluno` e `id_livro`, em vez de copiar o aluno e o livro para dentro dele. Assim o relatório de junção usa `$lookup` (como o edital pede), a remoção consegue contar os empréstimos ligados com `countDocuments`, e alterar um aluno não exige atualizar cópias.
- **Ids numéricos com índice único.** Cada documento tem o id inteiro da C2 (`id_aluno`, `id_livro`, `id_emprestimo`), e o `_id` do MongoDB não aparece na tela. O próximo id é o maior + 1. Índices únicos nos ids e na `matricula` fazem o papel da chave primária e do `UNIQUE` da C2. Se dois cadastros simultâneos chegarem à mesma matrícula, o banco recusa o segundo. Limitação conhecida: dois inserts simultâneos podem calcular o mesmo id. O índice impede o documento duplicado, mas a mensagem é a do driver.
- **Driver nativo, sem ODM.** Consultas montadas com `Document`, `Filters`, `Updates` e `Aggregates` do `mongodb-driver-sync`, como o edital exige. Nada de Spring Data ou mapeadores.
- **Datas em UTC.** O `LocalDate` do Java é gravado como `Date` do BSON à meia-noite UTC e lido de volta pelo mesmo caminho, então a data não muda com o fuso da máquina.
- **Relatórios com `aggregate`.** Dois com `$lookup` + `$group` (totais por aluno e por livro, partindo da coleção pai para mostrar também quem tem zero empréstimos) e dois com `$lookup` (empréstimos com aluno e livro, e atrasos).
- **MongoDB 4.4.** É a versão da VM. Ela não tem `$dateDiff`, então os dias de atraso são calculados subtraindo as datas (milissegundos) e dividindo por um dia. Também não há transações num servidor standalone, por isso a remoção em cascata segue uma ordem fixa: primeiro `deleteMany` nos empréstimos, depois `deleteOne` no aluno ou livro. Se algo falhar no meio, o pai continua existindo e a operação pode ser repetida.
- **Migração que lê tudo antes de apagar.** O script lê as três tabelas e confere a origem antes de tocar no MongoDB. Se o banco relacional falhar ou a origem estiver vazia, as coleções atuais ficam intactas. Rodar de novo não duplica nada, porque as coleções são recriadas do zero.
- **Compensação no Oracle.** No Oracle, o `CREATE TABLE` é confirmado na hora e não volta com `rollback`. Se o `--preparar-relacional` falhar no meio, o script apaga as tabelas que acabou de criar (a filha primeiro) e o banco volta ao estado inicial.
- **Oracle como origem padrão, PostgreSQL opcional.** O edital pede o Oracle, então ele é o padrão, com scripts próprios em `sql/oracle/`. A nossa C2 foi feita em PostgreSQL, e a opção `--postgres` migra direto dela.

## Demonstração

Capturas feitas na VM da disciplina, seguindo todos os menus em sequência (cada passo parte do estado deixado pelo anterior). Os itens entre parênteses são os do edital.

### Ambiente e migração

**01:** os quatro bancos da VM em execução, entre eles `mongo` e `oracle` (ambiente Linux, item 8).

![docker compose ps](docs/imagens/01-docker-compose-ps.png)

**02:** teste de conexão com o MongoDB 4.4 terminando em `RESULTADO: OK`. Foi capturado antes da migração, por isso mostra 6 alunos de um teste anterior.

![Teste de conexão](docs/imagens/02-teste-conexao.png)

**03:** preparação das tabelas da C2 no Oracle. Elas já existiam, então nada foi alterado (item 4).

![Preparar o Oracle](docs/imagens/03-preparar-relacional.png)

**04:** migração do Oracle para o MongoDB, com os totais de cada tabela e coleção conferidos (item 4, I a V).

![Migração Oracle para MongoDB](docs/imagens/04-migracao-oracle.png)

### Inicialização

**05:** splash screen com o total de documentos de cada coleção e os integrantes, seguida do menu principal (itens 6.a, 6.b e 6.c).

![Splash screen e menu principal](docs/imagens/05-splash-menu-principal.png)

### Relatórios

**06:** total de empréstimos por aluno, com agrupamento (item 7.a.1.i).

![Relatório por aluno](docs/imagens/06-relatorio-por-aluno.png)

**07:** total de empréstimos por livro, com os exemplares disponíveis (item 7.a.1.i).

![Relatório por livro](docs/imagens/07-relatorio-por-livro.png)

**08:** empréstimos com o nome do aluno e o título do livro, por junção de coleções, marcando os atrasados (item 7.a.1.ii).

![Relatório de empréstimos com aluno e livro](docs/imagens/08-relatorio-emprestimos-aluno-livro.png)

**09:** empréstimos em atraso, com os dias de atraso (item 7.a.1.ii).

![Relatório de atrasos](docs/imagens/09-relatorio-atrasos.png)

### Inserir documentos

**10:** menu de entidades do inserir (itens 7.b.1 e 7.b.2).

![Menu de inserir](docs/imagens/10-inserir-menu-entidades.png)

**11:** inserção de um aluno, atributo por atributo, e a pergunta para continuar (itens 7.b.3 a 7.b.5).

![Inserir aluno](docs/imagens/11-inserir-aluno.png)

**12:** matrícula repetida recusada pelo sistema (regra de matrícula única).

![Matrícula duplicada](docs/imagens/12-inserir-aluno-matricula-duplicada.png)

**13:** inserção de um livro e a volta ao menu principal ao responder "n" (itens 7.b.3 a 7.b.5).

![Inserir livro](docs/imagens/13-inserir-livro.png)

**14:** inserção de um empréstimo, com a lista de livros mostrando os exemplares disponíveis e uma data inválida pedida de novo (item 7.b).

![Inserir empréstimo](docs/imagens/14-inserir-emprestimo.png)

**15:** empréstimo recusado porque o livro não tem exemplar disponível.

![Empréstimo sem exemplar](docs/imagens/15-inserir-emprestimo-sem-exemplar.png)

### Atualizar documentos

**16:** atualização do e-mail de um aluno (Enter mantém os demais valores) e exibição do documento atualizado (itens 7.d.1 a 7.d.8).

![Atualizar aluno](docs/imagens/16-atualizar-aluno.png)

**17:** atualização da quantidade de exemplares de um livro (itens 7.d.5 a 7.d.7).

![Atualizar livro](docs/imagens/17-atualizar-livro.png)

**18:** registro da devolução de um empréstimo (itens 7.d.5 a 7.d.7).

![Registrar devolução](docs/imagens/18-atualizar-emprestimo-devolucao.png)

### Remover documentos

**19:** lista de empréstimos com o id, o aluno e o livro, confirmação e remoção (itens 7.c.1 a 7.c.4 e 7.c.6).

![Remover empréstimo](docs/imagens/19-remover-emprestimo.png)

**20:** aluno com empréstimos. O sistema avisa, o usuário não confirma a cascata e nada é removido (item 7.c.5.i).

![Remoção de aluno recusada](docs/imagens/20-remover-aluno-com-emprestimos-recusado.png)

**21:** livro removido junto com o seu empréstimo, depois da confirmação da cascata (item 7.c.5.i).

![Remoção de livro em cascata](docs/imagens/21-remover-livro-cascata.png)

**22:** responder "n" na confirmação volta direto ao menu principal (item 7.c.5).

![Confirmação negada](docs/imagens/22-remover-confirmacao-nao.png)

### Encerramento

**23:** relatório de empréstimos depois das alterações. O livro removido e o seu empréstimo sumiram, e a devolução registrada aparece (item 7.a.1.ii).

![Relatório depois das alterações](docs/imagens/23-relatorio-depois-das-alteracoes.png)

**24:** saída do sistema (item 6.a).

![Sair](docs/imagens/24-sair.png)

## Uso de IA

Usamos o Claude (pelo claude.ai e pelo Claude Code) neste trabalho:

- para analisar o edital e planejar as etapas;
- para escrever partes do código e da documentação;
- para revisar o código e roteirizar os testes.

Cada uso está registrado no [`PROMPTS.md`](PROMPTS.md): data, integrante, prompt resumido e o que fizemos com a resposta. Nenhuma resposta foi usada sem revisão. Os planos foram aprovados por nós antes da implementação, o sistema foi testado na VM da disciplina, e os commits foram feitos pelos integrantes.

## Autores

| Integrante | Papel |
|---|---|
| **Atilla Tayller Gama da Rocha** | Base MongoDB (driver, conexão, utilitários), script de migração com índices e conferência de totais, controller e tela de empréstimos, relatórios com `aggregate`, splash screen. Depois, a revisão do bloco do Luiz, a compensação no Oracle, a validação da origem da migração, o teste do zero na VM e as capturas. |
| **Luiz Henrique Becalli de Faria** | Controllers e telas de alunos e livros no MongoDB, remoção em cascata, retirada do JDBC antigo da C2, Oracle como origem padrão da migração (scripts em `sql/oracle/`), tratamento de configuração inválida, novas regras de validação, diagrama relacional e o passo a passo de execução no Linux. |
