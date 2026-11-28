package migracao;

import conexion.Conexao;
import controller.MongoUtil;
import org.bson.Document;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Le o banco relacional da C2 (PostgreSQL) e transforma cada linha em um documento do MongoDB.
public class FontePostgres {
    static final String[] TABELAS = {"tb_alunos", "tb_livros", "tb_emprestimos"};

    private static final String SCRIPT_TABELAS = "sql/01_criar_tabelas.sql";
    private static final String SCRIPT_DADOS = "sql/02_dados_exemplo.sql";

    // Transforma a linha atual do ResultSet em documento.
    private interface Montador {
        Document montar(ResultSet rs) throws SQLException;
    }

    public List<Document> lerAlunos() throws SQLException {
        return ler("SELECT id_aluno, nome, matricula, turma, email FROM tb_alunos ORDER BY id_aluno",
                rs -> new Document("id_aluno", rs.getInt("id_aluno"))
                        .append("nome", rs.getString("nome"))
                        .append("matricula", rs.getString("matricula"))
                        .append("turma", rs.getString("turma"))
                        .append("email", MongoUtil.textoOuNull(rs.getString("email"))));
    }

    public List<Document> lerLivros() throws SQLException {
        return ler("SELECT id_livro, titulo, autor, genero, ano_publicacao, quantidade_exemplares "
                        + "FROM tb_livros ORDER BY id_livro",
                // getObject(..., Integer.class) devolve null quando a coluna e NULL (getInt devolveria 0).
                rs -> new Document("id_livro", rs.getInt("id_livro"))
                        .append("titulo", rs.getString("titulo"))
                        .append("autor", rs.getString("autor"))
                        .append("genero", MongoUtil.textoOuNull(rs.getString("genero")))
                        .append("ano_publicacao", rs.getObject("ano_publicacao", Integer.class))
                        .append("quantidade_exemplares", rs.getInt("quantidade_exemplares")));
    }

    public List<Document> lerEmprestimos() throws SQLException {
        return ler("SELECT id_emprestimo, id_aluno, id_livro, data_emprestimo, data_prevista_devolucao, "
                        + "data_devolucao FROM tb_emprestimos ORDER BY id_emprestimo",
                // A coluna DATE vem como LocalDate (sem fuso) e vira Date em UTC pelo MongoUtil.
                rs -> new Document("id_emprestimo", rs.getInt("id_emprestimo"))
                        .append("id_aluno", rs.getInt("id_aluno"))
                        .append("id_livro", rs.getInt("id_livro"))
                        .append("data_emprestimo", data(rs, "data_emprestimo"))
                        .append("data_prevista_devolucao", data(rs, "data_prevista_devolucao"))
                        .append("data_devolucao", data(rs, "data_devolucao")));
    }

    // Total de linhas de cada tabela, para comparar com o total de documentos no final.
    public Map<String, Long> contarTabelas() throws SQLException {
        Map<String, Long> totais = new LinkedHashMap<>();
        try (Connection conn = Conexao.getConexaoPostgres();
             Statement st = conn.createStatement()) {
            for (String tabela : TABELAS) {
                try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + tabela)) {
                    rs.next();
                    totais.put(tabela, rs.getLong(1));
                }
            }
        }
        return totais;
    }

    /**
     * Cria as tabelas da C2 e carrega os dados de exemplo (sql/01 e sql/02), sem apagar nada.
     * Devolve false se as 3 tabelas ja existirem (nao faz nada).
     * Se so uma parte existir, para com erro: o banco precisa ser conferido por uma pessoa.
     */
    public boolean prepararRelacional() throws SQLException, IOException {
        String criar = Files.readString(Path.of(SCRIPT_TABELAS));
        String dados = Files.readString(Path.of(SCRIPT_DADOS));

        try (Connection conn = Conexao.getConexaoPostgres();
             Statement st = conn.createStatement()) {
            int existentes;
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM information_schema.tables "
                    + "WHERE table_schema = current_schema() "
                    + "AND table_name IN ('tb_alunos', 'tb_livros', 'tb_emprestimos')")) {
                rs.next();
                existentes = rs.getInt(1);
            }
            if (existentes == TABELAS.length) {
                return false;
            }
            if (existentes > 0) {
                throw new IllegalStateException("So " + existentes + " das 3 tabelas existem no PostgreSQL. "
                        + "Confira o banco manualmente; o script nao apaga tabelas.");
            }

            // No PostgreSQL o CREATE TABLE tambem entra na transacao: ou cria e popula tudo, ou nada.
            conn.setAutoCommit(false);
            try {
                st.execute(criar);   // o driver aceita varios comandos separados por ';'
                st.execute(dados);
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
        return true;
    }

    private List<Document> ler(String sql, Montador montador) throws SQLException {
        List<Document> documentos = new ArrayList<>();
        try (Connection conn = Conexao.getConexaoPostgres();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                documentos.add(montador.montar(rs));
            }
        }
        return documentos;
    }

    private static java.util.Date data(ResultSet rs, String coluna) throws SQLException {
        return MongoUtil.paraDate(rs.getObject(coluna, LocalDate.class));
    }
}
