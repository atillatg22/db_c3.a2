package migracao;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import conexion.Conexao;
import org.bson.Document;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Script de criacao das colecoes (item 4 do edital).
 *
 * Uso (da raiz do projeto):
 *   ./executar.sh migracao.CriarColecoes                        le o Oracle e cria as colecoes
 *   ./executar.sh migracao.CriarColecoes --preparar-relacional  cria e popula as tabelas no Oracle
 *   ./executar.sh migracao.CriarColecoes --exemplo              cria as colecoes com dados de exemplo, sem banco
 *                                                               relacional
 * Acrescente --postgres as duas primeiras formas para usar o PostgreSQL (banco da C2) no lugar do Oracle.
 *
 * As colecoes sao apagadas e recriadas a cada execucao: rodar de novo nao duplica documentos.
 */
public class CriarColecoes {

    public static void main(String[] args) {
        List<String> opcoes = new ArrayList<>(Arrays.asList(args));
        boolean oracle = !opcoes.remove("--postgres");
        String opcao = opcoes.isEmpty() ? "" : opcoes.get(0);
        int codigoSaida = 0;
        try {
            switch (opcao) {
                case "":
                    migrar(new FonteRelacional(oracle));
                    break;
                case "--exemplo":
                    criarComExemplo();
                    break;
                case "--preparar-relacional":
                    prepararRelacional(new FonteRelacional(oracle));
                    break;
                default:
                    System.out.println("Opcao desconhecida: " + opcao);
                    System.out.println("Use: (sem opcao) | --preparar-relacional | --exemplo  [--postgres]");
                    codigoSaida = 1;
            }
        } catch (SQLException | IOException | IllegalStateException | IllegalArgumentException | MongoException e) {
            System.out.println("Erro: " + e.getMessage());
            codigoSaida = 1;
        } finally {
            Conexao.fechar();
        }
        System.exit(codigoSaida);
    }

    private static void migrar(FonteRelacional fonte) throws SQLException {
        System.out.println("Lendo as tabelas do " + fonte.getNome() + "...");
        // Le tudo ANTES de mexer no Mongo: se o banco relacional falhar, as colecoes atuais ficam intactas.
        List<Document> alunos = fonte.lerAlunos();
        List<Document> livros = fonte.lerLivros();
        List<Document> emprestimos = fonte.lerEmprestimos();
        Map<String, Long> totaisTabelas = fonte.contarTabelas();
        // Confere a origem antes de apagar as colecoes: uma recusa aqui deixa o Mongo intacto.
        verificarOrigem(fonte.getNome(), alunos, livros, emprestimos);

        criarColecoes(alunos, livros, emprestimos);
        compararTotais(fonte.getNome().toUpperCase(), totaisTabelas);
    }

    // Recusa a migracao quando ela apagaria as colecoes sem ter o que colocar no lugar, ou quando
    // criaria emprestimos apontando para alunos/livros que nao existem. Biblioteca sem emprestimos e valida.
    private static void verificarOrigem(String nomeFonte, List<Document> alunos, List<Document> livros,
                                        List<Document> emprestimos) {
        if (alunos.isEmpty() && livros.isEmpty() && emprestimos.isEmpty()) {
            throw new IllegalStateException("As tres tabelas estao vazias no " + nomeFonte
                    + ": nada para migrar. As colecoes do MongoDB nao foram alteradas.");
        }
        if (!emprestimos.isEmpty() && (alunos.isEmpty() || livros.isEmpty())) {
            String vazia = alunos.isEmpty() ? "tb_alunos" : "tb_livros";
            throw new IllegalStateException("A tabela " + vazia + " esta vazia no " + nomeFonte
                    + ", mas tb_emprestimos nao: os emprestimos ficariam sem referencia. "
                    + "As colecoes do MongoDB nao foram alteradas.");
        }
        String[] nomes = FonteRelacional.TABELAS;
        List<List<Document>> dados = Arrays.asList(alunos, livros, emprestimos);
        for (int i = 0; i < nomes.length; i++) {
            if (dados.get(i).isEmpty()) {
                System.out.println("Aviso: a tabela " + nomes[i] + " esta vazia no " + nomeFonte
                        + "; a colecao sera criada sem documentos.");
            }
        }
    }

