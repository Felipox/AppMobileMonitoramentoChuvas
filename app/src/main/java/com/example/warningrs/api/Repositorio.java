package com.example.warningrs.api;

import android.content.Context;

import com.example.warningrs.R;
import com.example.warningrs.model.Chuva72h;
import com.example.warningrs.model.HistoricoResponse;
import com.example.warningrs.model.TagsDataResponse;
import com.example.warningrs.model.TagsDataResponse.Estacao;
import com.example.warningrs.util.Datas;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Único lugar que fala com a API. As telas pedem os dados pra cá.
 *
 * Guarda a última resposta na memória por dois motivos:
 *  1) a API limita 120 requisições por minuto e só atualiza a cada 5 min;
 *  2) se a internet cair, dá pra continuar mostrando o último dado (HM-09).
 */
public class Repositorio {

    private static final String URL_BASE = "https://redehidrometeorologica.defesacivil.rs.gov.br/";
    private static final long VALIDADE_ESTACOES_MS = 5 * 60 * 1000L;
    private static final long VALIDADE_72H_MS = 15 * 60 * 1000L;

    private static Repositorio instancia;

    private final DefesaCivilApi api;
    private final Context context;

    private List<Estacao> estacoes = new ArrayList<>();
    private long estacoesBaixadasEm = 0;

    private final Map<String, Chuva72h> cache72h = new HashMap<>();
    private final Map<String, Long> cache72hHorario = new HashMap<>();

    // Interface simples pra devolver o resultado pra tela
    public interface Retorno<T> {
        void sucesso(T dados);
        void erro(String mensagem);
    }

    private Repositorio(Context context) {
        this.context = context.getApplicationContext();
        api = new Retrofit.Builder()
                .baseUrl(URL_BASE)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(DefesaCivilApi.class);
    }

    public static synchronized Repositorio get(Context context) {
        if (instancia == null) instancia = new Repositorio(context);
        return instancia;
    }

    // A API recusa qualquer mudança no texto da consulta, por isso ele fica
    // em um arquivo em res/raw, copiado da documentação. NÃO adicionar/tirar campos!
    // (espaço e quebra de linha podem mudar sem problema)
    private String lerConsulta(int idArquivo) {
        try (InputStream entrada = context.getResources().openRawResource(idArquivo);
             Scanner scanner = new Scanner(entrada, "UTF-8")) {
            return scanner.useDelimiter("\\A").next();
        } catch (IOException e) {
            throw new IllegalStateException("Não consegui ler a consulta", e);
        }
    }

    public List<Estacao> getEstacoesEmCache() {
        return estacoes;
    }

    // horário (em ms) da última consulta que deu certo
    public long getBaixadoEm() {
        return estacoesBaixadasEm;
    }

    public Estacao buscarPorCodigo(String codigo) {
        for (Estacao e : estacoes) {
            if (e.codigo != null && e.codigo.equals(codigo)) return e;
        }
        return null;
    }

    private Call<TagsDataResponse> chamadaEstacoes() {
        return api.buscarEstacoes(new GraphQLRequest(lerConsulta(R.raw.consulta_tags_data), null));
    }

    private Call<HistoricoResponse> chamadaHistorico(String codigo, int horas, String intervalo) {
        Date agora = new Date();
        Map<String, String> variaveis = new HashMap<>();
        variaveis.put("stationCode", codigo);
        variaveis.put("startDate", Datas.paraConsulta(Datas.horasAtras(agora, horas)));
        variaveis.put("endDate", Datas.paraConsulta(agora));
        variaveis.put("interval", intervalo);
        return api.buscarHistorico(new GraphQLRequest(lerConsulta(R.raw.consulta_historic), variaveis));
    }

    // ---------- estações ----------

    /** @param forcar true quando o usuário aperta "Atualizar" */
    public void carregarEstacoes(boolean forcar, Retorno<List<Estacao>> retorno) {
        boolean cacheValido = System.currentTimeMillis() - estacoesBaixadasEm < VALIDADE_ESTACOES_MS;
        if (!forcar && cacheValido && !estacoes.isEmpty()) {
            retorno.sucesso(estacoes);
            return;
        }

        // enqueue roda em outra thread e o retorno já volta na thread da tela
        chamadaEstacoes().enqueue(new Callback<TagsDataResponse>() {
            @Override
            public void onResponse(Call<TagsDataResponse> call, Response<TagsDataResponse> response) {
                List<Estacao> lista = extrairEstacoes(response);
                if (lista == null) {
                    retorno.erro("Serviço indisponível (HTTP " + response.code() + ")");
                } else {
                    guardar(lista);
                    retorno.sucesso(lista);
                }
            }

            @Override
            public void onFailure(Call<TagsDataResponse> call, Throwable t) {
                retorno.erro(mensagemDeFalha(t));
            }
        });
    }

