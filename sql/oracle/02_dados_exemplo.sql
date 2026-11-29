-- Dados ficticios para demonstrar o sistema e os relatorios (Oracle).
-- Rode depois do 01_criar_tabelas.sql, em um banco com as tabelas vazias.
-- As datas sao relativas ao dia atual, para sempre existir emprestimo em atraso.

INSERT INTO tb_alunos (id_aluno, nome, matricula, turma, email) VALUES (1, 'Ana Souza', '2026001', '1A', 'ana.souza@escola.exemplo');
INSERT INTO tb_alunos (id_aluno, nome, matricula, turma, email) VALUES (2, 'Bruno Lima', '2026002', '1A', NULL);
INSERT INTO tb_alunos (id_aluno, nome, matricula, turma, email) VALUES (3, 'Carla Mendes', '2026003', '2B', 'carla.mendes@escola.exemplo');
INSERT INTO tb_alunos (id_aluno, nome, matricula, turma, email) VALUES (4, 'Diego Ferreira', '2026004', '2B', NULL);
INSERT INTO tb_alunos (id_aluno, nome, matricula, turma, email) VALUES (5, 'Elisa Rocha', '2026005', '3C', 'elisa.rocha@escola.exemplo');

INSERT INTO tb_livros (id_livro, titulo, autor, genero, ano_publicacao, quantidade_exemplares) VALUES (1, 'Dom Casmurro', 'Machado de Assis', 'Romance', 1899, 3);
INSERT INTO tb_livros (id_livro, titulo, autor, genero, ano_publicacao, quantidade_exemplares) VALUES (2, 'O Cortico', 'Aluisio Azevedo', 'Romance', 1890, 2);
INSERT INTO tb_livros (id_livro, titulo, autor, genero, ano_publicacao, quantidade_exemplares) VALUES (3, 'Vidas Secas', 'Graciliano Ramos', 'Romance', 1938, 2);
INSERT INTO tb_livros (id_livro, titulo, autor, genero, ano_publicacao, quantidade_exemplares) VALUES (4, 'O Auto da Compadecida', 'Ariano Suassuna', 'Teatro', 1955, 1);
INSERT INTO tb_livros (id_livro, titulo, autor, genero, ano_publicacao, quantidade_exemplares) VALUES (5, 'Sagarana', 'Joao Guimaraes Rosa', 'Contos', 1946, 1);

-- TRUNC(SYSDATE) e o dia de hoje sem a hora.
INSERT INTO tb_emprestimos (id_emprestimo, id_aluno, id_livro, data_emprestimo, data_prevista_devolucao, data_devolucao) VALUES (1, 1, 1, TRUNC(SYSDATE) - 40, TRUNC(SYSDATE) - 26, TRUNC(SYSDATE) - 30);
INSERT INTO tb_emprestimos (id_emprestimo, id_aluno, id_livro, data_emprestimo, data_prevista_devolucao, data_devolucao) VALUES (2, 1, 3, TRUNC(SYSDATE) - 30, TRUNC(SYSDATE) - 16, NULL);
INSERT INTO tb_emprestimos (id_emprestimo, id_aluno, id_livro, data_emprestimo, data_prevista_devolucao, data_devolucao) VALUES (3, 2, 2, TRUNC(SYSDATE) - 20, TRUNC(SYSDATE) - 6, TRUNC(SYSDATE) - 10);
INSERT INTO tb_emprestimos (id_emprestimo, id_aluno, id_livro, data_emprestimo, data_prevista_devolucao, data_devolucao) VALUES (4, 3, 1, TRUNC(SYSDATE) - 5, TRUNC(SYSDATE) + 9, NULL);
INSERT INTO tb_emprestimos (id_emprestimo, id_aluno, id_livro, data_emprestimo, data_prevista_devolucao, data_devolucao) VALUES (5, 4, 4, TRUNC(SYSDATE) - 25, TRUNC(SYSDATE) - 11, NULL);
INSERT INTO tb_emprestimos (id_emprestimo, id_aluno, id_livro, data_emprestimo, data_prevista_devolucao, data_devolucao) VALUES (6, 5, 5, TRUNC(SYSDATE) - 3, TRUNC(SYSDATE) + 11, NULL);