    private static void criarComExemplo() {
        System.out.println("Usando os dados de exemplo (sem banco relacional)...");
        List<Document> alunos = DadosExemplo.alunos();
        List<Document> livros = DadosExemplo.livros();
        List<Document> emprestimos = DadosExemplo.emprestimos();

        Map<String, Long> esperado = new LinkedHashMap<>();
        esperado.put("tb_alunos", (long) alunos.size());
        esperado.put("tb_livros", (long) livros.size());
        esperado.put("tb_emprestimos", (long) emprestimos.size());

        criarColecoes(alunos, livros, emprestimos);
        compararTotais("ESPERADO", esperado);
    }

    private static void prepararRelacional(FonteRelacional fonte) throws SQLException, IOException {
        System.out.println("Preparando as tabelas da C2 no " + fonte.getNome() + "...");
        if (fonte.prepararRelacional()) {
            System.out.println("Tabelas criadas e dados de exemplo inseridos.");
        } else {
            System.out.println("As tabelas ja existem no " + fonte.getNome() + ". Nada foi alterado.");
        }
        String extra = fonte.getNome().equals("Oracle") ? "" : " --postgres";
        System.out.println("Agora rode: ./executar.sh migracao.CriarColecoes" + extra);
    }

    private static void criarColecoes(List<Document> alunos, List<Document> livros, List<Document> emprestimos) {
        MongoDatabase banco = Conexao.getBanco();
        System.out.println("Recriando as colecoes no banco MongoDB '" + Conexao.getNomeBanco() + "'...");

        MongoCollection<Document> colAlunos = recriar(banco, "tb_alunos");
        MongoCollection<Document> colLivros = recriar(banco, "tb_livros");
        MongoCollection<Document> colEmprestimos = recriar(banco, "tb_emprestimos");

        // Indices unicos: o Mongo recusa id ou matricula repetidos (papel da PK/UNIQUE da C2).
        IndexOptions unico = new IndexOptions().unique(true);
        colAlunos.createIndex(Indexes.ascending("id_aluno"), unico);
        colAlunos.createIndex(Indexes.ascending("matricula"), unico);
        colLivros.createIndex(Indexes.ascending("id_livro"), unico);
        colEmprestimos.createIndex(Indexes.ascending("id_emprestimo"), unico);
        // Indices simples nas referencias: aceleram o $lookup e o countDocuments da remocao.
        colEmprestimos.createIndex(Indexes.ascending("id_aluno"));
        colEmprestimos.createIndex(Indexes.ascending("id_livro"));

        inserir(colAlunos, alunos);
        inserir(colLivros, livros);
        inserir(colEmprestimos, emprestimos);
    }

    // drop + createCollection: comeca sempre do zero, por isso o script pode rodar varias vezes.
    private static MongoCollection<Document> recriar(MongoDatabase banco, String nome) {
        banco.getCollection(nome).drop();
        banco.createCollection(nome);
        return banco.getCollection(nome);
    }

    private static void inserir(MongoCollection<Document> colecao, List<Document> documentos) {
        if (!documentos.isEmpty()) {   // insertMany com lista vazia da erro
            colecao.insertMany(documentos);
        }
    }

    private static void compararTotais(String origem, Map<String, Long> totaisOrigem) {
        MongoDatabase banco = Conexao.getBanco();
        System.out.println();
        System.out.println(String.format("%-16s %10s %10s", "COLECAO", origem, "MONGODB"));
        boolean tudoCerto = true;
        for (Map.Entry<String, Long> item : totaisOrigem.entrySet()) {
            long noMongo = banco.getCollection(item.getKey()).countDocuments();
            boolean igual = noMongo == item.getValue();
            tudoCerto &= igual;
            System.out.println(String.format("%-16s %10d %10d  %s",
                    item.getKey(), item.getValue(), noMongo, igual ? "[ok]" : "[DIFERENTE]"));
        }
        System.out.println();
        System.out.println(tudoCerto ? "Colecoes criadas com sucesso." : "Atencao: os totais nao batem.");
        if (!tudoCerto) {
            throw new IllegalStateException("Totais diferentes entre a origem e o MongoDB.");
        }
    }
}
