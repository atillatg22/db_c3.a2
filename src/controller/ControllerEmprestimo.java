package controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import conexion.Conexao;
import model.Aluno;
import model.Emprestimo;
import model.Livro;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Acesso a tb_emprestimos. Le tb_alunos e tb_livros direto no Mongo: nao depende do
// ControllerAluno nem do ControllerLivro (ver divisao de tarefas, bloco 1).
// Erros do banco chegam como MongoException (nao verificada); regras de negocio, como IllegalStateException.
public class ControllerEmprestimo {

    public boolean existe(int idEmprestimo) {
        return emprestimos().countDocuments(Filters.eq("id_emprestimo", idEmprestimo)) > 0;
    }

    public Emprestimo inserir(Emprestimo emprestimo) {
        validar(emprestimo);

        int id = MongoUtil.proximoId(emprestimos(), "id_emprestimo");
        // db.tb_emprestimos.insertOne({id_emprestimo: ..., id_aluno: ..., ...})
        emprestimos().insertOne(new Document("id_emprestimo", id)
                .append("id_aluno", emprestimo.getAluno().getIdAluno())
                .append("id_livro", emprestimo.getLivro().getIdLivro())
                .append("data_emprestimo", MongoUtil.paraDate(emprestimo.getDataEmprestimo()))
                .append("data_prevista_devolucao", MongoUtil.paraDate(emprestimo.getDataPrevistaDevolucao()))
                .append("data_devolucao", MongoUtil.paraDate(emprestimo.getDataDevolucao())));
        return buscar(id);
    }

    // Devolve o documento relido do banco, para a tela exibir como ficou (item 7.d.7 do edital).
    public Emprestimo atualizar(Emprestimo emprestimo) {
        if (!existe(emprestimo.getIdEmprestimo())) {
            throw new IllegalStateException("Emprestimo nao encontrado.");
        }
        validar(emprestimo);

        // db.tb_emprestimos.updateOne({id_emprestimo: X}, {$set: {...}})  -- o id nao muda
        emprestimos().updateOne(Filters.eq("id_emprestimo", emprestimo.getIdEmprestimo()), Updates.combine(
                Updates.set("id_aluno", emprestimo.getAluno().getIdAluno()),
                Updates.set("id_livro", emprestimo.getLivro().getIdLivro()),
                Updates.set("data_emprestimo", MongoUtil.paraDate(emprestimo.getDataEmprestimo())),
                Updates.set("data_prevista_devolucao", MongoUtil.paraDate(emprestimo.getDataPrevistaDevolucao())),
                Updates.set("data_devolucao", MongoUtil.paraDate(emprestimo.getDataDevolucao()))));
        return buscar(emprestimo.getIdEmprestimo());
    }

    // Emprestimo nao e referenciado por nenhuma outra colecao, entao a remocao e direta.
    public void remover(int idEmprestimo) {
        if (!existe(idEmprestimo)) {
            throw new IllegalStateException("Emprestimo nao encontrado.");
        }
        emprestimos().deleteOne(Filters.eq("id_emprestimo", idEmprestimo));
    }

    public Emprestimo buscar(int idEmprestimo) {
        List<Emprestimo> resultado = consultarComAlunoELivro(Filters.eq("id_emprestimo", idEmprestimo));
        return resultado.isEmpty() ? null : resultado.get(0);
    }

    public List<Emprestimo> listar() {
        return consultarComAlunoELivro(null);
    }

    // --- Alunos e livros, so para a tela de emprestimos escolher (leitura direta no Mongo) ---

    public List<Aluno> listarAlunos() {
        List<Aluno> lista = new ArrayList<>();
        for (Document d : alunos().find().projection(Projections.excludeId()).sort(Sorts.ascending("id_aluno"))) {
            lista.add(montarAluno(d));
        }
        return lista;
    }

    public Aluno buscarAluno(int idAluno) {
        Document d = alunos().find(Filters.eq("id_aluno", idAluno)).projection(Projections.excludeId()).first();
        return d == null ? null : montarAluno(d);
    }

    public List<Livro> listarLivros() {
        List<Livro> lista = new ArrayList<>();
        for (Document d : livros().find().projection(Projections.excludeId()).sort(Sorts.ascending("id_livro"))) {
            lista.add(montarLivro(d));
        }
        return lista;
    }

    public Livro buscarLivro(int idLivro) {
        Document d = livros().find(Filters.eq("id_livro", idLivro)).projection(Projections.excludeId()).first();
        return d == null ? null : montarLivro(d);
    }

    // Exemplares livres agora = quantidade - emprestimos em aberto do livro.
    public int contarDisponiveis(Livro livro) {
        return livro.getQuantidadeExemplares() - contarEmAberto(livro.getIdLivro(), 0);
    }

    // --- Regras ---

