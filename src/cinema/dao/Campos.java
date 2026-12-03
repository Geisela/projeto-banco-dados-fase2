package cinema.dao;

import org.bson.Document;
final class Campos {

    private Campos() { }

    static int inteiro(Document d, String campo) {
        Object v = d.get(campo);
        return v == null ? 0 : ((Number) v).intValue();
    }

    static double decimal(Document d, String campo) {
        Object v = d.get(campo);
        return v == null ? 0 : ((Number) v).doubleValue();
    }
}
