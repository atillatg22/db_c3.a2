# Sistema de Biblioteca Escolar

> **C3 em andamento:** este README ainda descreve a versão PostgreSQL da C2. Será reescrito na etapa 6 (ver `docs/notas/divisao-tarefas.md`).

Projeto da disciplina de Banco de Dados (FAESA, 2026/2, prof. Howard Roatti).
Aplicacao de console em Java, com JDBC puro (sem ORM), sobre PostgreSQL. Controla
alunos, livros e emprestimos, e gera relatorios de emprestimos e atrasos.

**Video demonstrativo:** _adicionar o link do YouTube aqui_

**Grupo:** _adicionar o nome completo de todos os integrantes aqui_

## Pre-requisitos (Linux)

- JDK 11 ou superior
- PostgreSQL
- `curl`, para baixar o driver JDBC

No Debian/Ubuntu:

```bash
sudo apt update
sudo apt install default-jdk postgresql curl
sudo systemctl start postgresql
```

## 1. Preparar o banco

Crie o usuario e o banco (troque `sua_senha` por uma senha de sua escolha):

```bash
sudo -u postgres psql -c "CREATE USER app_usuariodb WITH PASSWORD 'sua_senha';"
sudo -u postgres psql -c "CREATE DATABASE db_projetodb OWNER app_usuariodb;"
```

Da raiz do projeto, crie as tabelas:

```bash
psql -h localhost -U app_usuariodb -d db_projetodb -f sql/01_criar_tabelas.sql
```

Opcional: carregue dados ficticios para testar o sistema e os relatorios.

```bash
psql -h localhost -U app_usuariodb -d db_projetodb -f sql/02_dados_exemplo.sql
```

## 2. Configurar a conexao

```bash
cp config.exemplo.properties config.local.properties
```

Abra o `config.local.properties` e preencha `db.senha` (e os demais campos, se
forem diferentes). Esse arquivo fica fora do Git.

## 3. Executar

Da raiz do projeto:

```bash
chmod +x executar.sh
./executar.sh
```

O script baixa o driver JDBC na primeira execucao, compila e inicia o sistema.

### Alternativa com Maven

```bash
mvn compile
mvn exec:java
```

Rode sempre da raiz do projeto: o programa procura o `config.local.properties`
e as consultas de `src/sql` a partir da pasta atual.

## Como usar

Ao iniciar, o sistema mostra o nome da aplicacao, o total de registros de cada
tabela e os integrantes do grupo. Depois, exibe o menu principal:

| Opcao | O que faz |
|---|---|
| 1 - Relatorios | Totais por aluno e por livro (agrupamento), emprestimos com aluno e livro e emprestimos em atraso (juncao) |
| 2 - Inserir registros | Escolha a entidade e informe cada atributo |
| 3 - Remover registros | Escolha a entidade e o registro pelo id, e confirme. Se um aluno ou livro tiver emprestimos, o sistema pergunta se deve remove-los tambem |
| 4 - Atualizar registros | Escolha a entidade e o registro pelo id, e altere os atributos (Enter mantem o valor atual). O registro atualizado e exibido ao final |
| 0 - Sair | Encerra o programa |

Ao final de cada operacao, o sistema pergunta se voce deseja repetir a acao. Se
responder nao, volta ao menu principal. Datas usam o formato `dd/mm/aaaa`.

Regras aplicadas nos emprestimos:

- a devolucao, prevista ou real, nao pode ser antes da data do emprestimo;
- um livro so pode ser emprestado se houver exemplar disponivel.

## Estrutura de pastas

| Pasta | Conteudo |
|---|---|
| `src/model` | Classes das entidades (`Aluno`, `Livro`, `Emprestimo`) |
| `src/conexion` | Conexao JDBC com o PostgreSQL |
| `src/sql` | Consultas SQL dos relatorios |
| `src/controller` | Acesso ao banco, com SQL concatenado |
| `src/utils` | Montagem dos menus e splash screen |
| `src/reports` | Execucao e exibicao dos relatorios |
| `src/tela` | Telas de console e leitura dos dados |
| `src/principal` | Classe `Principal`, ponto de entrada |
| `sql/` | Scripts de criacao das tabelas e de dados de exemplo |
| `docs/` | Diagrama relacional |
