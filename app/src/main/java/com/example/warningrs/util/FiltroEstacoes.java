package com.example.warningrs.util;

import com.example.warningrs.model.TagsDataResponse.Estacao;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

// HM-05: busca e filtros. Separei da tela pra conseguir testar.
public class FiltroEstacoes {

    public static final int TIPO_TODOS = 0;
    public static final int TIPO_FLUVIOMETRICA = 1;
    public static final int TIPO_METEOROLOGICA = 2;

    // "São José" -> "sao jose", assim a busca funciona sem acento
    public static String normalizar(String texto) {
        if (texto == null) return "";
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return semAcento.toLowerCase().trim();
    }

    /**
     * @param regiao    null = todas as regiões
     * @param favoritas null = não filtrar por favoritas
     */
    public static List<Estacao> filtrar(List<Estacao> todas, String busca, String regiao,
                                        int tipo, Set<String> favoritas) {
        String termo = normalizar(busca);
        List<Estacao> resultado = new ArrayList<>();

        for (Estacao e : todas) {
            if (favoritas != null && !favoritas.contains(e.codigo)) continue;
            if (regiao != null && !regiao.equals(e.getRegiao())) continue;
            if (tipo == TIPO_FLUVIOMETRICA && !e.isFluviometrica()) continue;
            if (tipo == TIPO_METEOROLOGICA && e.isFluviometrica()) continue;

            // a API não tem um campo "município", então procuro nos nomes
            String local = (e.name != null) ? e.name.local : null;
            String ondeProcurar = normalizar(e.getNome() + " " + local + " " + e.codigo);
            if (!ondeProcurar.contains(termo)) continue;

            resultado.add(e);
        }
        return resultado;
    }
}
