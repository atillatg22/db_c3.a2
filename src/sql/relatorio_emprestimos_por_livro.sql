SELECT l.titulo,
       l.autor,
       l.quantidade_exemplares AS exemplares,
       COUNT(e.id_emprestimo) AS total,
       l.quantidade_exemplares - COUNT(e.id_emprestimo) FILTER (WHERE e.data_devolucao IS NULL) AS disponiveis
  FROM tb_livros l
  LEFT JOIN tb_emprestimos e ON e.id_livro = l.id_livro
 GROUP BY l.id_livro, l.titulo, l.autor, l.quantidade_exemplares
 ORDER BY total DESC, l.titulo
