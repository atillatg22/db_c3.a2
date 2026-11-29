package teste;

import com.mongodb.MongoException;
import com.mongodb.client.MongoDatabase;
import conexion.Conexao;
import controller.MongoUtil;
import org.bson.Document;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Diagnostico da etapa 1: confere conexao, versao do servidor e as conversoes do MongoUtil.
// So faz leituras: nao cria colecao nem grava documento.
// Uso: ./executar.sh teste.TesteConexao  (ou java -Dmongo.banco=biblioteca_teste ... teste.TesteConexao)
public class TesteConexao {

    public static void main(String[] args) {
        int falhas = 0;
        try {
            MongoDatabase banco = Conexao.getBanco();
            System.out.println("Banco configurado: " + Conexao.getNomeBanco());

            Document ping = banco.runCommand(new Document("ping", 1));
            System.out.println("Ping: ok=" + ping.get("ok"));

            Document info = banco.runCommand(new Document("buildInfo", 1));
            System.out.println("Versao do servidor: " + info.getString("version"));

            List<String> colecoes = banco.listCollectionNames().into(new ArrayList<>());
            System.out.println("Colecoes: " + (colecoes.isEmpty() ? "(nenhuma)" : colecoes));

            LocalDate hoje = LocalDate.now();
            LocalDate volta = MongoUtil.paraLocalDate(MongoUtil.paraDate(hoje));
            boolean dataOk = hoje.equals(volta);
            System.out.println("Data ida e volta: " + hoje + " -> " + MongoUtil.paraDate(hoje).toInstant()
                    + " -> " + volta + (dataOk ? " [ok]" : " [FALHOU]"));
            if (!dataOk) {
                falhas++;
            }

            int proximo = MongoUtil.proximoId(banco.getCollection("tb_alunos"), "id_aluno");
            long total = banco.getCollection("tb_alunos").countDocuments();
            System.out.println("tb_alunos: " + total + " documentos, proximo id_aluno = " + proximo);
        } catch (IllegalStateException | IllegalArgumentException | MongoException e) {
            // Mensagem curta, sem stack trace (o edital pede interface amigavel).
            System.out.println("Erro: " + e.getMessage());
            falhas++;
        } finally {
            Conexao.fechar();
        }
        System.out.println(falhas == 0 ? "RESULTADO: OK" : "RESULTADO: FALHOU");
        System.exit(falhas == 0 ? 0 : 1);
    }
}
