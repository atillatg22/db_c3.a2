package utils;

import conexion.Conexao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class SplashScreen {
    private static final String SISTEMA = "SISTEMA DE BIBLIOTECA ESCOLAR";
    // completar com os nomes de todos os integrantes do grupo
    private static final String[] GRUPO = {"LUIZ", "ATILLA"};

    private String erroBanco;

    public void exibir() {
        String borda = "#".repeat(Menu.LARGURA);
        System.out.println(borda);
        linha(centralizar(SISTEMA));
        linha("");
        linha("TOTAL DE REGISTROS EXISTENTES");
        linha("  1 - ALUNOS:      " + contar("tb_alunos"));
        linha("  2 - LIVROS:      " + contar("tb_livros"));
        linha("  3 - EMPRESTIMOS: " + contar("tb_emprestimos"));
        linha("");
        linha("CRIADO POR: " + GRUPO[0]);
        for (int i = 1; i < GRUPO.length; i++) {
            linha("            " + GRUPO[i]);
        }
        linha("");
        linha("DISCIPLINA: BANCO DE DADOS");
        linha("            2026/2");
        linha("PROFESSOR: HOWARD ROATTI");
        System.out.println(borda);

        if (erroBanco != null) {
            System.out.println("\nAtencao: nao foi possivel consultar o banco.");
            System.out.println(erroBanco);
        }
    }

    private void linha(String texto) {
        int espacos = Menu.LARGURA - 4 - texto.length();
        System.out.println("# " + texto + " ".repeat(Math.max(espacos, 0)) + " #");
    }

    private String centralizar(String texto) {
        int margem = Math.max((Menu.LARGURA - 4 - texto.length()) / 2, 0);
        return " ".repeat(margem) + texto;
    }

    // select count(1) total_{entidade} from {entidade}
    private String contar(String tabela) {
        if (erroBanco != null) {
            return "indisponivel";
        }
        String sql = "select count(1) total_" + tabela + " from " + tabela;
        try (Connection conn = Conexao.getConexao();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return String.valueOf(rs.getInt(1));
        } catch (SQLException e) {
            erroBanco = e.getMessage();
            return "indisponivel";
        }
    }
}