    private void validar(Emprestimo emprestimo) {
        // Nao confia na tela: confere tudo o que e obrigatorio.
        if (emprestimo.getAluno() == null || emprestimo.getLivro() == null
                || emprestimo.getDataEmprestimo() == null || emprestimo.getDataPrevistaDevolucao() == null) {
            throw new IllegalStateException("Aluno, livro, data do emprestimo e devolucao prevista sao obrigatorios.");
        }
        // R2: o Mongo nao tem chave estrangeira, entao o programa confere aluno e livro.
        if (alunos().countDocuments(Filters.eq("id_aluno", emprestimo.getAluno().getIdAluno())) == 0) {
            throw new IllegalStateException("Aluno nao encontrado.");
        }
        Livro livro = buscarLivro(emprestimo.getLivro().getIdLivro());
        if (livro == null) {
            throw new IllegalStateException("Livro nao encontrado.");
        }
        // R3
        if (emprestimo.getDataPrevistaDevolucao().isBefore(emprestimo.getDataEmprestimo())) {
            throw new IllegalStateException("A devolucao prevista nao pode ser antes da data do emprestimo.");
        }
        if (emprestimo.getDataDevolucao() != null
                && emprestimo.getDataDevolucao().isBefore(emprestimo.getDataEmprestimo())) {
            throw new IllegalStateException("A devolucao nao pode ser antes da data do emprestimo.");
        }
        // R3b: so se registra devolucao que ja aconteceu. A data prevista pode ser futura.
        if (emprestimo.getDataDevolucao() != null && emprestimo.getDataDevolucao().isAfter(LocalDate.now())) {
            throw new IllegalStateException("A devolucao nao pode ser depois de hoje.");
        }
        // R4: um emprestimo em aberto ocupa um exemplar. O proprio documento nao entra na conta ao
        // atualizar (no inserir o id ainda e 0, entao ninguem e excluido).
        if (emprestimo.getDataDevolucao() == null
                && contarEmAberto(livro.getIdLivro(), emprestimo.getIdEmprestimo()) >= livro.getQuantidadeExemplares()) {
            throw new IllegalStateException("Nao ha exemplar disponivel desse livro.");
        }
    }

    // db.tb_emprestimos.countDocuments({id_livro: X, data_devolucao: null, id_emprestimo: {$ne: idIgnorado}})
    private int contarEmAberto(int idLivro, int idIgnorado) {
        return (int) emprestimos().countDocuments(Filters.and(
                Filters.eq("id_livro", idLivro),
                Filters.eq("data_devolucao", null),
                Filters.ne("id_emprestimo", idIgnorado)));
    }

    // Junta cada emprestimo com o seu aluno e o seu livro (equivale ao JOIN da C2):
    // [ {$match}, {$lookup tb_alunos}, {$lookup tb_livros}, {$unwind aluno}, {$unwind livro}, {$sort} ]
    // O $unwind sem preservar vazios descarta emprestimo sem aluno/livro, como o JOIN fazia.
    private List<Emprestimo> consultarComAlunoELivro(Bson filtro) {
        List<Bson> pipeline = new ArrayList<>();
        if (filtro != null) {
            pipeline.add(Aggregates.match(filtro));
        }
        pipeline.add(Aggregates.lookup("tb_alunos", "id_aluno", "id_aluno", "aluno"));
        pipeline.add(Aggregates.lookup("tb_livros", "id_livro", "id_livro", "livro"));
        pipeline.add(Aggregates.unwind("$aluno"));
        pipeline.add(Aggregates.unwind("$livro"));
        pipeline.add(Aggregates.sort(Sorts.ascending("id_emprestimo")));

        List<Emprestimo> lista = new ArrayList<>();
        for (Document d : emprestimos().aggregate(pipeline)) {
            lista.add(new Emprestimo(d.getInteger("id_emprestimo"),
                    montarAluno(d.get("aluno", Document.class)),
                    montarLivro(d.get("livro", Document.class)),
                    MongoUtil.paraLocalDate(d.getDate("data_emprestimo")),
                    MongoUtil.paraLocalDate(d.getDate("data_prevista_devolucao")),
                    MongoUtil.paraLocalDate(d.getDate("data_devolucao"))));
        }
        return lista;
    }

    private Aluno montarAluno(Document d) {
        return new Aluno(d.getInteger("id_aluno"), d.getString("nome"), d.getString("matricula"),
                d.getString("turma"), d.getString("email"));
    }

    // ano_publicacao pode ser null (campo opcional): getInteger devolve null nesse caso.
    private Livro montarLivro(Document d) {
        return new Livro(d.getInteger("id_livro"), d.getString("titulo"), d.getString("autor"),
                d.getString("genero"), d.getInteger("ano_publicacao"), d.getInteger("quantidade_exemplares"));
    }

    private MongoCollection<Document> emprestimos() {
        return Conexao.getBanco().getCollection("tb_emprestimos");
    }

    private MongoCollection<Document> alunos() {
        return Conexao.getBanco().getCollection("tb_alunos");
    }

    private MongoCollection<Document> livros() {
        return Conexao.getBanco().getCollection("tb_livros");
    }
}
