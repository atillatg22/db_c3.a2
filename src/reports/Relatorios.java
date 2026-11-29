package reports;

import com.mongodb.MongoException;
import conexion.Conexao;
import controller.MongoUtil;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

// Relatorios com aggregate (item 7.a do edital):
//   1 e 2: sumarizacao com $group (partindo de tb_alunos / tb_livros)
//   3 e 4: juncao de colecoes com $lookup
// Os pipelines sao montados com Document (a mesma sintaxe do mongosh) para ficarem faceis de ler.
public class Relatorios {
    private static final long MILISSEGUNDOS_POR_DIA = 24L * 60 * 60 * 1000;

    /*
     * db.tb_alunos.aggregate([
     *   {$lookup: {from: "tb_emprestimos", localField: "id_aluno", foreignField: "id_aluno", as: "emp"}},
     *   {$unwind: {path: "$emp", preserveNullAndEmptyArrays: true}},
     *   {$group: {_id: "$id_aluno", matricula: {$first: "$matricula"}, aluno: {$first: "$nome"},
     *             total: {$sum: <1 se existe emp>}, em_aberto: {$sum: <1 se emp sem devolucao>}}},
     *   {$sort: {total: -1, aluno: 1}}
     * ])
     */
    public void emprestimosPorAluno() {
        List<Bson> pipeline = Arrays.asList(
                lookup("tb_emprestimos", "id_aluno", "id_aluno", "emp"),
                unwindPreservandoVazios("$emp"),
                new Document("$group", new Document("_id", "$id_aluno")
                        .append("matricula", new Document("$first", "$matricula"))
                        .append("aluno", new Document("$first", "$nome"))
                        .append("total", new Document("$sum", contaSeExiste()))
                        .append("em_aberto", new Document("$sum", contaSeEmAberto()))),
                new Document("$sort", new Document("total", -1).append("aluno", 1)));

        executar("TOTAL DE EMPRESTIMOS POR ALUNO", "tb_alunos", pipeline,
                new String[]{"matricula", "aluno", "total", "em_aberto"}, "Nenhum aluno cadastrado.");
    }

    /*
     * db.tb_livros.aggregate([
     *   {$lookup: {from: "tb_emprestimos", localField: "id_livro", foreignField: "id_livro", as: "emp"}},
     *   {$unwind: {path: "$emp", preserveNullAndEmptyArrays: true}},
     *   {$group: {_id: "$id_livro", titulo: {$first: "$titulo"}, autor: {$first: "$autor"},
     *             exemplares: {$first: "$quantidade_exemplares"}, total: {$sum: ...}, em_aberto: {$sum: ...}}},
     *   {$project: {..., disponiveis: {$subtract: ["$exemplares", "$em_aberto"]}}},
     *   {$sort: {total: -1, titulo: 1}}
     * ])
     */
    public void emprestimosPorLivro() {
        List<Bson> pipeline = Arrays.asList(
                lookup("tb_emprestimos", "id_livro", "id_livro", "emp"),
                unwindPreservandoVazios("$emp"),
                new Document("$group", new Document("_id", "$id_livro")
                        .append("titulo", new Document("$first", "$titulo"))
                        .append("autor", new Document("$first", "$autor"))
                        .append("exemplares", new Document("$first", "$quantidade_exemplares"))
                        .append("total", new Document("$sum", contaSeExiste()))
                        .append("em_aberto", new Document("$sum", contaSeEmAberto()))),
                new Document("$project", new Document("titulo", 1).append("autor", 1)
                        .append("exemplares", 1).append("total", 1)
                        .append("disponiveis", new Document("$subtract", Arrays.asList("$exemplares", "$em_aberto")))),
                new Document("$sort", new Document("total", -1).append("titulo", 1)));

        executar("TOTAL DE EMPRESTIMOS POR LIVRO", "tb_livros", pipeline,
                new String[]{"titulo", "autor", "exemplares", "total", "disponiveis"}, "Nenhum livro cadastrado.");
    }

