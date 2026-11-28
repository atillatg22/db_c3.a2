-- Dados ficticios para demonstrar o sistema e os relatorios (opcional).
-- Rode depois do 01_criar_tabelas.sql, em um banco com as tabelas vazias.
-- As datas sao relativas ao dia atual, para sempre existir emprestimo em atraso.

INSERT INTO tb_alunos (nome, matricula, turma, email) VALUES
    ('Ana Souza',      '2026001', '1A', 'ana.souza@escola.exemplo'),
    ('Bruno Lima',     '2026002', '1A', NULL),
    ('Carla Mendes',   '2026003', '2B', 'carla.mendes@escola.exemplo'),
    ('Diego Ferreira', '2026004', '2B', NULL),
    ('Elisa Rocha',    '2026005', '3C', 'elisa.rocha@escola.exemplo');

INSERT INTO tb_livros (titulo, autor, genero, ano_publicacao, quantidade_exemplares) VALUES
    ('Dom Casmurro',          'Machado de Assis',     'Romance',  1899, 3),
    ('O Cortico',             'Aluisio Azevedo',      'Romance',  1890, 2),
    ('Vidas Secas',           'Graciliano Ramos',     'Romance',  1938, 2),
    ('O Auto da Compadecida', 'Ariano Suassuna',      'Teatro',   1955, 1),
    ('Sagarana',              'Joao Guimaraes Rosa',  'Contos',   1946, 1);

INSERT INTO tb_emprestimos (id_aluno, id_livro, data_emprestimo, data_prevista_devolucao, data_devolucao)
SELECT a.id_aluno, l.id_livro, CURRENT_DATE - d.inicio, CURRENT_DATE - d.inicio + 14,
       CASE WHEN d.devolvido_em IS NULL THEN NULL ELSE CURRENT_DATE - d.devolvido_em END
  FROM (VALUES
        ('2026001', 'Dom Casmurro',          40, 30),
        ('2026001', 'Vidas Secas',           30, NULL),
        ('2026002', 'O Cortico',             20, 10),
        ('2026003', 'Dom Casmurro',           5, NULL),
        ('2026004', 'O Auto da Compadecida', 25, NULL),
        ('2026005', 'Sagarana',               3, NULL)
       ) AS d (matricula, titulo, inicio, devolvido_em)
  JOIN tb_alunos a ON a.matricula = d.matricula
  JOIN tb_livros l ON l.titulo = d.titulo;
