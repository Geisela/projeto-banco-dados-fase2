package cinema.dao;

import cinema.Conexao;
import cinema.RegraNegocioException;
import cinema.modelo.Sessao;
import com.mongodb.client.MongoCollection;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

import static com.mongodb.client.model.Filters.and;
import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Projections.exclude;
import static com.mongodb.client.model.Sorts.ascending;

public class SessaoDAO {

    private MongoCollection<Document> sessoes() { return Conexao.colecao("sessoes"); }

    public void agendar(Sessao s) {
        Document doc = montarReferencias(s)
                .append("data_hora", s.dataHora)
                .append("preco_ingresso", s.precoIngresso)
                .append("ingressos", new ArrayList<Document>());
        if (sessoes().countDocuments(and(eq("sala.id_sala", s.idSala), eq("data_hora", s.dataHora))) > 0) {
            throw new RegraNegocioException("a sala já possui uma sessão em " + s.dataHora + ".");
        }
        s.id = Conexao.proximoId("sessoes");
        doc.put("_id", s.id);
        sessoes().insertOne(doc);
    }

    public List<Sessao> listarTodas() {
        List<Sessao> lista = new ArrayList<>();
        for (Document d : sessoes().find().projection(exclude("ingressos")).sort(ascending("data_hora"))) {
            lista.add(mapear(d));
        }
        return lista;
    }

    public Sessao buscarPorId(int id) {
        Document d = sessoes().find(eq("_id", id)).projection(exclude("ingressos")).first();
        return d == null ? null : mapear(d);
    }

    public void atualizar(Sessao s) {
        Document novosDados = montarReferencias(s)
                .append("data_hora", s.dataHora)
                .append("preco_ingresso", s.precoIngresso);
        sessoes().updateOne(eq("_id", s.id), new Document("$set", novosDados));
    }
    public void cancelar(int id) {
        sessoes().deleteOne(eq("_id", id));
    }

    private Document montarReferencias(Sessao s) {
        Document filme = Conexao.colecao("filmes").find(eq("_id", s.idFilme)).first();
        if (filme == null) throw new RegraNegocioException("filme id=" + s.idFilme + " não existe.");
        Document sala = Conexao.colecao("salas").find(eq("_id", s.idSala)).first();
        if (sala == null) throw new RegraNegocioException("sala id=" + s.idSala + " não existe.");
        Document funcionario = Conexao.colecao("funcionarios").find(eq("_id", s.idFuncionario)).first();
        if (funcionario == null) throw new RegraNegocioException("funcionário id=" + s.idFuncionario + " não existe.");

        return new Document("filme", new Document("id_filme", s.idFilme).append("titulo", filme.getString("titulo")))
                .append("sala", new Document("id_sala", s.idSala).append("numero", Campos.inteiro(sala, "numero")))
                .append("funcionario", new Document("id_funcionario", s.idFuncionario)
                        .append("nome", funcionario.getString("nome")));
    }

    private Sessao mapear(Document d) {
        Document filme = d.get("filme", Document.class);
        Document sala = d.get("sala", Document.class);
        Document funcionario = d.get("funcionario", Document.class);
        Sessao s = new Sessao(
                Campos.inteiro(d, "_id"),
                Campos.inteiro(filme, "id_filme"),
                Campos.inteiro(sala, "id_sala"),
                Campos.inteiro(funcionario, "id_funcionario"),
                d.getString("data_hora"),
                Campos.decimal(d, "preco_ingresso"));
        s.tituloFilme = filme.getString("titulo");
        s.numeroSala = Campos.inteiro(sala, "numero");
        s.nomeFuncionario = funcionario.getString("nome");
        return s;
    }
}
