package cinema.dao;

import cinema.Conexao;
import cinema.RegraNegocioException;
import cinema.modelo.Cliente;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.UpdateOptions;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Sorts.ascending;
import static com.mongodb.client.model.Updates.set;

public class ClienteDAO {

    private MongoCollection<Document> clientes() { return Conexao.colecao("clientes"); }
    private MongoCollection<Document> sessoes() { return Conexao.colecao("sessoes"); }

    public void inserir(Cliente c) {
        if (clientes().countDocuments(eq("cpf", c.cpf)) > 0) {
            throw new RegraNegocioException("já existe um cliente com o CPF " + c.cpf + ".");
        }
        c.id = Conexao.proximoId("clientes");
        clientes().insertOne(new Document("_id", c.id)
                .append("nome", c.nome)
                .append("cpf", c.cpf)
                .append("email", c.email)
                .append("telefone", c.telefone));
    }

    public List<Cliente> listarTodos() {
        List<Cliente> lista = new ArrayList<>();
        for (Document d : clientes().find().sort(ascending("_id"))) lista.add(mapear(d));
        return lista;
    }

    public Cliente buscarPorId(int id) {
        Document d = clientes().find(eq("_id", id)).first();
        return d == null ? null : mapear(d);
    }

    public void atualizar(Cliente c) {
        clientes().updateOne(eq("_id", c.id), new Document("$set", new Document("nome", c.nome)
                .append("cpf", c.cpf)
                .append("email", c.email)
                .append("telefone", c.telefone)));
        sessoes().updateMany(
                eq("ingressos.cliente.id_cliente", c.id),
                set("ingressos.$[i].cliente.nome", c.nome),
                new UpdateOptions().arrayFilters(List.of(eq("i.cliente.id_cliente", c.id))));
    }

    public void remover(int id) {
        if (sessoes().countDocuments(eq("ingressos.cliente.id_cliente", id)) > 0) {
            throw new RegraNegocioException("o cliente possui ingressos comprados.");
        }
        clientes().deleteOne(eq("_id", id));
    }

    private Cliente mapear(Document d) {
        return new Cliente(
                Campos.inteiro(d, "_id"),
                d.getString("nome"),
                d.getString("cpf"),
                d.getString("email"),
                d.getString("telefone"));
    }
}
