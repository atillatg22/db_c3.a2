# Banco da Biblioteca Escolar — MongoDB (C3)

> Status: **aprovado** (Atilla, 28/11/2026; Luiz, 29/11/2026).
> Esquema das coleções usado pelo script de criação, pelo model e pelos controllers.
> A C2 foi feita em PostgreSQL; o modelo relacional está no diagrama em `docs/`.

Banco: MongoDB da VM da disciplina. Nome do banco: `biblioteca` (testes: `biblioteca_teste`).

## Decisões de modelagem
- **Mesmos nomes da C2.** O edital (item 4.IV) pede uma coleção com o mesmo nome de
  cada tabela: `tb_alunos`, `tb_livros`, `tb_emprestimos`. Campos com os mesmos nomes das colunas.
- **Ids numéricos próprios.** Cada documento guarda `id_aluno` / `id_livro` / `id_emprestimo`
  (inteiro), como na C2. O `_id` (ObjectId) é criado pelo Mongo, mas o programa não usa
  nem mostra (projeção `_id: 0`). Novo id = maior id da coleção + 1.
- **Referência, não documento embutido.** `tb_emprestimos` guarda `id_aluno` e `id_livro`.
  Assim a junção é feita com `$lookup` (exigida pelo edital) e a remoção consegue
  checar se existem empréstimos ligados.
- **Integridade no programa.** O Mongo não tem FK nem CHECK. O controller confere que aluno
  e livro existem antes de gravar um empréstimo e pergunta antes de remover em cascata.
- **Campos opcionais** (`email`, `genero`, `ano_publicacao`): o valor informado é gravado como está.
  Só quando vier vazio (nulo ou texto em branco) ele é gravado como `null` explícito.
  O campo nunca é omitido do documento.
- **Datas** são gravadas como `Date` do BSON (meia-noite UTC). Na tela continuam `dd/mm/aaaa`.

## tb_alunos
| campo | tipo BSON | regras |
|---|---|---|
| id_aluno | int | obrigatório, índice único |
| nome | string | obrigatório, até 100 |
| matricula | string | obrigatório, até 20, índice único |
| turma | string | obrigatório, até 20 |
| email | string | opcional, até 100 (ver "Campos opcionais") |

## tb_livros
| campo | tipo BSON | regras |
|---|---|---|
| id_livro | int | obrigatório, índice único |
| titulo | string | obrigatório, até 150 |
| autor | string | obrigatório, até 100 |
| genero | string | opcional, até 50 (ver "Campos opcionais") |
| ano_publicacao | int | opcional (ver "Campos opcionais") |
| quantidade_exemplares | int | obrigatório, >= 0 (checado no programa) |

## tb_emprestimos
| campo | tipo BSON | regras |
|---|---|---|
| id_emprestimo | int | obrigatório, índice único |
| id_aluno | int | obrigatório, referência a tb_alunos.id_aluno (índice simples) |
| id_livro | int | obrigatório, referência a tb_livros.id_livro (índice simples) |
| data_emprestimo | date | obrigatório |
| data_prevista_devolucao | date | obrigatório, >= data_emprestimo |
| data_devolucao | date | null até o livro ser devolvido; >= data_emprestimo |

Exemplo de documento:
```json
{ "id_emprestimo": 7, "id_aluno": 2, "id_livro": 5,
  "data_emprestimo": ISODate("2026-11-03"), "data_prevista_devolucao": ISODate("2026-11-17"),
  "data_devolucao": null }
```

## Relacionamentos
- um aluno tem vários empréstimos (1 para N)
- um livro aparece em vários empréstimos (1 para N)
- remover aluno ou livro: o programa conta os empréstimos ligados
  (`countDocuments({id_aluno: X})`). Se houver, pergunta se deve apagá-los.
  Ordem fixa: primeiro `deleteMany` nos empréstimos, depois `deleteOne` no aluno/livro.
  Sem transação (MongoDB 4.4 standalone): se falhar no meio, o pai continua existindo.
  Ver a decisão `2026-11-28-remocao-em-cascata-sem-transacao`.

## Classes Java (iguais à C2)
| classe | atributos |
|---|---|
| Aluno | idAluno, nome, matricula, turma, email |
| Livro | idLivro, titulo, autor, genero, anoPublicacao, quantidadeExemplares |
| Emprestimo | idEmprestimo, aluno (Aluno), livro (Livro), dataEmprestimo, dataPrevistaDevolucao, dataDevolucao (LocalDate) |

## Exceções
Controllers passam a lançar `com.mongodb.MongoException` (não verificada) no lugar de
`SQLException`, e continuam usando `IllegalStateException` para regras de negócio.
As telas capturam `IllegalStateException | MongoException`.

## Relatórios (aggregate)
- **Sumarização ($group):** total de empréstimos por aluno e por livro (com "em aberto" e "disponíveis").
- **Junção ($lookup):** empréstimos com o nome do aluno e o título do livro, marcando os atrasados;
  e só os empréstimos em atraso.

## Migração (script `migracao.CriarColecoes`)
- **Origem padrão: Oracle** (item 4 do edital). Scripts das tabelas em `sql/oracle/`.
- **PostgreSQL** (banco usado na C2): opção `--postgres`. Scripts em `sql/`.
- `--preparar-relacional` cria e popula as tabelas na origem, sem apagar nada.
- `--exemplo` cria as coleções com dados de exemplo, sem banco relacional.
- As três coleções são apagadas e recriadas a cada migração.

## Configuração (`config.local.properties`)
```
# na VM: localhost; de outra maquina: IP da VM
mongo.uri=mongodb://USUARIO:SENHA@localhost:27017/?authSource=admin
mongo.banco=biblioteca
# Oracle: origem padrao da migracao (o final da URL e o nome do servico)
ora.url=jdbc:oracle:thin:@//localhost:1521/XEPDB1
ora.usuario=
ora.senha=
# PostgreSQL: so para a migracao com --postgres
pg.url=jdbc:postgresql://localhost:5432/db_projetodb
pg.usuario=app_usuariodb
pg.senha=
```
