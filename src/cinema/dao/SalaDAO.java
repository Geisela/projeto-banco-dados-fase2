package cinema.dao;

import cinema.Conexao;
import cinema.RegraNegocioException;
import cinema.modelo.Sala;
import com.mongodb.client.MongoCollection;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Sorts.ascending;
import static com.mongodb.client.model.Updates.set;

public class SalaDAO {

    private MongoCollection<Document> salas() { return Conexao.colecao("salas"); }
    private MongoCollection<Document> sessoes() { return Conexao.colecao("sessoes"); }

    public void inserir(Sala s) {
        if (salas().countDocuments(eq("numero", s.numero)) > 0) {
            throw new RegraNegocioException("já existe a sala número " + s.numero + ".");
        }
        s.id = Conexao.proximoId("salas");
        salas().insertOne(new Document("_id", s.id)
                .append("numero", s.numero)
                .append("capacidade", s.capacidade)
                .append("tipo_sala", s.tipoSala));
    }

    public List<Sala> listarTodos() {
        List<Sala> lista = new ArrayList<>();
        for (Document d : salas().find().sort(ascending("_id"))) lista.add(mapear(d));
        return lista;
    }

    public Sala buscarPorId(int id) {
        Document d = salas().find(eq("_id", id)).first();
        return d == null ? null : mapear(d);
    }

    public void atualizar(Sala s) {
        salas().updateOne(eq("_id", s.id), new Document("$set", new Document("numero", s.numero)
                .append("capacidade", s.capacidade)
                .append("tipo_sala", s.tipoSala)));
        sessoes().updateMany(eq("sala.id_sala", s.id), set("sala.numero", s.numero));
    }

    public void remover(int id) {
        if (sessoes().countDocuments(eq("sala.id_sala", id)) > 0) {
            throw new RegraNegocioException("a sala possui sessões cadastradas.");
        }
        salas().deleteOne(eq("_id", id));
    }

    private Sala mapear(Document d) {
        return new Sala(
                Campos.inteiro(d, "_id"),
                Campos.inteiro(d, "numero"),
                Campos.inteiro(d, "capacidade"),
                d.getString("tipo_sala"));
    }
}
