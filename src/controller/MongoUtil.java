package controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Sorts;
import org.bson.Document;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Date;

// Conversoes e consultas usadas por todos os controllers.
public class MongoUtil {

    // O BSON so tem data com hora. Gravamos a meia-noite em UTC para que a data
    // seja a mesma em qualquer fuso (Mac, VM ou mongosh).
    public static Date paraDate(LocalDate data) {
        if (data == null) {
            return null;
        }
        return Date.from(data.atStartOfDay(ZoneOffset.UTC).toInstant());
    }

    // Caminho inverso: le a data em UTC para nao "voltar um dia" no fuso de Brasilia (UTC-3).
    public static LocalDate paraLocalDate(Date data) {
        if (data == null) {
            return null;
        }
        return data.toInstant().atZone(ZoneOffset.UTC).toLocalDate();
    }

    // Campo opcional (email, genero): mantem o valor como veio; vazio ou em branco vira null.
    // O documento sempre recebe o campo (com null), nunca fica sem ele. Ver CONTRATO_BANCO.md.
    public static String textoOuNull(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return null;
        }
        return valor;
    }

    // Proximo id = maior id da colecao + 1 (1 se a colecao estiver vazia).
    // Equivale a: db.colecao.find({}, {campo: 1, _id: 0}).sort({campo: -1}).limit(1)
    // O indice unico do campo impede id repetido se dois inserts calcularem o mesmo valor.
    public static int proximoId(MongoCollection<Document> colecao, String campo) {
        Document maior = colecao.find()
                .projection(Projections.fields(Projections.include(campo), Projections.excludeId()))
                .sort(Sorts.descending(campo))
                .first();
        return maior == null ? 1 : maior.getInteger(campo) + 1;
    }
}
