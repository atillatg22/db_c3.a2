package controller;

import com.mongodb.client.MongoCollection;
import conexion.Conexao;
import model.Livro;
import org.bson.Document;

import java.time.Year;
import java.util.ArrayList;
import java.util.List;

// Acesso a tb_livros (e a tb_emprestimos para contar e apagar os emprestimos do livro).
// Erros do banco chegam como MongoException (nao verificada); regras de negocio, como IllegalStateException.
public class ControllerLivro {

    // db.tb_livros.countDocuments({id_livro: X})
    public boolean existe(int idLivro) {
        return livros().countDocuments(new Document("id_livro", idLivro)) > 0;
    }

    // db.tb_emprestimos.countDocuments({id_livro: X})
    public int contarEmprestimos(int idLivro) {
        return (int) emprestimos().countDocuments(new Document("id_livro", idLivro));
    }

    // Em aberto = ainda sem data de devolucao.
    // db.tb_emprestimos.countDocuments({id_livro: X, data_devolucao: null})
    public int contarEmprestimosAbertos(int idLivro) {
        return (int) emprestimos().countDocuments(new Document("id_livro", idLivro)
                .append("data_devolucao", null));
    }

    // Devolve o documento relido do banco, ja com o id gerado.
    public Livro inserir(Livro livro) {
        validar(livro);

        int id = MongoUtil.proximoId(livros(), "id_livro");
        // db.tb_livros.insertOne({id_livro: ..., titulo: ..., autor: ..., genero: ..., ...})
        livros().insertOne(new Document("id_livro", id)
                .append("titulo", livro.getTitulo())
                .append("autor", livro.getAutor())
                .append("genero", MongoUtil.textoOuNull(livro.getGenero()))
                .append("ano_publicacao", livro.getAnoPublicacao())
                .append("quantidade_exemplares", livro.getQuantidadeExemplares()));
        return buscar(id);
    }

    // Devolve o documento relido do banco, para a tela exibir como ficou (item 7.d.7 do edital).
    public Livro atualizar(Livro livro) {
        if (!existe(livro.getIdLivro())) {
            throw new IllegalStateException("Livro nao encontrado.");
        }
        validar(livro);
        if (livro.getQuantidadeExemplares() < contarEmprestimosAbertos(livro.getIdLivro())) {
            throw new IllegalStateException("A quantidade nao pode ser menor que o numero de emprestimos em aberto.");
        }

        // db.tb_livros.updateOne({id_livro: X}, {$set: {titulo: ..., autor: ..., ...}})  -- o id nao muda
        livros().updateOne(new Document("id_livro", livro.getIdLivro()),
                new Document("$set", new Document("titulo", livro.getTitulo())
                        .append("autor", livro.getAutor())
                        .append("genero", MongoUtil.textoOuNull(livro.getGenero()))
                        .append("ano_publicacao", livro.getAnoPublicacao())
                        .append("quantidade_exemplares", livro.getQuantidadeExemplares())));
        return buscar(livro.getIdLivro());
    }

    // Se o livro tem emprestimos, so remove quando apagarEmprestimos for true.
    // Sem transacao: os emprestimos saem primeiro, para nunca sobrar emprestimo sem livro.
    public void remover(int idLivro, boolean apagarEmprestimos) {
        if (!existe(idLivro)) {
            throw new IllegalStateException("Livro nao encontrado.");
        }
        if (contarEmprestimos(idLivro) > 0 && !apagarEmprestimos) {
            throw new IllegalStateException("Livro possui emprestimos e nao pode ser removido.");
        }

        if (apagarEmprestimos) {
            // db.tb_emprestimos.deleteMany({id_livro: X})
            emprestimos().deleteMany(new Document("id_livro", idLivro));
        }
        // db.tb_livros.deleteOne({id_livro: X})
        livros().deleteOne(new Document("id_livro", idLivro));
    }

    // db.tb_livros.find({id_livro: X}, {_id: 0}).limit(1)
    public Livro buscar(int idLivro) {
        Document d = livros().find(new Document("id_livro", idLivro))
                .projection(new Document("_id", 0))
                .first();
        return d == null ? null : montar(d);
    }

    // db.tb_livros.find({}, {_id: 0}).sort({id_livro: 1})
    public List<Livro> listar() {
        List<Livro> livros = new ArrayList<>();
        for (Document d : livros().find()
                .projection(new Document("_id", 0))
                .sort(new Document("id_livro", 1))) {
            livros.add(montar(d));
        }
        return livros;
    }

    private void validar(Livro livro) {
        if (livro.getQuantidadeExemplares() < 0) {
            throw new IllegalStateException("A quantidade de exemplares nao pode ser negativa.");
        }
        Integer ano = livro.getAnoPublicacao();
        if (ano != null && (ano < 1 || ano > Year.now().getValue())) {
            throw new IllegalStateException("Ano de publicacao invalido.");
        }
    }

    // ano_publicacao pode ser null (campo opcional): getInteger devolve null nesse caso.
    private Livro montar(Document d) {
        return new Livro(d.getInteger("id_livro"), d.getString("titulo"), d.getString("autor"),
                d.getString("genero"), d.getInteger("ano_publicacao"), d.getInteger("quantidade_exemplares"));
    }

    private MongoCollection<Document> livros() {
        return Conexao.getBanco().getCollection("tb_livros");
    }

    private MongoCollection<Document> emprestimos() {
        return Conexao.getBanco().getCollection("tb_emprestimos");
    }
}