    /*
     * db.tb_emprestimos.aggregate([
     *   {$lookup: {from: "tb_alunos", ... as: "aluno"}}, {$lookup: {from: "tb_livros", ... as: "livro"}},
     *   {$unwind: "$aluno"}, {$unwind: "$livro"},
     *   {$project: {id: "$id_emprestimo", aluno: "$aluno.nome", livro: "$livro.titulo",
     *               emprestimo: <dd/mm/aaaa>, previsto: <dd/mm/aaaa>,
     *               situacao: {$switch: devolvido | ATRASADO | em aberto}}},
     *   {$sort: {data_emprestimo: -1, id: 1}}
     * ])
     */
    public void emprestimosComAlunoELivro() {
        Date hoje = hoje();
        Document situacao = new Document("$switch", new Document("branches", Arrays.asList(
                new Document("case", new Document("$ne", Arrays.asList("$data_devolucao", null)))
                        .append("then", "devolvido"),
                new Document("case", new Document("$lt", Arrays.asList("$data_prevista_devolucao", hoje)))
                        .append("then", "ATRASADO")))
                .append("default", "em aberto"));

        List<Bson> pipeline = new ArrayList<>(juntarAlunoELivro());
        // Ordena antes do $project, enquanto data_emprestimo ainda e Date (e nao texto dd/mm/aaaa).
        pipeline.add(new Document("$sort", new Document("data_emprestimo", -1).append("id_emprestimo", 1)));
        pipeline.add(new Document("$project", new Document("_id", 0)
                .append("id", "$id_emprestimo")
                .append("aluno", "$aluno.nome")
                .append("livro", "$livro.titulo")
                .append("emprestimo", formatarData("$data_emprestimo"))
                .append("previsto", formatarData("$data_prevista_devolucao"))
                .append("situacao", situacao)));

        executar("EMPRESTIMOS (ALUNO E LIVRO)", "tb_emprestimos", pipeline,
                new String[]{"id", "aluno", "livro", "emprestimo", "previsto", "situacao"},
                "Nenhum emprestimo cadastrado.");
    }

    /*
     * db.tb_emprestimos.aggregate([
     *   {$match: {data_devolucao: null, data_prevista_devolucao: {$lt: HOJE}}},
     *   {$lookup: ...aluno}, {$lookup: ...livro}, {$unwind: "$aluno"}, {$unwind: "$livro"},
     *   {$project: {aluno: "$aluno.nome", turma: "$aluno.turma", livro: "$livro.titulo", previsto: <dd/mm/aaaa>,
     *               dias_atraso: {$toInt: {$divide: [{$subtract: [HOJE, "$data_prevista_devolucao"]}, 86400000]}}}},
     *   {$sort: {dias_atraso: -1, aluno: 1}}
     * ])
     * O MongoDB 4.4 nao tem $dateDiff: subtrair duas datas da a diferenca em milissegundos.
     */
    public void emprestimosEmAtraso() {
        Date hoje = hoje();
        List<Bson> pipeline = new ArrayList<>();
        pipeline.add(new Document("$match", new Document("data_devolucao", null)
                .append("data_prevista_devolucao", new Document("$lt", hoje))));
        pipeline.addAll(juntarAlunoELivro());
        pipeline.add(new Document("$project", new Document("_id", 0)
                .append("aluno", "$aluno.nome")
                .append("turma", "$aluno.turma")
                .append("livro", "$livro.titulo")
                .append("previsto", formatarData("$data_prevista_devolucao"))
                .append("dias_atraso", new Document("$toInt", new Document("$divide", Arrays.asList(
                        new Document("$subtract", Arrays.asList(hoje, "$data_prevista_devolucao")),
                        MILISSEGUNDOS_POR_DIA))))));
        pipeline.add(new Document("$sort", new Document("dias_atraso", -1).append("aluno", 1)));

        executar("EMPRESTIMOS EM ATRASO", "tb_emprestimos", pipeline,
                new String[]{"aluno", "turma", "livro", "previsto", "dias_atraso"}, "Nenhum emprestimo em atraso.");
    }

    // --- Pedacos de pipeline reaproveitados ---

