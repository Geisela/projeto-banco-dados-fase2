package cinema.dao;

import cinema.Conexao;
import cinema.RegraNegocioException;
import cinema.modelo.Filme;
import com.mongodb.client.MongoCollection;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Sorts.ascending;
import static com.mongodb.client.model.Updates.set;

public class FilmeDAO {

    private MongoCollection<Document> filmes() { return Conexao.colecao("filmes"); }
    private MongoCollection<Document> sessoes() { return Conexao.colecao("sessoes"); }

    public void inserir(Filme f) {
        f.id = Conexao.proximoId("filmes");
        filmes().insertOne(new Document("_id", f.id)
                .append("titulo", f.titulo)
                .append("genero", f.genero)
                .append("duracao_minutos", f.duracaoMinutos)
                .append("classificacao_indicativa", f.classificacaoIndicativa)
                .append("sinopse", f.sinopse));
    }

    public List<Filme> listarTodos() {
        List<Filme> lista = new ArrayList<>();
        for (Document d : filmes().find().sort(ascending("_id"))) lista.add(mapear(d));
        return lista;
    }

    public Filme buscarPorId(int id) {
        Document d = filmes().find(eq("_id", id)).first();
        return d == null ? null : mapear(d);
    }

    public void atualizar(Filme f) {
        filmes().updateOne(eq("_id", f.id), new Document("$set", new Document("titulo", f.titulo)
                .append("genero", f.genero)
                .append("duracao_minutos", f.duracaoMinutos)
                .append("classificacao_indicativa", f.classificacaoIndicativa)
                .append("sinopse", f.sinopse)));
        sessoes().updateMany(eq("filme.id_filme", f.id), set("filme.titulo", f.titulo));
    }

    public void remover(int id) {
        if (sessoes().countDocuments(eq("filme.id_filme", id)) > 0) {
            throw new RegraNegocioException("o filme possui sessões cadastradas.");
        }
        filmes().deleteOne(eq("_id", id));
    }

    private Filme mapear(Document d) {
        return new Filme(
                Campos.inteiro(d, "_id"),
                d.getString("titulo"),
                d.getString("genero"),
                Campos.inteiro(d, "duracao_minutos"),
                d.getString("classificacao_indicativa"),
                d.getString("sinopse"));
    }
}
