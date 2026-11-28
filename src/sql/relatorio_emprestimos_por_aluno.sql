SELECT a.matricula,
       a.nome AS aluno,
       COUNT(e.id_emprestimo) AS total,
       COUNT(e.id_emprestimo) FILTER (WHERE e.data_devolucao IS NULL) AS em_aberto
  FROM tb_alunos a
  LEFT JOIN tb_emprestimos e ON e.id_aluno = a.id_aluno
 GROUP BY a.id_aluno, a.matricula, a.nome
 ORDER BY total DESC, a.nome
