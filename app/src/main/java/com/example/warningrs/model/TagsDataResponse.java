package com.example.warningrs.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.List;


public class TagsDataResponse {

    public Data data;
    public JsonArray errors; // erro GraphQL (HM-09: serviço indisponível)
    
    public static class Data {
        public TagsData tags_data;
    }

    public static class TagsData {
        public List<Estacao> qualle_meteorologia;
        public String proximaAtualizacaoEm;
    }

    public static class Estacao {
        public String codigo;
        public Nome name;
        public String timestamp;      // HM-09: data/hora da última leitura
        public Posicao position;      // HM-02, HM-05
        public Dados data;            // HM-01, HM-03, HM-06
        public String type;           // HM-05: tipo de estação
        public JsonObject filter;     // HM-05: quais sensores a estação tem
        public JsonObject resource;   // HM-09: manutenção
     
        public String getNome() {
            return (name != null && name.general != null) ? name.general : codigo;
        }

        // HM-01 / HM-06: 0 normal, 1 atenção, 2 alerta, 3 inundação, null sem leitura
        public Integer getStatusInundacao() {
            if (data == null || data.rio == null) return null;
            JsonElement e = caminho(data.rio.rio_alarmes, "inundacao", "status", "value");
            return e == null ? null : e.getAsInt();
        }

        public boolean isLimiarAtivo() {
            if (data == null || data.rio == null) return false;
            JsonElement e = caminho(data.rio.rio_alarmes, "inundacao", "ativo", "value");
            return e != null && e.getAsBoolean();
        }

        // HM-03
        public Double getChuva48h() {
            if (data == null || data.chuva == null || data.chuva.acumulado == null
                    || data.chuva.acumulado.h048 == null) return null;
            return data.chuva.acumulado.h048.value;
        }

        // Estação com sensor de nível = fluviométrica. O resto trato como meteorológica.
        public boolean isFluviometrica() {
            JsonElement e = caminho(filter, "relacao", "tem_nivel_do_rio");
            return e != null && e.getAsBoolean();
        }

        public String getRegiao() {
            return (position != null && position.regiao != null) ? position.regiao : "";
        }

        public boolean temPosicao() {
            return position != null && position.latitude != null && position.longitude != null;
        }

        public NivelAlerta getNivelRioAlerta() {
            return NivelAlerta.porRio(isLimiarAtivo(), getStatusInundacao());
        }

        // mm72 não vem nessa consulta, então quem chama passa o valor (ou null)
        public NivelAlerta getNivelChuva(Double mm72) {
            return NivelAlerta.porChuva(getChuva24h(), getChuva48h(), mm72);
        }

        // HM-09: a API avisa quando o sensor não é homologado (valido = false)
        public boolean temSensorNaoHomologado() {
            JsonObject rio = (data != null && data.rio != null) ? data.rio.homologacao : null;
            JsonObject chuva = (data != null && data.chuva != null) ? data.chuva.homologacao : null;
            return naoValido(rio) || naoValido(chuva);
        }

        private boolean naoValido(JsonObject homologacao) {
            JsonElement e = caminho(homologacao, "relacao", "valido", "value");
            return e != null && !e.getAsBoolean();
        }

        // HM-09
        public boolean isEmManutencao() {
            JsonElement e = caminho(resource, "estacao", "estado", "manutencao", "value");
            return e != null && e.getAsBoolean();
        }

        // HM-03
        public Double getNivelRio() {
            if (data == null || data.rio == null || data.rio.rio_nivel == null) return null;
            return data.rio.rio_nivel.value;
        }

        // HM-03
        public Double getChuva24h() {
            if (data == null || data.chuva == null || data.chuva.acumulado == null
                    || data.chuva.acumulado.h024 == null) return null;
            return data.chuva.acumulado.h024.value;
        }
    }
    

    public static class Nome {
        public String general;
        public String local;
    }

    public static class Posicao {
        public String bacia;
        public Double latitude;
        public Double longitude;
        public String regiao;
    }

    public static class Dados {
        // HM-03: Variáveis disponíveis na fonte
        public Rio rio;
        public Chuva chuva;
        public JsonObject pressaoatmos;
        public JsonObject senstermica;
        public JsonObject radiacaosolar;
        public JsonObject temperatura;
        public JsonObject umidade;
        public JsonObject vento;
    }

    public static class Rio {
        public JsonObject rio_alarmes;
        public Valor<Double> rio_nivel;
        // deixei como JsonElement porque não sei o formato que a API manda aqui,
        // e um tipo errado faria o Gson falhar na resposta inteira
        public Valor<JsonElement> rio_nivel_tendencia;
        public JsonObject homologacao;
    }

    public static class Chuva {
        public Acumulado acumulado;
        public JsonObject homologacao;
    }

    public static class Acumulado {
        // A API não tem h072. O mm72 é calculado pelo histórico
        // (ver HistoricoResponse.somarChuva)
        public Valor<Double> min005;
        public Valor<Double> h001;
        public Valor<Double> h003;
        public Valor<Double> h006;
        public Valor<Double> h012;
        public Valor<Double> h024;
        public Valor<Double> h048;
        public Valor<Double> h168;
    }

    public static class Valor<T> {
        public T value;
    }

    // Chaves em ordem, devolve null se algum nível faltar ou for null
    public static JsonElement caminho(JsonElement raiz, String... chaves) {
        JsonElement atual = raiz;
        for (String chave : chaves) {
            if (atual == null || !atual.isJsonObject()) return null;
            atual = atual.getAsJsonObject().get(chave);
        }
        return (atual == null || atual.isJsonNull()) ? null : atual;
    }

}
