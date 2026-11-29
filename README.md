# Sistema de Biblioteca Escolar

Projeto C3 da disciplina de Banco de Dados (FAESA, 2026/2, prof. Howard Roatti).
Aplicacao de console em Java sobre MongoDB, continuacao do projeto da C2
(PostgreSQL). Controla alunos, livros e emprestimos, e gera relatorios de
emprestimos e atrasos.

**Video demonstrativo:** _adicionar o link do YouTube aqui_

**Grupo:**

- Atilla Tayller Gama da Rocha
- Luiz Henrique Becalli de Faria

## Pre-requisitos (Linux)

- JDK 11 ou superior
- `git` e `curl` (o `curl` baixa os drivers na primeira execucao)
- VM da disciplina, com o MongoDB rodando pelo Docker Compose
- O Oracle da VM (origem da migracao), com o usuario `system`

No Debian/Ubuntu, instale o Java e as ferramentas:

```bash
sudo apt update
sudo apt install default-jdk git curl
javac -version
```

O `javac -version` precisa mostrar a versao 11 ou superior.

## 1. Ligar os bancos

Ligue a VM e, dentro dela, suba os containers:

```bash
cd ~/database_services
docker compose up -d
docker compose ps
```

O `docker compose ps` deve mostrar o servico do MongoDB em execucao. O Oracle
tambem precisa estar ligado para a migracao.

## 2. Baixar o projeto

```bash
git clone https://github.com/atillatg22/db_c3.a2.git
cd db_c3.a2
chmod +x executar.sh
```

Todos os comandos a seguir sao executados da raiz do projeto: o programa procura
o `config.local.properties` e a pasta `sql/` a partir da pasta atual.

## 3. Configurar a conexao

```bash
cp config.exemplo.properties config.local.properties
```

Abra o `config.local.properties` e preencha com os dados dos bancos da VM. Esse
arquivo fica fora do Git.

| Chave | O que informar |
|---|---|
| `mongo.uri` | Troque `USUARIO` e `SENHA` pelos dados do MongoDB da VM |
| `mongo.banco` | Nome do banco do sistema: `biblioteca` |
| `ora.url` | Endereco, porta e nome do servico do Oracle (so para a migracao) |
| `ora.usuario` | Usuario do Oracle |
| `ora.senha` | Senha do Oracle |
| `pg.url`, `pg.usuario`, `pg.senha` | PostgreSQL da C2 (so para a migracao com `--postgres`) |

Na VM da disciplina, o Oracle e o 21c Express Edition: use o servico `XEPDB1`
(`ora.url=jdbc:oracle:thin:@//localhost:1521/XEPDB1`) e o usuario `system`, com
a senha do Oracle da VM. As tabelas ficam no schema `SYSTEM`. Escolhemos o
`system` de proposito: e um ambiente de laboratorio, e criar um usuario proprio
seria mais um passo manual antes de rodar o projeto.

Se o programa roda **dentro da VM**, mantenha `localhost` nos enderecos. Se
roda em **outra maquina**, troque `localhost` pelo IP da VM (o comando
`hostname -I`, executado na VM, mostra os enderecos dela).

## 4. Testar a conexao

```bash
./executar.sh teste.TesteConexao
```

Na primeira execucao o script baixa os drivers para a pasta `lib/`. O teste
conecta no MongoDB, mostra a versao do servidor e termina com `RESULTADO: OK`.
Ele so faz leituras.

## 5. Criar as colecoes (migracao)

O script `migracao.CriarColecoes` conecta no Oracle, le as tabelas da C2 e
cria as colecoes `tb_alunos`, `tb_livros` e `tb_emprestimos` no MongoDB.

> **Atencao:** as tres colecoes do banco informado em `mongo.banco` sao apagadas
> e recriadas a cada execucao. O que foi cadastrado pelo sistema se perde.

Na primeira vez, se o Oracle ainda nao tem as tabelas, crie e popule as tabelas
(scripts da pasta `sql/oracle/`):

```bash
./executar.sh migracao.CriarColecoes --preparar-relacional
```

Essa opcao so mexe no banco relacional. Se as tres tabelas ja existem, nada e
alterado. O usuario informado em `ora.usuario` precisa existir antes. No Oracle a
criacao de tabelas nao entra na transacao: se algum comando falhar no meio, o
script apaga as tabelas que criou nessa execucao e mostra o erro. Corrija o
problema e rode de novo.

Depois, faca a migracao:

```bash
./executar.sh migracao.CriarColecoes
```

No final o script compara o total de linhas de cada tabela com o total de
documentos de cada colecao.

