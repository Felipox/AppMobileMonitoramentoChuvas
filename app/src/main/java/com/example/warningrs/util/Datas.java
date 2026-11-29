package com.example.warningrs.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Funções de data. Usei SimpleDateFormat porque o java.time só existe
 * a partir do Android 8 (API 26) e o app aceita a API 24.
 */
public class Datas {

    // A API manda tudo no horário de Brasília e sem fuso no texto,
    // então preciso fixar o fuso aqui (senão usa o do celular)
    private static final TimeZone FUSO = TimeZone.getTimeZone("America/Sao_Paulo");

    // A leitura chega a cada 5 min. Passou de 30 min, considero atrasada.
    // (esse limite foi escolha minha, não é da API)
    private static final long LIMITE_ATRASO_MS = 30 * 60 * 1000L;

    private static SimpleDateFormat formato(String padrao) {
        SimpleDateFormat f = new SimpleDateFormat(padrao, new Locale("pt", "BR"));
        f.setTimeZone(FUSO);
        return f;
    }

    // Ex.: "2026-10-14T08:40:00.000". Devolve null se não der pra ler.
    public static Date lerDaApi(String texto) {
        if (texto == null || texto.length() < 19) return null;
        try {
            // corto nos segundos pra não depender dos milissegundos
            return formato("yyyy-MM-dd'T'HH:mm:ss").parse(texto.substring(0, 19));
        } catch (ParseException e) {
            return null;
        }
    }

    // Formato que a consulta historic pede
    public static String paraConsulta(Date data) {
        return formato("yyyy-MM-dd HH:mm:ss").format(data);
    }

    public static String paraTela(Date data) {
        if (data == null) return "sem data";
        return formato("dd/MM/yyyy HH:mm").format(data);
    }

    public static String curta(Date data) {
        if (data == null) return "";
        return formato("dd/MM HH:mm").format(data);
    }

    public static Date horasAtras(Date agora, int horas) {
        return new Date(agora.getTime() - horas * 60L * 60L * 1000L);
    }

    public static boolean estaAtrasada(Date leitura, Date agora) {
        return leitura == null || agora.getTime() - leitura.getTime() > LIMITE_ATRASO_MS;
    }
}
