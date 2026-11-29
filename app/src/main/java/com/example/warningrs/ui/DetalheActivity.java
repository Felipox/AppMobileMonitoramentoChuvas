package com.example.warningrs.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.Spinner;
import android.widget.TextView;

import com.example.warningrs.R;
import com.example.warningrs.api.Repositorio;
import com.example.warningrs.model.Chuva72h;
import com.example.warningrs.model.HistoricoResponse;
import com.example.warningrs.model.NivelAlerta;
import com.example.warningrs.model.TagsDataResponse;
import com.example.warningrs.model.TagsDataResponse.Estacao;
import com.example.warningrs.notificacao.Push;
import com.example.warningrs.util.Datas;
import com.example.warningrs.util.Favoritos;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

// Detalhes da estação: HM-03, HM-04, HM-06, HM-08 e HM-09
public class DetalheActivity extends BaseActivity {

    public static final String EXTRA_CODIGO = "codigo";

    // períodos do gráfico: as três listas têm que ficar na mesma ordem
    private static final String[] PERIODOS = {"Últimas 24 horas", "Últimas 72 horas",
            "Últimos 7 dias", "Últimos 30 dias"};
    private static final int[] HORAS = {24, 72, 7 * 24, 30 * 24};
    private static final String[] INTERVALOS = {"HOUR_1", "HOUR_1", "HOUR_3", "HOUR_12"};

    private Repositorio repositorio;
    private String codigo;
    private Estacao estacao;
    private int pedidoAtual = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        montarTela(R.layout.activity_detalhe);

        repositorio = Repositorio.get(this);
        codigo = getIntent().getStringExtra(EXTRA_CODIGO);
        if (codigo == null) {
            finish();
            return;
        }

        CheckBox favorita = findViewById(R.id.checkFavorita);
        favorita.setChecked(Favoritos.contem(this, codigo));
        favorita.setOnCheckedChangeListener((botao, marcado) -> {
            Favoritos.definir(this, codigo, marcado);
            Push.favoritaMudou(this, codigo, marcado); // HM-07: tópico da estação
        });