Antes de apagar as colecoes, o script confere a origem. Se as tres tabelas
estiverem vazias, ou se houver emprestimos mas `tb_alunos` ou `tb_livros`
estiver vazia, a migracao e recusada e o MongoDB nao e alterado. Se so
`tb_emprestimos` estiver vazia, a migracao segue com um aviso.

| Opcao | O que faz |
|---|---|
| (sem opcao) | Le o Oracle e recria as colecoes no MongoDB |
| `--preparar-relacional` | Cria e popula as tabelas no Oracle |
| `--exemplo` | Recria as colecoes com dados de exemplo, sem usar banco relacional |
| `--postgres` | Junto das duas primeiras, usa o PostgreSQL (banco da C2) no lugar do Oracle |

A C2 deste grupo foi feita em PostgreSQL. Para migrar direto dele, rode
`./executar.sh migracao.CriarColecoes --postgres`.

## 6. Executar o sistema

```bash
./executar.sh
```

O script compila o projeto e inicia o sistema.

Para usar outro banco sem editar o arquivo de configuracao (por exemplo, para
testes):

```bash
JAVA_OPTS=-Dmongo.banco=biblioteca_teste ./executar.sh
```

### Alternativa com Maven

Em vez do `executar.sh`, e possivel usar o Maven, que precisa estar instalado
(`sudo apt install maven`):

```bash
mvn compile exec:java
```

## Como usar

Ao iniciar, o sistema mostra o nome da aplicacao, o total de documentos de cada
colecao e os integrantes do grupo. Depois, exibe o menu principal:

| Opcao | O que faz |
|---|---|
| 1 - Relatorios | Totais por aluno e por livro (agrupamento), emprestimos com aluno e livro e emprestimos em atraso (juncao) |
| 2 - Inserir documentos | Escolha a entidade e informe cada atributo |
| 3 - Remover documentos | Escolha a entidade e o documento pelo id, e confirme. Se um aluno ou livro tiver emprestimos, o sistema pergunta se deve remove-los tambem |
| 4 - Atualizar documentos | Escolha a entidade e o documento pelo id, e altere os atributos. Nos textos e datas, Enter mantem o valor atual; em outros campos o sistema pergunta antes se voce quer alterar. O documento atualizado e exibido ao final |
| 0 - Sair | Encerra o programa |

Depois de inserir, remover ou atualizar, o sistema pergunta se voce deseja
repetir a acao. Se responder nao, volta ao menu principal. Nao confirmar uma
remocao tambem volta ao menu principal. Datas usam o formato `dd/mm/aaaa`. Na
atualizacao, para apagar um campo opcional de texto (e-mail ou genero), digite
`-`.

Regras aplicadas pelo programa:

- nao existem dois alunos com a mesma matricula;
- a quantidade de exemplares nao pode ser negativa, nem menor que o numero de
  emprestimos em aberto do livro;
- o ano de publicacao, se informado, vai de 1 ate o ano atual;
- a devolucao, prevista ou real, nao pode ser antes da data do emprestimo;
- a data de devolucao nao pode ser depois de hoje;
- um livro so pode ser emprestado se houver exemplar disponivel;
- ao remover um aluno ou livro com emprestimos, eles so sao apagados se voce
  confirmar. Caso contrario, nada e removido.

## Problemas comuns

As duas primeiras mensagens aparecem no sistema. O teste de conexao e a migracao
mostram o erro original do driver, em ingles (por exemplo,
`Timed out while waiting for a server`).

| Mensagem | O que conferir |
|---|---|
| `O MongoDB nao respondeu em 5 segundos` | VM ligada, containers em execucao e endereco em `mongo.uri` |
| `O MongoDB recusou o usuario ou a senha` | Usuario e senha em `mongo.uri` |
| `Arquivo config.local.properties nao encontrado` | Refaca o passo 3, na raiz do projeto |

## Estrutura de pastas

| Pasta | Conteudo |
|---|---|
| `src/model` | Classes das entidades (`Aluno`, `Livro`, `Emprestimo`) |
| `src/conexion` | Conexao com o MongoDB (e com Oracle e PostgreSQL, usada pela migracao) |
| `src/controller` | Acesso as colecoes e regras de negocio |
| `src/migracao` | Script de criacao das colecoes |
| `src/reports` | Relatorios com `aggregate` |
| `src/tela` | Telas de console e leitura dos dados |
| `src/utils` | Montagem dos menus e splash screen |
| `src/principal` | Classe `Principal`, ponto de entrada |
| `src/teste` | Teste de conexao |
| `sql/` | Scripts das tabelas da C2 e dos dados de exemplo |
| `docs/` | Diagrama relacional e edital |

O esquema das colecoes esta descrito no [`CONTRATO_BANCO.md`](CONTRATO_BANCO.md).
