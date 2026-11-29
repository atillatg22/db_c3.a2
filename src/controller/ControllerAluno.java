package controller;

import com.mongodb.ErrorCategory;
import com.mongodb.MongoWriteException;
import com.mongodb.client.MongoCollection;
import conexion.Conexao;
import model.Aluno;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

// Acesso a tb_alunos (e a tb_emprestimos para contar e apagar os emprestimos do aluno).
// Erros do banco chegam como MongoException (nao verificada); regras de negocio, como IllegalStateException.
public class ControllerAluno {

    // db.tb_alunos.countDocuments({id_aluno: X})
    public boolean existe(int idAluno) {
        return alunos().countDocuments(new Document("id_aluno", idAluno)) > 0;
    }

    // idIgnorado e o proprio aluno na atualizacao; na insercao passamos 0.
    // db.tb_alunos.countDocuments({matricula: "M", id_aluno: {$ne: idIgnorado}})
    public boolean existeMatricula(String matricula, int idIgnorado) {
        return alunos().countDocuments(new Document("matricula", matricula)
                .append("id_aluno", new Document("$ne", idIgnorado))) > 0;
    }

    // db.tb_emprestimos.countDocuments({id_aluno: X})
    public int contarEmprestimos(int idAluno) {
        return (int) emprestimos().countDocuments(new Document("id_aluno", idAluno));
    }

    // Devolve o documento relido do banco, ja com o id gerado.
    public Aluno inserir(Aluno aluno) {
        if (existeMatricula(aluno.getMatricula(), 0)) {
            throw new IllegalStateException("Ja existe um aluno com essa matricula.");
        }

        int id = MongoUtil.proximoId(alunos(), "id_aluno");
        // db.tb_alunos.insertOne({id_aluno: ..., nome: ..., matricula: ..., turma: ..., email: ...})
        try {
            alunos().insertOne(new Document("id_aluno", id)
                    .append("nome", aluno.getNome())
                    .append("matricula", aluno.getMatricula())
                    .append("turma", aluno.getTurma())
                    .append("email", MongoUtil.textoOuNull(aluno.getEmail())));
        } catch (MongoWriteException e) {
            throw traduzirMatriculaDuplicada(e);
        }
        return buscar(id);
    }

    // Devolve o documento relido do banco, para a tela exibir como ficou (item 7.d.7 do edital).
    public Aluno atualizar(Aluno aluno) {
        if (!existe(aluno.getIdAluno())) {
            throw new IllegalStateException("Aluno nao encontrado.");
        }
        if (existeMatricula(aluno.getMatricula(), aluno.getIdAluno())) {
            throw new IllegalStateException("Ja existe outro aluno com essa matricula.");
        }

        // db.tb_alunos.updateOne({id_aluno: X}, {$set: {nome: ..., matricula: ..., ...}})  -- o id nao muda
        try {
            alunos().updateOne(new Document("id_aluno", aluno.getIdAluno()),
                    new Document("$set", new Document("nome", aluno.getNome())
                            .append("matricula", aluno.getMatricula())
                            .append("turma", aluno.getTurma())
                            .append("email", MongoUtil.textoOuNull(aluno.getEmail()))));
        } catch (MongoWriteException e) {
            throw traduzirMatriculaDuplicada(e);
        }
        return buscar(aluno.getIdAluno());
    }

    // Se o aluno tem emprestimos, so remove quando apagarEmprestimos for true.
    // Sem transacao: os emprestimos saem primeiro, para nunca sobrar emprestimo sem aluno.
    public void remover(int idAluno, boolean apagarEmprestimos) {
        if (!existe(idAluno)) {
            throw new IllegalStateException("Aluno nao encontrado.");
        }
        if (contarEmprestimos(idAluno) > 0 && !apagarEmprestimos) {
            throw new IllegalStateException("Aluno possui emprestimos e nao pode ser removido.");
        }

        if (apagarEmprestimos) {
            // db.tb_emprestimos.deleteMany({id_aluno: X})
            emprestimos().deleteMany(new Document("id_aluno", idAluno));
        }
        // db.tb_alunos.deleteOne({id_aluno: X})
        alunos().deleteOne(new Document("id_aluno", idAluno));
    }

    // db.tb_alunos.find({id_aluno: X}, {_id: 0}).limit(1)
    public Aluno buscar(int idAluno) {
        Document d = alunos().find(new Document("id_aluno", idAluno))
                .projection(new Document("_id", 0))
                .first();
        return d == null ? null : montar(d);
    }

    // db.tb_alunos.find({}, {_id: 0}).sort({id_aluno: 1})
    public List<Aluno> listar() {
        List<Aluno> alunos = new ArrayList<>();
        for (Document d : alunos().find()
                .projection(new Document("_id", 0))
                .sort(new Document("id_aluno", 1))) {
            alunos.add(montar(d));
        }
        return alunos;
    }

    // A checagem existeMatricula acima nao basta com dois inserts ao mesmo tempo: os dois passam por ela.
    // Quem garante a regra e o indice unico de matricula (erro 11000, DUPLICATE_KEY, no indice "matricula_1").
    // Outros erros de escrita (inclusive id_aluno repetido, limitacao conhecida) seguem como vieram.
    private RuntimeException traduzirMatriculaDuplicada(MongoWriteException e) {
        if (e.getError().getCategory() == ErrorCategory.DUPLICATE_KEY
                && e.getError().getMessage().contains("matricula_1")) {
            return new IllegalStateException("Ja existe um aluno com essa matricula.", e);
        }
        return e;
    }

    private Aluno montar(Document d) {
        return new Aluno(d.getInteger("id_aluno"), d.getString("nome"), d.getString("matricula"),
                d.getString("turma"), d.getString("email"));
    }

    private MongoCollection<Document> alunos() {
        return Conexao.getBanco().getCollection("tb_alunos");
    }

    private MongoCollection<Document> emprestimos() {
        return Conexao.getBanco().getCollection("tb_emprestimos");
    }
}
