package migracao;

import conexion.Conexao;
import controller.MongoUtil;
import org.bson.Document;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Le o banco relacional (Oracle ou PostgreSQL) e transforma cada linha em um documento do MongoDB.
public class FonteRelacional {
    static final String[] TABELAS = {"tb_alunos", "tb_livros", "tb_emprestimos"};

    // true = Oracle (padrao, item 4 do edital); false = PostgreSQL (banco usado na C2).
    private final boolean oracle;

    // Transforma a linha atual do ResultSet em documento.
    private interface Montador {
        Document montar(ResultSet rs) throws SQLException;
    }

    public FonteRelacional(boolean oracle) {
        this.oracle = oracle;
    }

    public String getNome() {
        return oracle ? "Oracle" : "PostgreSQL";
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
                rs -> new Document("id_livro", rs.getInt("id_livro"))
                        .append("titulo", rs.getString("titulo"))
                        .append("autor", rs.getString("autor"))
                        .append("genero", MongoUtil.textoOuNull(rs.getString("genero")))
                        .append("ano_publicacao", inteiroOuNull(rs, "ano_publicacao"))
                        .append("quantidade_exemplares", rs.getInt("quantidade_exemplares")));
    }

    public List<Document> lerEmprestimos() throws SQLException {
        return ler("SELECT id_emprestimo, id_aluno, id_livro, data_emprestimo, data_prevista_devolucao, "
                        + "data_devolucao FROM tb_emprestimos ORDER BY id_emprestimo",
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
        try (Connection conn = conectar();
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
     * Cria as tabelas da C2 e carrega os dados de exemplo, sem apagar nada.
     * Scripts: sql/oracle/ (Oracle) ou sql/ (PostgreSQL).
     * Devolve false se as 3 tabelas ja existirem (nao faz nada).
     * Se so uma parte existir, para com erro: o banco precisa ser conferido por uma pessoa.
     */
    public boolean prepararRelacional() throws SQLException, IOException {
        String pasta = oracle ? "sql/oracle/" : "sql/";
        String criar = Files.readString(Path.of(pasta + "01_criar_tabelas.sql"));
        String dados = Files.readString(Path.of(pasta + "02_dados_exemplo.sql"));

        try (Connection conn = conectar();
             Statement st = conn.createStatement()) {
            int existentes = contarTabelasExistentes(st);
            if (existentes == TABELAS.length) {
                return false;
            }
            if (existentes > 0) {
                throw new IllegalStateException("So " + existentes + " das 3 tabelas existem no " + getNome()
                        + ". Confira o banco manualmente; o script nao apaga tabelas.");
            }

            // No PostgreSQL o CREATE TABLE entra na transacao: o rollback desfaz tudo.
            // No Oracle cada CREATE TABLE ja e confirmado na hora; a transacao vale apenas para os INSERTs.
            // Por isso, se algo falhar no Oracle, apagamos as tabelas criadas nesta execucao (compensacao).
            conn.setAutoCommit(false);
            try {
                executarScript(st, criar);
                executarScript(st, dados);
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                if (oracle) {
                    throw apagarTabelasCriadas(st, e);
                }
                throw e;
            }
        }
        return true;
    }

    private int contarTabelasExistentes(Statement st) throws SQLException {
        // O Oracle guarda os nomes das tabelas em maiusculas na visao user_tables.
        String sql = oracle
                ? "SELECT COUNT(*) FROM user_tables "
                        + "WHERE table_name IN ('TB_ALUNOS', 'TB_LIVROS', 'TB_EMPRESTIMOS')"
                : "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = current_schema() "
                        + "AND table_name IN ('tb_alunos', 'tb_livros', 'tb_emprestimos')";
        try (ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    // Compensacao do Oracle. So e chamada quando nenhuma das 3 tabelas existia no inicio
    // (existentes == 0), entao toda tabela que existir agora foi criada nesta execucao.
    // A tabela filha sai primeiro, por causa das chaves estrangeiras. Devolve o erro para o chamador lancar.
    private SQLException apagarTabelasCriadas(Statement st, SQLException original) {
        List<String> restantes = new ArrayList<>();
        for (int i = TABELAS.length - 1; i >= 0; i--) {
            try {
                if (tabelaExisteNoOracle(st, TABELAS[i])) {
                    st.execute("DROP TABLE " + TABELAS[i]);
                }
            } catch (SQLException erroAoApagar) {
                original.addSuppressed(erroAoApagar);
                restantes.add(TABELAS[i]);
            }
        }
        String resultado = restantes.isEmpty()
                ? "As tabelas criadas nesta execucao foram apagadas."
                : "Nao foi possivel apagar " + String.join(", ", restantes) + ": apague manualmente antes de rodar de novo.";
        return new SQLException("Falha ao preparar o Oracle: " + original.getMessage().trim() + ". " + resultado,
                original.getSQLState(), original.getErrorCode(), original);
    }

    private boolean tabelaExisteNoOracle(Statement st, String tabela) throws SQLException {
        // Os nomes vem da constante TABELAS, nunca do usuario.
        try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM user_tables WHERE table_name = '"
                + tabela.toUpperCase() + "'")) {
            rs.next();
            return rs.getInt(1) > 0;
        }
    }

    private void executarScript(Statement st, String script) throws SQLException {
        if (!oracle) {
            st.execute(script);   // o driver do PostgreSQL aceita varios comandos separados por ';'
            return;
        }
        // O driver do Oracle executa um comando por vez, sem o ';' no final.
        // Antes de dividir, retiramos as linhas de comentario.
        String semComentarios = script.replaceAll("(?m)^\\s*--.*$", "");
        for (String comando : semComentarios.split(";")) {
            if (!comando.trim().isEmpty()) {
                st.execute(comando.trim());
            }
        }
    }

    private Connection conectar() throws SQLException {
        return oracle ? Conexao.getConexaoOracle() : Conexao.getConexaoPostgres();
    }

    private List<Document> ler(String sql, Montador montador) throws SQLException {
        List<Document> documentos = new ArrayList<>();
        try (Connection conn = conectar();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                documentos.add(montador.montar(rs));
            }
        }
        return documentos;
    }

    // getInt devolve 0 quando a coluna e NULL; wasNull() diz se era NULL.
    private static Integer inteiroOuNull(ResultSet rs, String coluna) throws SQLException {
        int valor = rs.getInt(coluna);
        return rs.wasNull() ? null : valor;
    }

    // A coluna DATE vira LocalDate (sem fuso) e depois Date em UTC pelo MongoUtil.
    private static java.util.Date data(ResultSet rs, String coluna) throws SQLException {
        Date valor = rs.getDate(coluna);
        return valor == null ? null : MongoUtil.paraDate(valor.toLocalDate());
    }
}
