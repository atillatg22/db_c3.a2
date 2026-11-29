-- Banco da Biblioteca Escolar (Oracle)
-- Mesmas tabelas do sql/01_criar_tabelas.sql, conforme o CONTRATO_BANCO.md.
-- Nao apaga nada: se as tabelas ja existirem, o script para com erro.
-- Os ids sao informados nos INSERTs, para funcionar tambem em versoes do Oracle sem IDENTITY.

CREATE TABLE tb_alunos (
    id_aluno  NUMBER(10)         PRIMARY KEY,
    nome      VARCHAR2(100 CHAR) NOT NULL,
    matricula VARCHAR2(20 CHAR)  NOT NULL UNIQUE,
    turma     VARCHAR2(20 CHAR)  NOT NULL,
    email     VARCHAR2(100 CHAR)
);

CREATE TABLE tb_livros (
    id_livro              NUMBER(10)         PRIMARY KEY,
    titulo                VARCHAR2(150 CHAR) NOT NULL,
    autor                 VARCHAR2(100 CHAR) NOT NULL,
    genero                VARCHAR2(50 CHAR),
    ano_publicacao        NUMBER(10),
    quantidade_exemplares NUMBER(10)         NOT NULL CHECK (quantidade_exemplares >= 0)
);

-- Sem ON DELETE CASCADE: o programa apaga os emprestimos antes, se o usuario confirmar.
CREATE TABLE tb_emprestimos (
    id_emprestimo           NUMBER(10) PRIMARY KEY,
    id_aluno                NUMBER(10) NOT NULL REFERENCES tb_alunos (id_aluno),
    id_livro                NUMBER(10) NOT NULL REFERENCES tb_livros (id_livro),
    data_emprestimo         DATE       NOT NULL,
    data_prevista_devolucao DATE       NOT NULL,
    data_devolucao          DATE
);
