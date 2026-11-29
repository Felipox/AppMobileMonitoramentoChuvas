package com.example.warningrs.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.warningrs.R;
import com.example.warningrs.api.Repositorio;
import com.example.warningrs.model.TagsDataResponse.Estacao;
import com.example.warningrs.util.Datas;
import com.example.warningrs.util.Favoritos;
import com.example.warningrs.util.FiltroEstacoes;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.TreeSet;

// HM-02 (lista) e HM-05 (busca, filtros e favoritas)
public class ListaActivity extends BaseActivity {

    private final EstacaoAdapter adapter = new EstacaoAdapter();
    private final List<String> regioes = new ArrayList<>();
    private List<Estacao> todas = new ArrayList<>();
    private String aviso = ""; // mensagem de erro, se tiver

    private EditText campoBusca;
    private Spinner spinnerRegiao, spinnerTipo;
    private CheckBox soFavoritas;
    private TextView textoStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        montarTela(R.layout.activity_lista);

        campoBusca = findViewById(R.id.campoBusca);
        spinnerRegiao = findViewById(R.id.spinnerRegiao);
        spinnerTipo = findViewById(R.id.spinnerTipo);
        soFavoritas = findViewById(R.id.checkFavoritas);
        textoStatus = findViewById(R.id.textoStatus);

        RecyclerView lista = findViewById(R.id.listaEstacoes);
        lista.setLayoutManager(new LinearLayoutManager(this));
        lista.setAdapter(adapter);

        // a ordem dos itens tem que bater com as constantes TIPO_ do FiltroEstacoes
        preencher(spinnerTipo, new String[]{"Todos os tipos", "Fluviométricas", "Meteorológicas"});

        campoBusca.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                aplicarFiltros();
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        AdapterView.OnItemSelectedListener aoEscolher = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                aplicarFiltros();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        };
        spinnerRegiao.setOnItemSelectedListener(aoEscolher);
        spinnerTipo.setOnItemSelectedListener(aoEscolher);
        soFavoritas.setOnCheckedChangeListener((botao, marcado) -> aplicarFiltros());

        carregar();
    }

    @Override
    protected void onResume() {
        super.onResume();
        aplicarFiltros(); // pra atualizar as estrelas
    }

    private void preencher(Spinner spinner, String[] opcoes) {
        ArrayAdapter<String> a = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, opcoes);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(a);
    }

    private void carregar() {
        textoStatus.setText(R.string.carregando);
        Repositorio repositorio = Repositorio.get(this);
        repositorio.carregarEstacoes(false, new Repositorio.Retorno<List<Estacao>>() {
            @Override
            public void sucesso(List<Estacao> dados) {
                if (isDestroyed()) return;
                todas = dados;
                aviso = "";
                montarRegioes();
                aplicarFiltros();
            }

            @Override
            public void erro(String mensagem) {
                if (isDestroyed()) return;
                todas = repositorio.getEstacoesEmCache();
                aviso = "⚠ " + mensagem;
                if (!todas.isEmpty()) {
                    aviso += "\nDados consultados em "
                            + Datas.paraTela(new Date(repositorio.getBaixadoEm()));
                }
                montarRegioes();
                aplicarFiltros();
            }
        });
    }

    // as regiões saem dos próprios dados (assim não precisa escrever na mão)
    private void montarRegioes() {
        TreeSet<String> unicas = new TreeSet<>(); // TreeSet = sem repetir e em ordem
        for (Estacao e : todas) {
            if (!e.getRegiao().isEmpty()) unicas.add(e.getRegiao());
        }
        regioes.clear();
        regioes.add("Todas as regiões");
        regioes.addAll(unicas);
        preencher(spinnerRegiao, regioes.toArray(new String[0]));
    }

    private void aplicarFiltros() {
        int posicao = spinnerRegiao.getSelectedItemPosition();
        // posição 0 é o "Todas"
        String regiao = (posicao > 0 && posicao < regioes.size()) ? regioes.get(posicao) : null;

        List<Estacao> filtradas = FiltroEstacoes.filtrar(todas,
                campoBusca.getText().toString(), regiao,
                spinnerTipo.getSelectedItemPosition(),
                soFavoritas.isChecked() ? Favoritos.listar(this) : null);

        adapter.atualizar(filtradas);
        String contagem = filtradas.size() + " estação(ões)";
        if (!aviso.isEmpty()) textoStatus.setText(aviso + "\n" + contagem);
        else if (!todas.isEmpty()) textoStatus.setText(contagem);
    }
}
