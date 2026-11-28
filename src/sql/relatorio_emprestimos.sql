SELECT e.id_emprestimo AS id,
       a.nome AS aluno,
       l.titulo AS livro,
       TO_CHAR(e.data_emprestimo, 'DD/MM/YYYY') AS emprestimo,
       TO_CHAR(e.data_prevista_devolucao, 'DD/MM/YYYY') AS previsto,
       CASE
           WHEN e.data_devolucao IS NOT NULL THEN 'devolvido'
           WHEN e.data_prevista_devolucao < CURRENT_DATE THEN 'ATRASADO'
           ELSE 'em aberto'
       END AS situacao
  FROM tb_emprestimos e
  JOIN tb_alunos a ON a.id_aluno = e.id_aluno
  JOIN tb_livros l ON l.id_livro = e.id_livro
 ORDER BY e.data_emprestimo DESC, e.id_emprestimo
