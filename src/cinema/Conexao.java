package cinema;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import org.bson.Document;

import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Updates.inc;

public class Conexao {

    public static final String URI = System.getenv().getOrDefault("MONGODB_URI", "mongodb://localhost:27017");
    public static final String NOME_BANCO = System.getenv().getOrDefault("MONGODB_DB", "cinema");

    private static final Logger LOG_DRIVER = Logger.getLogger("org.mongodb.driver");

    private static MongoClient cliente;

    public static synchronized MongoDatabase banco() {
        if (cliente == null) {
            LOG_DRIVER.setLevel(Level.OFF);
            MongoClientSettings settings = MongoClientSettings.builder()
                    .applyConnectionString(new ConnectionString(URI))
                    .applyToClusterSettings(b -> b.serverSelectionTimeout(5, TimeUnit.SECONDS))
                    .build();
            cliente = MongoClients.create(settings);
            Runtime.getRuntime().addShutdownHook(new Thread(cliente::close));
        }
        return cliente.getDatabase(NOME_BANCO);
    }

    public static MongoCollection<Document> colecao(String nome) {
        return banco().getCollection(nome);
    }

    public static void verificar() {
        banco().runCommand(new Document("ping", 1));
    }

    public static int proximoId(String nomeColecao) {
        Document contador = colecao("contadores").findOneAndUpdate(
                eq("_id", nomeColecao),
                inc("seq", 1),
                new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER));
        return ((Number) contador.get("seq")).intValue();
    }
}
