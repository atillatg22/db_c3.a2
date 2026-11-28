package conexion;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoException;
import com.mongodb.MongoSecurityException;
import com.mongodb.MongoTimeoutException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Conexao {
    // Arquivo com a URI do Mongo (usuario e senha) e o nome do banco. Fica fora do Git (.gitignore).
    private static final String ARQUIVO_CONFIG = "config.local.properties";
    // Tempo maximo esperando o servidor responder. Sem isso o driver espera 30 s antes de dar erro.
    private static final int TIMEOUT_SEGUNDOS = 5;

    // Sem SLF4J no classpath, o driver imprime um aviso no console ao conectar.
    // Desligamos o log do driver: os erros chegam ao programa como MongoException.
    // (Guardado em campo estatico porque o java.util.logging pode descartar o Logger sem referencia.)
    private static final Logger LOG_DRIVER = Logger.getLogger("org.mongodb.driver");
    static {
        LOG_DRIVER.setLevel(Level.OFF);
    }

    private static Properties config;
    // Um unico MongoClient para o programa todo: ele ja mantem um pool de conexoes.
    private static MongoClient cliente;

    // Devolve o banco configurado em mongo.banco. A conexao so e aberta de fato no primeiro comando.
    public static synchronized MongoDatabase getBanco() {
        if (cliente == null) {
            MongoClientSettings settings = MongoClientSettings.builder()
                    .applyConnectionString(new ConnectionString(obter("mongo.uri")))
                    .applyToClusterSettings(b -> b.serverSelectionTimeout(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS))
                    .build();
            cliente = MongoClients.create(settings);
        }
        return cliente.getDatabase(getNomeBanco());
    }

    public static String getNomeBanco() {
        return obter("mongo.banco");
    }

    // Traduz os erros de conexao mais comuns para uma mensagem clara (sem stack trace e sem a URI).
    public static String descreverErro(MongoException e) {
        if (e instanceof MongoTimeoutException) {
            return "O MongoDB nao respondeu em " + TIMEOUT_SEGUNDOS + " segundos. "
                    + "Confira se a VM esta ligada e o endereco em mongo.uri.";
        }
        if (e instanceof MongoSecurityException) {
            return "O MongoDB recusou o usuario ou a senha de mongo.uri.";
        }
        return e.getMessage();
    }

    public static synchronized void fechar() {
        if (cliente != null) {
            cliente.close();
            cliente = null;
        }
    }

    // Conexao JDBC com o PostgreSQL da C2. Usada so pelo script de migracao (pacote migracao).
    public static Connection getConexaoPostgres() throws SQLException {
        try {
            return DriverManager.getConnection(obter("pg.url"), obter("pg.usuario"), obter("pg.senha"));
        } catch (IllegalStateException e) {
            throw new SQLException(e.getMessage(), e);
        }
    }

    /**
     * Conexao JDBC da C2, mantida so para o projeto continuar compilando.
     * Sai na etapa 3, quando os controllers, os relatorios e a splash passarem a usar o MongoDB.
     */
    @Deprecated
    public static Connection getConexao() throws SQLException {
        return getConexaoPostgres();
    }

    // Uma propriedade passada na linha de comando (-Dmongo.banco=biblioteca_teste) tem prioridade
    // sobre o arquivo. Assim da para testar em outro banco sem editar o config.
    private static String obter(String chave) {
        String valor = System.getProperty(chave);
        if (valor == null) {
            valor = carregarConfig().getProperty(chave);
        }
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalStateException("A chave " + chave + " nao foi preenchida no " + ARQUIVO_CONFIG + ".");
        }
        return valor.trim();
    }

    // Le o arquivo so na primeira chamada.
    private static synchronized Properties carregarConfig() {
        if (config == null) {
            Properties p = new Properties();
            try (InputStream in = new FileInputStream(ARQUIVO_CONFIG)) {
                p.load(in);
            } catch (IOException e) {
                throw new IllegalStateException("Nao foi possivel ler " + ARQUIVO_CONFIG
                        + ". Copie o config.exemplo.properties e preencha os dados do banco.", e);
            }
            config = p;
        }
        return config;
    }
}
