package reports;

import conexion.Conexao;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

// Le as consultas de src/sql e imprime o resultado em forma de tabela.
public class Relatorios {
    private static final String PASTA_SQL = "src/sql/";

    public void emprestimosPorAluno() {
        executar("TOTAL DE EMPRESTIMOS POR ALUNO", "relatorio_emprestimos_por_aluno.sql", "Nenhum aluno cadastrado.");
    }

    public void emprestimosPorLivro() {
        executar("TOTAL DE EMPRESTIMOS POR LIVRO", "relatorio_emprestimos_por_livro.sql", "Nenhum livro cadastrado.");
    }

    public void emprestimosComAlunoELivro() {
        executar("EMPRESTIMOS (ALUNO E LIVRO)", "relatorio_emprestimos.sql", "Nenhum emprestimo cadastrado.");
    }

    public void emprestimosEmAtraso() {
        executar("EMPRESTIMOS EM ATRASO", "relatorio_atrasos.sql", "Nenhum emprestimo em atraso.");
    }

    private void executar(String titulo, String arquivo, String mensagemVazio) {
        System.out.println("\n--- " + titulo + " ---");
        try (Connection conn = Conexao.getConexao();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(lerConsulta(arquivo))) {

            ResultSetMetaData meta = rs.getMetaData();
            int colunas = meta.getColumnCount();

            String[] cabecalho = new String[colunas];
            int[] larguras = new int[colunas];
            for (int i = 0; i < colunas; i++) {
                cabecalho[i] = meta.getColumnLabel(i + 1).toUpperCase();
                larguras[i] = cabecalho[i].length();
            }

            List<String[]> linhas = new ArrayList<>();
            while (rs.next()) {
                String[] linha = new String[colunas];
                for (int i = 0; i < colunas; i++) {
                    String valor = rs.getString(i + 1);
                    linha[i] = valor == null ? "" : valor;
                    larguras[i] = Math.max(larguras[i], linha[i].length());
                }
                linhas.add(linha);
            }

            if (linhas.isEmpty()) {
                System.out.println(mensagemVazio);
                return;
            }

            imprimirLinha(cabecalho, larguras);
            imprimirSeparador(larguras);
            for (String[] linha : linhas) {
                imprimirLinha(linha, larguras);
            }
        } catch (SQLException | IOException e) {
            System.out.println("Nao foi possivel gerar o relatorio: " + e.getMessage());
        }
    }

    private String lerConsulta(String arquivo) throws IOException {
        return Files.readString(Path.of(PASTA_SQL + arquivo));
    }

    private void imprimirLinha(String[] valores, int[] larguras) {
        StringBuilder linha = new StringBuilder();
        for (int i = 0; i < valores.length; i++) {
            linha.append(String.format("%-" + larguras[i] + "s", valores[i]));
            if (i < valores.length - 1) {
                linha.append(" | ");
            }
        }
        System.out.println(linha);
    }

    private void imprimirSeparador(int[] larguras) {
        StringBuilder linha = new StringBuilder();
        for (int i = 0; i < larguras.length; i++) {
            linha.append("-".repeat(larguras[i]));
            if (i < larguras.length - 1) {
                linha.append("-+-");
            }
        }
        System.out.println(linha);
    }
}