        configurarPeriodo();
        carregarEstacao();
    }

    private void configurarPeriodo() {
        Spinner spinner = findViewById(R.id.spinnerPeriodo);
        ArrayAdapter<String> a = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, PERIODOS);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(a);
        // o onItemSelected já é chamado sozinho na primeira vez
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                carregarHistorico(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });
    }

    private void carregarEstacao() {
        // busca de novo porque, abrindo pela notificação, o cache pode estar vazio
        repositorio.carregarEstacoes(false, new Repositorio.Retorno<List<Estacao>>() {
            @Override
            public void sucesso(List<Estacao> dados) {
                if (isDestroyed()) return;
                mostrarEstacao("");
            }

            @Override
            public void erro(String mensagem) {
                if (isDestroyed()) return;
                mostrarEstacao("⚠ " + mensagem + "\nDados podem estar desatualizados.\n");
            }
        });
    }

    private void mostrarEstacao(String aviso) {
        estacao = repositorio.buscarPorCodigo(codigo);
        if (estacao == null) {
            texto(R.id.textoNome, codigo);
            texto(R.id.textoSituacao, aviso + "Estação sem dados disponíveis.");
            return;
        }
        texto(R.id.textoNome, estacao.getNome());
        texto(R.id.textoSituacao, aviso + estacao.codigo + " - " + estacao.getRegiao()
                + "\n" + TextoEstacao.situacaoDosDados(estacao));
        texto(R.id.textoVariaveis, montarVariaveis(estacao));
        mostrarAlertas(null, "calculando...");

        repositorio.carregarChuva72h(codigo, new Repositorio.Retorno<Chuva72h>() {
            @Override
            public void sucesso(Chuva72h dados) {
                if (isDestroyed()) return;
                String texto = TextoEstacao.numero(dados.mm, "mm");
                if (dados.isIncompleto()) {
                    texto += " (parcial: " + dados.leituras + " de 72 horas com dado)";
                }
                mostrarAlertas(dados, texto);
            }

            @Override
            public void erro(String mensagem) {
                if (!isDestroyed()) mostrarAlertas(null, "indisponível");
            }
        });
    }

    private void mostrarAlertas(Chuva72h chuva72h, String texto72h) {
        Double mm72 = (chuva72h != null) ? chuva72h.mm : null;
        NivelAlerta chuva = estacao.getNivelChuva(mm72);
        TextView nivelChuva = findViewById(R.id.textoNivelChuva);
        nivelChuva.setText("Alerta por chuva: " + chuva.texto
                + (mm72 == null ? " (sem considerar 72h)" : ""));
        nivelChuva.setBackgroundColor(chuva.cor);

        texto(R.id.textoChuva, "Acumulado 24h: " + TextoEstacao.numero(estacao.getChuva24h(), "mm")
                + "\nAcumulado 48h: " + TextoEstacao.numero(estacao.getChuva48h(), "mm")
                + "\nAcumulado 72h (calculado): " + texto72h);

        NivelAlerta rio = estacao.getNivelRioAlerta();
        TextView nivelRio = findViewById(R.id.textoNivelRio);
        String situacao;
        if (!estacao.isLimiarAtivo()) situacao = "sem limiar cadastrado";
        else if (estacao.getStatusInundacao() == null) situacao = "sem leitura recente";
        else if (estacao.getStatusInundacao() == 3) situacao = "Inundação";
        else situacao = rio.texto;
        nivelRio.setText("Situação do rio (API): " + situacao);
        nivelRio.setBackgroundColor(rio.cor);
    }

    // HM-03: só mostra o que a estação realmente mandou
    private String montarVariaveis(Estacao e) {
        StringBuilder s = new StringBuilder();
        adicionar(s, "Nível do rio", e.getNivelRio(), "m");
        TagsDataResponse.Dados d = e.data;
        if (d != null) {
            if (d.chuva != null && d.chuva.acumulado != null && d.chuva.acumulado.h001 != null) {
                adicionar(s, "Chuva na última hora", d.chuva.acumulado.h001.value, "mm");
            }
            adicionar(s, "Temperatura", valor(d.temperatura, "atual"), "°C");
            adicionar(s, "Sensação térmica", valor(d.senstermica, "atual"), "°C");
            adicionar(s, "Umidade", valor(d.umidade, "atual"), "%");
            adicionar(s, "Pressão atmosférica", valor(d.pressaoatmos, "atual"), "hPa");
            adicionar(s, "Vento (média)", valor(d.vento, "velocidade_media"), "km/h");
            adicionar(s, "Vento (máxima)", valor(d.vento, "velocidade_maxima"), "km/h");
            adicionar(s, "Direção do vento (0 = norte)", valor(d.vento, "direcao"), "°");
            adicionar(s, "Radiação solar", valor(d.radiacaosolar, "atual"), "W/m²");
        }
        return s.length() == 0 ? "Nenhuma variável disponível agora." : s.toString().trim();
    }

    private void adicionar(StringBuilder s, String nome, Double valor, String unidade) {
        if (valor != null) {
            s.append(nome).append(": ").append(TextoEstacao.numero(valor, unidade)).append("\n");
        }
    }

    // lê objeto.campo.value sem quebrar se faltar alguma coisa ou não for número
    private Double valor(JsonObject objeto, String campo) {
        JsonElement e = TagsDataResponse.caminho(objeto, campo, "value");
        if (e == null || !e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber()) return null;
        return e.getAsDouble();
    }

    private void carregarHistorico(int periodo) {
        // se o usuário trocar o período rápido, a resposta antiga pode chegar
        // depois da nova. Esse número serve pra ignorar a antiga
        int meuPedido = ++pedidoAtual;
        texto(R.id.textoHistorico, getString(R.string.carregando));
        limparGraficos();

        repositorio.carregarHistorico(codigo, HORAS[periodo], INTERVALOS[periodo],
                new Repositorio.Retorno<List<HistoricoResponse.Item>>() {
                    @Override
                    public void sucesso(List<HistoricoResponse.Item> itens) {
                        if (isDestroyed() || meuPedido != pedidoAtual) return;
                        desenharGraficos(itens);
                    }

                    @Override
                    public void erro(String mensagem) {
                        if (isDestroyed() || meuPedido != pedidoAtual) return;
                        texto(R.id.textoHistorico, "⚠ " + mensagem);
                    }
                });
    }

    private void limparGraficos() {
        GraficoView chuva = findViewById(R.id.graficoChuva);
        GraficoView rio = findViewById(R.id.graficoRio);
        chuva.setDados(new ArrayList<>(), new ArrayList<>(), "mm", true);
        rio.setDados(new ArrayList<>(), new ArrayList<>(), "m", false);
    }

    private void desenharGraficos(List<HistoricoResponse.Item> itens) {
        if (itens.isEmpty()) {
            texto(R.id.textoHistorico, "Sem registros no período.");
            return;
        }
        List<Double> chuva = new ArrayList<>();
        List<Double> rio = new ArrayList<>();
        List<String> horarios = new ArrayList<>();
        for (HistoricoResponse.Item item : itens) {
            chuva.add(item.chuva_mm);
            rio.add(item.rio_nivel);
            Date data = Datas.lerDaApi(item.ts);
            horarios.add(Datas.curta(data));
        }
        ((GraficoView) findViewById(R.id.graficoChuva)).setDados(chuva, horarios, "mm", true);
        ((GraficoView) findViewById(R.id.graficoRio)).setDados(rio, horarios, "m", false);
        texto(R.id.textoHistorico, "Horário de Brasília. Toque no gráfico para ver cada medição.");
    }

    private void texto(int id, String conteudo) {
        ((TextView) findViewById(id)).setText(conteudo);
    }
}