    // Versão "travando a thread", só pro Worker das notificações (já roda em segundo plano)
    public List<Estacao> carregarEstacoesAgora() throws IOException {
        List<Estacao> lista = extrairEstacoes(chamadaEstacoes().execute());
        if (lista == null) throw new IOException("Resposta inválida da API");
        guardar(lista);
        return lista;
    }

    private synchronized void guardar(List<Estacao> lista) {
        estacoes = lista;
        estacoesBaixadasEm = System.currentTimeMillis();
    }

    // GraphQL pode responder HTTP 200 e mesmo assim ter erro, por isso tantas checagens
    private List<Estacao> extrairEstacoes(Response<TagsDataResponse> response) {
        TagsDataResponse corpo = response.body();
        if (!response.isSuccessful() || corpo == null || corpo.data == null
                || corpo.data.tags_data == null) {
            return null;
        }
        return corpo.data.tags_data.qualle_meteorologia;
    }

    // ---------- histórico ----------

    public void carregarHistorico(String codigo, int horas, String intervalo,
                                  Retorno<List<HistoricoResponse.Item>> retorno) {
        chamadaHistorico(codigo, horas, intervalo).enqueue(new Callback<HistoricoResponse>() {
            @Override
            public void onResponse(Call<HistoricoResponse> call, Response<HistoricoResponse> response) {
                List<HistoricoResponse.Item> itens = extrairHistorico(response);
                if (itens == null) {
                    retorno.erro("Histórico indisponível (HTTP " + response.code() + ")");
                } else {
                    retorno.sucesso(itens);
                }
            }

            @Override
            public void onFailure(Call<HistoricoResponse> call, Throwable t) {
                retorno.erro(mensagemDeFalha(t));
            }
        });
    }

    private List<HistoricoResponse.Item> extrairHistorico(Response<HistoricoResponse> response) {
        HistoricoResponse corpo = response.body();
        if (!response.isSuccessful() || corpo == null || corpo.data == null
                || corpo.data.historic == null) {
            return null;
        }
        return corpo.data.historic.items;
    }

    // ---------- chuva de 72h ----------

    // devolve null se ainda não calculei (ou se o cálculo ficou velho)
    public synchronized Chuva72h getChuva72hEmCache(String codigo) {
        Long horario = cache72hHorario.get(codigo);
        if (horario == null || System.currentTimeMillis() - horario > VALIDADE_72H_MS) return null;
        return cache72h.get(codigo);
    }

    private synchronized Chuva72h guardar72h(String codigo, List<HistoricoResponse.Item> itens) {
        Chuva72h resultado = new Chuva72h(HistoricoResponse.somarChuva(itens),
                HistoricoResponse.contarLeiturasDeChuva(itens));
        cache72h.put(codigo, resultado);
        cache72hHorario.put(codigo, System.currentTimeMillis());
        return resultado;
    }

    public void carregarChuva72h(String codigo, Retorno<Chuva72h> retorno) {
        Chuva72h salvo = getChuva72hEmCache(codigo);
        if (salvo != null) {
            retorno.sucesso(salvo);
            return;
        }
        carregarHistorico(codigo, 72, "HOUR_1", new Retorno<List<HistoricoResponse.Item>>() {
            @Override
            public void sucesso(List<HistoricoResponse.Item> itens) {
                retorno.sucesso(guardar72h(codigo, itens));
            }

            @Override
            public void erro(String mensagem) {
                retorno.erro(mensagem);
            }
        });
    }

    public Chuva72h carregarChuva72hAgora(String codigo) throws IOException {
        Chuva72h salvo = getChuva72hEmCache(codigo);
        if (salvo != null) return salvo;
        List<HistoricoResponse.Item> itens =
                extrairHistorico(chamadaHistorico(codigo, 72, "HOUR_1").execute());
        if (itens == null) throw new IOException("Histórico indisponível");
        return guardar72h(codigo, itens);
    }

    private String mensagemDeFalha(Throwable t) {
        // IOException = problema de rede; o resto normalmente é resposta em formato inesperado
        if (t instanceof IOException) return "Sem conexão com o serviço. Verifique a internet.";
        return "Erro ao ler a resposta do serviço.";
    }
}
