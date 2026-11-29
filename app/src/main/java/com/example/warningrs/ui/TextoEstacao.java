package com.example.warningrs.ui;

import com.example.warningrs.model.Chuva72h;
import com.example.warningrs.model.NivelAlerta;
import com.example.warningrs.model.TagsDataResponse.Estacao;
import com.example.warningrs.util.Datas;

import java.util.Date;
import java.util.Locale;

// Textos que aparecem em mais de uma tela (lista, mapa e detalhes)
public class TextoEstacao {

    public static String numero(Double valor, String unidade) {
        if (valor == null) return "sem dado";
        return String.format(new Locale("pt", "BR"), "%.1f %s", valor, unidade);
    }

    // Estado geral = o pior entre chuva e rio. É só pra resumir na tela,
    // os dois continuam aparecendo separados
    public static NivelAlerta estadoGeral(Estacao e, Chuva72h chuva72h) {
        Double mm72 = (chuva72h != null) ? chuva72h.mm : null;
        return NivelAlerta.maior(e.getNivelChuva(mm72), e.getNivelRioAlerta());
    }

    public static String resumo(Estacao e, Chuva72h chuva72h) {
        Double mm72 = (chuva72h != null) ? chuva72h.mm : null;
        String texto = "Chuva: " + e.getNivelChuva(mm72).texto
                + (mm72 == null ? " (sem 72h)" : "")
                + "  |  Rio: " + e.getNivelRioAlerta().texto
                + "\n24h: " + numero(e.getChuva24h(), "mm");
        if (e.isFluviometrica()) texto += "  |  Nível: " + numero(e.getNivelRio(), "m");
        return texto;
    }

    // HM-09: data da leitura + avisos
    public static String situacaoDosDados(Estacao e) {
        Date leitura = Datas.lerDaApi(e.timestamp);
        String texto = "Leitura: " + Datas.paraTela(leitura);
        if (Datas.estaAtrasada(leitura, new Date())) texto += "\n⚠ Dados atrasados ou ausentes";
        if (e.isEmManutencao()) texto += "\n⚠ Estação em manutenção";
        if (e.temSensorNaoHomologado()) texto += "\n⚠ Há sensor não homologado";
        return texto;
    }
}
