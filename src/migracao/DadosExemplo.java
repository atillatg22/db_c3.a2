package migracao;

import controller.MongoUtil;
import org.bson.Document;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Os mesmos dados do sql/02_dados_exemplo.sql, para criar as colecoes sem banco relacional (opcao --exemplo).
// As datas sao relativas ao dia de hoje, para sempre existir emprestimo em atraso.
public class DadosExemplo {

    public static List<Document> alunos() {
        List<Document> lista = new ArrayList<>();
        lista.add(aluno(1, "Ana Souza", "2026001", "1A", "ana.souza@escola.exemplo"));
        lista.add(aluno(2, "Bruno Lima", "2026002", "1A", null));
        lista.add(aluno(3, "Carla Mendes", "2026003", "2B", "carla.mendes@escola.exemplo"));
        lista.add(aluno(4, "Diego Ferreira", "2026004", "2B", null));
        lista.add(aluno(5, "Elisa Rocha", "2026005", "3C", "elisa.rocha@escola.exemplo"));
        return lista;
    }

    public static List<Document> livros() {
        List<Document> lista = new ArrayList<>();
        lista.add(livro(1, "Dom Casmurro", "Machado de Assis", "Romance", 1899, 3));
        lista.add(livro(2, "O Cortico", "Aluisio Azevedo", "Romance", 1890, 2));
        lista.add(livro(3, "Vidas Secas", "Graciliano Ramos", "Romance", 1938, 2));
        lista.add(livro(4, "O Auto da Compadecida", "Ariano Suassuna", "Teatro", 1955, 1));
        lista.add(livro(5, "Sagarana", "Joao Guimaraes Rosa", "Contos", 1946, 1));
        return lista;
    }

    // inicio = dias atras em que o livro foi emprestado; devolvidoHa = dias atras da devolucao (null = em aberto).
    // A devolucao prevista e sempre 14 dias depois do emprestimo, como no script SQL.
    public static List<Document> emprestimos() {
        List<Document> lista = new ArrayList<>();
        lista.add(emprestimo(1, 1, 1, 40, 30));   // Ana / Dom Casmurro, devolvido
        lista.add(emprestimo(2, 1, 3, 30, null)); // Ana / Vidas Secas, atrasado
        lista.add(emprestimo(3, 2, 2, 20, 10));   // Bruno / O Cortico, devolvido
        lista.add(emprestimo(4, 3, 1, 5, null));  // Carla / Dom Casmurro, em aberto
        lista.add(emprestimo(5, 4, 4, 25, null)); // Diego / O Auto da Compadecida, atrasado
        lista.add(emprestimo(6, 5, 5, 3, null));  // Elisa / Sagarana, em aberto
        return lista;
    }

    private static Document aluno(int id, String nome, String matricula, String turma, String email) {
        return new Document("id_aluno", id)
                .append("nome", nome)
                .append("matricula", matricula)
                .append("turma", turma)
                .append("email", MongoUtil.textoOuNull(email));
    }

    private static Document livro(int id, String titulo, String autor, String genero, Integer ano, int exemplares) {
        return new Document("id_livro", id)
                .append("titulo", titulo)
                .append("autor", autor)
                .append("genero", MongoUtil.textoOuNull(genero))
                .append("ano_publicacao", ano)
                .append("quantidade_exemplares", exemplares);
    }

    private static Document emprestimo(int id, int idAluno, int idLivro, int inicio, Integer devolvidoHa) {
        LocalDate hoje = LocalDate.now();
        LocalDate dataEmprestimo = hoje.minusDays(inicio);
        LocalDate devolucao = devolvidoHa == null ? null : hoje.minusDays(devolvidoHa);
        return new Document("id_emprestimo", id)
                .append("id_aluno", idAluno)
                .append("id_livro", idLivro)
                .append("data_emprestimo", MongoUtil.paraDate(dataEmprestimo))
                .append("data_prevista_devolucao", MongoUtil.paraDate(dataEmprestimo.plusDays(14)))
                .append("data_devolucao", MongoUtil.paraDate(devolucao));
    }
}
