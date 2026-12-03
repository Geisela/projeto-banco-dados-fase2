package cinema.dao;

import cinema.Conexao;
import cinema.RegraNegocioException;
import cinema.modelo.Funcionario;
import com.mongodb.client.MongoCollection;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Sorts.ascending;
import static com.mongodb.client.model.Updates.set;

public class FuncionarioDAO {

    private MongoCollection<Document> funcionarios() { return Conexao.colecao("funcionarios"); }
    private MongoCollection<Document> sessoes() { return Conexao.colecao("sessoes"); }

    public void inserir(Funcionario f) {
        if (funcionarios().countDocuments(eq("cpf", f.cpf)) > 0) {
            throw new RegraNegocioException("já existe um funcionário com o CPF " + f.cpf + ".");
        }
        f.id = Conexao.proximoId("funcionarios");
        funcionarios().insertOne(new Document("_id", f.id)
                .append("nome", f.nome)
                .append("cpf", f.cpf)
                .append("cargo", f.cargo)
                .append("telefone", f.telefone));
    }

    public List<Funcionario> listarTodos() {
        List<Funcionario> lista = new ArrayList<>();
        for (Document d : funcionarios().find().sort(ascending("_id"))) lista.add(mapear(d));
        return lista;
    }

    public Funcionario buscarPorId(int id) {
        Document d = funcionarios().find(eq("_id", id)).first();
        return d == null ? null : mapear(d);
    }

    public void atualizar(Funcionario f) {
        funcionarios().updateOne(eq("_id", f.id), new Document("$set", new Document("nome", f.nome)
                .append("cpf", f.cpf)
                .append("cargo", f.cargo)
                .append("telefone", f.telefone)));
        sessoes().updateMany(eq("funcionario.id_funcionario", f.id), set("funcionario.nome", f.nome));
    }

    public void remover(int id) {
        if (sessoes().countDocuments(eq("funcionario.id_funcionario", id)) > 0) {
            throw new RegraNegocioException("o funcionário é responsável por sessões cadastradas.");
        }
        funcionarios().deleteOne(eq("_id", id));
    }

    private Funcionario mapear(Document d) {
        return new Funcionario(
                Campos.inteiro(d, "_id"),
                d.getString("nome"),
                d.getString("cpf"),
                d.getString("cargo"),
                d.getString("telefone"));
    }
}
