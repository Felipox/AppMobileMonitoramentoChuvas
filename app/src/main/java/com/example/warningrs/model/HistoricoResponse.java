package com.example.warningrs.model;

import com.google.gson.JsonArray;

import java.util.List;

// Resposta da consulta "historic" (HM-04)
public class HistoricoResponse {

    public Data data;
    public JsonArray errors;

    public static class Data {
        public Historico historic;
    }

    public static class Historico {
        public List<Item> items;
        public int totalCount;
    }

    public static class Item {
        public String ts; // horário de Brasília
        public Double rio_nivel;
        public Double chuva_mm; // chuva que caiu dentro desse bloco de tempo
        public Double temp_media;
        public Double umid_rel;
    }

    /**
     * Soma a chuva de todos os blocos. Usado pra achar o mm72.
     * Devolve null se nenhum bloco tiver leitura (diferente de 0 mm!).
     */
    public static Double somarChuva(List<Item> itens) {
        if (itens == null) return null;
        double soma = 0;
        boolean achou = false;
        for (Item item : itens) {
            if (item.chuva_mm != null) {
                soma += item.chuva_mm;
                achou = true;
            }
        }
        return achou ? soma : null;
    }

    // Quantos blocos vieram com chuva preenchida (pra avisar se a soma está incompleta)
    public static int contarLeiturasDeChuva(List<Item> itens) {
        if (itens == null) return 0;
        int total = 0;
        for (Item item : itens) {
            if (item.chuva_mm != null) total++;
        }
        return total;
    }
}
