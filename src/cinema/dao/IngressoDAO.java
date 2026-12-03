package cinema.dao;

import cinema.Conexao;
import cinema.RegraNegocioException;
import cinema.modelo.Ingresso;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.result.UpdateResult;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.ArrayList;
import java.util.List;

import static com.mongodb.client.model.Aggregates.*;
import static com.mongodb.client.model.Filters.*;
import static com.mongodb.client.model.Projections.computed;
import static com.mongodb.client.model.Projections.excludeId;
import static com.mongodb.client.model.Projections.fields;
import static com.mongodb.client.model.Sorts.ascending;
import static com.mongodb.client.model.Updates.pull;
import static com.mongodb.client.model.Updates.push;

public class IngressoDAO {

    private MongoCollection<Document> sessoes() { return Conexao.colecao("sessoes"); }
    private static final Bson PROJECAO_INGRESSO = project(fields(
            excludeId(),
            computed("id_ingresso", "$ingressos.id_ingresso"),
            computed("id_sessao", "$_id"),
            computed("id_cliente", "$ingressos.cliente.id_cliente"),
            computed("nome_cliente", "$ingressos.cliente.nome"),
            computed("assento", "$ingressos.assento"),
            computed("forma_pagamento", "$ingressos.forma_pagamento"),
            computed("valor_pago", "$ingressos.valor_pago"),
            computed("data_compra", "$ingressos.data_compra"),
            computed("titulo_filme", "$filme.titulo"),
            computed("data_hora_sessao", "$data_hora")));

    public boolean assentoOcupado(int idSessao, String assento) {
        return sessoes().countDocuments(and(eq("_id", idSessao), eq("ingressos.assento", assento))) > 0;
    }

    public void vender(Ingresso i) {
        Document cliente = Conexao.colecao("clientes").find(eq("_id", i.idCliente)).first();
        if (cliente == null) throw new RegraNegocioException("cliente id=" + i.idCliente + " não existe.");

        i.id = Conexao.proximoId("ingressos");
        Document ingresso = new Document("id_ingresso", i.id)
                .append("cliente", new Document("id_cliente", i.idCliente).append("nome", cliente.getString("nome")))
                .append("assento", i.assento)
                .append("forma_pagamento", i.formaPagamento)
                .append("valor_pago", i.valorPago)
                .append("data_compra", i.dataCompra);

        UpdateResult r = sessoes().updateOne(
                and(eq("_id", i.idSessao), ne("ingressos.assento", i.assento)),
                push("ingressos", ingresso));

        if (r.getMatchedCount() == 0) {
            if (sessoes().countDocuments(eq("_id", i.idSessao)) == 0) {
                throw new RegraNegocioException("sessão id=" + i.idSessao + " não existe.");
            }
            throw new RegraNegocioException("o assento " + i.assento + " já foi vendido para essa sessão.");
        }
    }

    public List<Ingresso> listarTodos() {
        List<Ingresso> lista = new ArrayList<>();
        sessoes().aggregate(List.of(
                unwind("$ingressos"),
                PROJECAO_INGRESSO,
                sort(ascending("id_ingresso"))
        )).forEach(d -> lista.add(mapear(d)));
        return lista;
    }

    public Ingresso buscarPorId(int id) {
        Document d = sessoes().aggregate(List.of(
                match(eq("ingressos.id_ingresso", id)),   // o índice acha a sessão
                unwind("$ingressos"),
                match(eq("ingressos.id_ingresso", id)),   
                PROJECAO_INGRESSO
        )).first();
        return d == null ? null : mapear(d);
    }

    public void cancelar(int id) {
        sessoes().updateOne(eq("ingressos.id_ingresso", id), pull("ingressos", new Document("id_ingresso", id)));
    }

    private Ingresso mapear(Document d) {
        Ingresso i = new Ingresso(
                Campos.inteiro(d, "id_ingresso"),
                Campos.inteiro(d, "id_sessao"),
                Campos.inteiro(d, "id_cliente"),
                d.getString("assento"),
                d.getString("forma_pagamento"),
                Campos.decimal(d, "valor_pago"),
                d.getString("data_compra"));
        i.tituloFilme = d.getString("titulo_filme");
        i.dataHoraSessao = d.getString("data_hora_sessao");
        i.nomeCliente = d.getString("nome_cliente");
        return i;
    }
}
