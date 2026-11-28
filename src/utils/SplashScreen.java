package utils;

import com.mongodb.MongoException;
import conexion.Conexao;

public class SplashScreen {
    private static final String SISTEMA = "SISTEMA DE BIBLIOTECA ESCOLAR";
    // Nomes completos dos integrantes (item 6.b do edital).
    private static final String[] GRUPO = {"ATILLA TAYLLER GAMA DA ROCHA", "LUIZ HENRIQUE BECALLI DE FARIA"};

    private String erroBanco;

    public void exibir() {
        String borda = "#".repeat(Menu.LARGURA);
        System.out.println(borda);
        linha(centralizar(SISTEMA));
        linha("");
        linha("TOTAL DE DOCUMENTOS EXISTENTES");
        linha("  1 - ALUNOS:      " + contar("tb_alunos"));
        linha("  2 - LIVROS:      " + contar("tb_livros"));
        linha("  3 - EMPRESTIMOS: " + contar("tb_emprestimos"));
        linha("");
        // Os nomes ficam na linha de baixo, recuados: "CRIADO POR: " + nome completo
        // passaria da largura da moldura.
        linha("CRIADO POR:");
        for (String integrante : GRUPO) {
            linha("  " + integrante);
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

    // db.<colecao>.countDocuments({})  -- consulta que conta os documentos (item 6.c do edital).
    // Se a primeira contagem falhar, as outras nem tentam (evita esperar o timeout 3 vezes).
    private String contar(String colecao) {
        if (erroBanco != null) {
            return "indisponivel";
        }
        try {
            return String.valueOf(Conexao.getBanco().getCollection(colecao).countDocuments());
        } catch (MongoException e) {
            erroBanco = Conexao.descreverErro(e);
            return "indisponivel";
        } catch (IllegalStateException e) {   // config ausente ou incompleto
            erroBanco = e.getMessage();
            return "indisponivel";
        }
    }
}