    private static Document lookup(String colecao, String campoLocal, String campoOutra, String nome) {
        return new Document("$lookup", new Document("from", colecao)
                .append("localField", campoLocal)
                .append("foreignField", campoOutra)
                .append("as", nome));
    }

    // Mantem o aluno/livro sem emprestimo: gera 1 documento SEM o campo (equivale ao LEFT JOIN da C2).
    private static Document unwindPreservandoVazios(String campo) {
        return new Document("$unwind", new Document("path", campo).append("preserveNullAndEmptyArrays", true));
    }

    // 1 se o emprestimo existe, 0 se o documento veio vazio do $unwind.
    // Nao da para usar {$eq: ["$emp.data_devolucao", null]} direto: campo inexistente nao e igual a null.
    private static Document contaSeExiste() {
        return new Document("$cond", Arrays.asList(new Document("$ifNull", Arrays.asList("$emp", false)), 1, 0));
    }

    // 1 se o emprestimo existe e ainda nao foi devolvido.
    private static Document contaSeEmAberto() {
        Document existe = new Document("$ifNull", Arrays.asList("$emp", false));
        Document semDevolucao = new Document("$eq", Arrays.asList(
                new Document("$ifNull", Arrays.asList("$emp.data_devolucao", null)), null));
        return new Document("$cond", Arrays.asList(new Document("$and", Arrays.asList(existe, semDevolucao)), 1, 0));
    }

    // Empréstimo + seu aluno + seu livro. $unwind sem preservar vazios: igual ao JOIN da C2.
    private static List<Bson> juntarAlunoELivro() {
        return Arrays.asList(
                lookup("tb_alunos", "id_aluno", "id_aluno", "aluno"),
                lookup("tb_livros", "id_livro", "id_livro", "livro"),
                new Document("$unwind", "$aluno"),
                new Document("$unwind", "$livro"));
    }

    // As datas sao gravadas a meia-noite UTC, entao formatamos em UTC (o padrao do $dateToString).
    private static Document formatarData(String campo) {
        return new Document("$dateToString", new Document("date", campo).append("format", "%d/%m/%Y"));
    }

    // "Hoje" a meia-noite UTC, no mesmo formato das datas gravadas (equivale ao CURRENT_DATE da C2).
    // Nao usamos $$NOW: ele tem a hora atual e marcaria como atrasado o emprestimo que vence hoje.
    private static Date hoje() {
        return MongoUtil.paraDate(LocalDate.now());
    }

    // --- Execucao e impressao ---

    private void executar(String titulo, String colecao, List<Bson> pipeline, String[] colunas, String mensagemVazio) {
        System.out.println("\n--- " + titulo + " ---");
        List<String[]> linhas = new ArrayList<>();
        try {
            for (Document d : Conexao.getBanco().getCollection(colecao).aggregate(pipeline)) {
                String[] linha = new String[colunas.length];
                for (int i = 0; i < colunas.length; i++) {
                    Object valor = d.get(colunas[i]);
                    linha[i] = valor == null ? "" : valor.toString();
                }
                linhas.add(linha);
            }
        } catch (MongoException e) {
            System.out.println("Nao foi possivel gerar o relatorio: " + Conexao.descreverErro(e));
            return;
        } catch (IllegalStateException e) {   // config ausente ou incompleto
            System.out.println("Nao foi possivel gerar o relatorio: " + e.getMessage());
            return;
        }

        if (linhas.isEmpty()) {
            System.out.println(mensagemVazio);
            return;
        }

        String[] cabecalho = new String[colunas.length];
        int[] larguras = new int[colunas.length];
        for (int i = 0; i < colunas.length; i++) {
            cabecalho[i] = colunas[i].toUpperCase();
            larguras[i] = cabecalho[i].length();
        }
        for (String[] linha : linhas) {
            for (int i = 0; i < linha.length; i++) {
                larguras[i] = Math.max(larguras[i], linha[i].length());
            }
        }

        imprimirLinha(cabecalho, larguras);
        imprimirSeparador(larguras);
        for (String[] linha : linhas) {
            imprimirLinha(linha, larguras);
        }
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
