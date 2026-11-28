SELECT a.nome AS aluno,
       a.turma,
       l.titulo AS livro,
       TO_CHAR(e.data_prevista_devolucao, 'DD/MM/YYYY') AS previsto,
       CURRENT_DATE - e.data_prevista_devolucao AS dias_atraso
  FROM tb_emprestimos e
  JOIN tb_alunos a ON a.id_aluno = e.id_aluno
  JOIN tb_livros l ON l.id_livro = e.id_livro
 WHERE e.data_devolucao IS NULL
   AND e.data_prevista_devolucao < CURRENT_DATE
 ORDER BY dias_atraso DESC, a.nome
