package cinema.dao;

import cinema.Conexao;
import com.mongodb.client.MongoCollection;
import org.bson.Document;

import java.util.List;
import java.util.regex.Pattern;

import static com.mongodb.client.model.Accumulators.first;
import static com.mongodb.client.model.Accumulators.sum;
import static com.mongodb.client.model.Aggregates.*;
import static com.mongodb.client.model.Filters.*;
import static com.mongodb.client.model.Projections.computed;
import static com.mongodb.client.model.Projections.fields;
import static com.mongodb.client.model.Projections.include;
import static com.mongodb.client.model.Sorts.ascending;
import static com.mongodb.client.model.Sorts.descending;
import static com.mongodb.client.model.Sorts.orderBy;

public class RelatorioDAO {

    private MongoCollection<Document> sessoes() { return Conexao.colecao("sessoes"); }
    public void relatorioSessoesPorFilmeEPeriodo(String tituloBusca, String dataInicio, String dataFim) {
        System.out.println("\n--- Sessões do período por filme ---");
        boolean vazio = true;
        for (Document d : sessoes().find(and(
                        regex("filme.titulo", Pattern.quote(tituloBusca), "i"),  
                        gte("data_hora", dataInicio),
                        lte("data_hora", dataFim)))
                .sort(ascending("data_hora"))) {
            vazio = false;
            System.out.printf("Filme: %-25s | Sala %d | %s | R$ %.2f | Responsável: %s%n",
                    d.get("filme", Document.class).getString("titulo"),
                    Campos.inteiro(d.get("sala", Document.class), "numero"),
                    d.getString("data_hora"),
                    Campos.decimal(d, "preco_ingresso"),
                    d.get("funcionario", Document.class).getString("nome"));
        }
        if (vazio) System.out.println("Nenhuma sessão encontrada para os filtros informados.");
    }
    public void relatorioFaturamentoPorSessao() {
        System.out.println("\n--- Faturamento por sessão ---");
        sessoes().aggregate(List.of(
                project(fields(
                        include("data_hora"),
                        computed("titulo", "$filme.titulo"),
                        computed("qtd_ingressos", new Document("$size", "$ingressos")),
                        computed("total_arrecadado", new Document("$sum", "$ingressos.valor_pago")))),
                sort(orderBy(descending("total_arrecadado"), ascending("data_hora")))
        )).forEach(d -> System.out.printf("Filme: %-25s | %s | Ingressos vendidos: %2d | Total: R$ %.2f%n",
                d.getString("titulo"), d.getString("data_hora"),
                Campos.inteiro(d, "qtd_ingressos"), Campos.decimal(d, "total_arrecadado")));
    }
    public void relatorioClientesQueMaisCompraram() {
        System.out.println("\n--- Clientes que mais compraram ingressos ---");
        sessoes().aggregate(List.of(
                unwind("$ingressos"),
                group("$ingressos.cliente.id_cliente",
                        first("nome", "$ingressos.cliente.nome"),
                        sum("qtd_ingressos", 1),
                        sum("total_gasto", "$ingressos.valor_pago")),
                sort(orderBy(descending("qtd_ingressos"), descending("total_gasto")))
        )).forEach(d -> System.out.printf("Cliente: %-25s | Ingressos comprados: %2d | Total gasto: R$ %.2f%n",
                d.getString("nome"), Campos.inteiro(d, "qtd_ingressos"), Campos.decimal(d, "total_gasto")));
    }
    public void relatorioOcupacaoDeSalas() {
        System.out.println("\n--- Ocupação das salas por sessão ---");
        sessoes().aggregate(List.of(
                lookup("salas", "sala.id_sala", "_id", "dados_sala"),
                unwind("$dados_sala"),
                project(fields(
                        include("data_hora"),
                        computed("sala", "$sala.numero"),
                        computed("titulo", "$filme.titulo"),
                        computed("capacidade", "$dados_sala.capacidade"),
                        computed("ingressos_vendidos", new Document("$size", "$ingressos")))),
                sort(orderBy(ascending("sala"), ascending("data_hora")))
        )).forEach(d -> {
            int capacidade = Campos.inteiro(d, "capacidade");
            int vendidos = Campos.inteiro(d, "ingressos_vendidos");
            double ocupacao = capacidade == 0 ? 0 : (100.0 * vendidos / capacidade);
            System.out.printf("Sala %d | Filme: %-25s | %s | Ocupação: %d/%d (%.1f%%)%n",
                    Campos.inteiro(d, "sala"), d.getString("titulo"), d.getString("data_hora"),
                    vendidos, capacidade, ocupacao);
        });
    }
}
