package com.example.warningrs;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.warningrs.api.Repositorio;
import com.example.warningrs.model.Chuva72h;
import com.example.warningrs.model.NivelAlerta;
import com.example.warningrs.model.TagsDataResponse.Estacao;
import com.example.warningrs.notificacao.AlertasWorker;
import com.example.warningrs.notificacao.Notificacoes;
import com.example.warningrs.notificacao.Push;
import com.example.warningrs.ui.BaseActivity;
import com.example.warningrs.ui.EstacaoAdapter;
import com.example.warningrs.ui.ListaActivity;
import com.example.warningrs.ui.MapaActivity;
import com.example.warningrs.ui.SobreActivity;
import com.example.warningrs.ui.TextoEstacao;
import com.example.warningrs.util.Datas;
import com.example.warningrs.util.Favoritos;
import com.example.warningrs.util.FiltroEstacoes;

import java.util.Date;
import java.util.List;
import java.util.Set;

// HM-01: tela inicial com o resumo das estações acompanhadas (favoritas)
public class MainActivity extends BaseActivity {

    private final EstacaoAdapter adapter = new EstacaoAdapter();
    private Repositorio repositorio;
    private TextView textoStatus, textoResumo, textoVazio;
    private SwitchCompat chaveNotificacoes;

    private static final String PERMISSAO_NOTIFICACAO = "android.permission.POST_NOTIFICATIONS";

    // no Android 13+ precisa pedir permissão pra notificar.
    // O launcher tem que ser criado junto com a Activity (não dá pra criar no clique)
    private final ActivityResultLauncher<String> pedirPermissao =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), aceitou -> {
                if (!aceitou) {
                    Toast.makeText(this, R.string.permissao_negada, Toast.LENGTH_LONG).show();
                    chaveNotificacoes.setChecked(false);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        montarTela(R.layout.activity_main);

        repositorio = Repositorio.get(this);
        textoStatus = findViewById(R.id.textoStatus);
        textoResumo = findViewById(R.id.textoResumoGeral);
        textoVazio = findViewById(R.id.textoVazio);

        RecyclerView lista = findViewById(R.id.listaFavoritas);
        lista.setLayoutManager(new LinearLayoutManager(this));
        lista.setAdapter(adapter);

        findViewById(R.id.botaoEstacoes).setOnClickListener(v -> abrir(ListaActivity.class));
        findViewById(R.id.botaoMapa).setOnClickListener(v -> abrir(MapaActivity.class));
        findViewById(R.id.botaoSobre).setOnClickListener(v -> abrir(SobreActivity.class));
        Button atualizar = findViewById(R.id.botaoAtualizar);
        atualizar.setOnClickListener(v -> carregar(true));

        configurarNotificacoes();
    }

    // onResume roda também quando volta de outra tela (os favoritos podem ter mudado)
    @Override
    protected void onResume() {
        super.onResume();
        carregar(false);
    }

    private void abrir(Class<?> tela) {
        startActivity(new Intent(this, tela));
    }

    private void configurarNotificacoes() {
        Notificacoes.criarCanal(this);
        Push.sincronizar(this);
        TextView textoPush = findViewById(R.id.textoPush);
        textoPush.setText(Push.disponivel(this) ? R.string.push_configurado : R.string.push_nao_configurado);

        chaveNotificacoes = findViewById(R.id.chaveNotificacoes);
        chaveNotificacoes.setChecked(AlertasWorker.estaLigado(this));
        chaveNotificacoes.setOnCheckedChangeListener((botao, ligado) -> {
            AlertasWorker.ligar(this, ligado);
            Push.ligar(this, ligado);
            if (ligado) garantirPermissao();
        });

        findViewById(R.id.botaoTeste).setOnClickListener(v -> {
            if (!garantirPermissao()) return;
            boolean enviou = Notificacoes.mostrar(this, 1, getString(R.string.teste_titulo),
                    getString(R.string.teste_texto), null);
            if (!enviou) {
                Toast.makeText(this, R.string.permissao_negada, Toast.LENGTH_LONG).show();
            }
        });
    }

    // true = já pode notificar
    private boolean garantirPermissao() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                PERMISSAO_NOTIFICACAO) != PackageManager.PERMISSION_GRANTED) {
            pedirPermissao.launch(PERMISSAO_NOTIFICACAO);
            return false;
        }
        return true;
    }

    private void carregar(boolean forcar) {
        textoStatus.setText(R.string.carregando);
        repositorio.carregarEstacoes(forcar, new Repositorio.Retorno<List<Estacao>>() {
            @Override
            public void sucesso(List<Estacao> estacoes) {
                if (isDestroyed()) return;
                textoStatus.setText("Consultado em " + Datas.paraTela(new Date(repositorio.getBaixadoEm())));
                mostrar(estacoes);
                buscarChuva72h(estacoes);
            }

            @Override
            public void erro(String mensagem) {
                if (isDestroyed()) return;
                // HM-09: se já tinha dado, continua mostrando, mas avisando
                List<Estacao> antigas = repositorio.getEstacoesEmCache();
                String aviso = "⚠ " + mensagem;
                if (!antigas.isEmpty()) {
                    aviso += "\nMostrando dados consultados em "
                            + Datas.paraTela(new Date(repositorio.getBaixadoEm()));
                }
                textoStatus.setText(aviso);
                mostrar(antigas);
            }
        });
    }

    // o mm72 precisa de uma consulta por estação, então só busco das favoritas
    private void buscarChuva72h(List<Estacao> estacoes) {
        Set<String> favoritas = Favoritos.listar(this);
        for (Estacao e : estacoes) {
            if (!favoritas.contains(e.codigo)) continue;
            repositorio.carregarChuva72h(e.codigo, new Repositorio.Retorno<Chuva72h>() {
                @Override
                public void sucesso(Chuva72h dados) {
                    if (!isDestroyed()) mostrar(estacoes);
                }

                @Override
                public void erro(String mensagem) {
                    // sem problema: o card já mostra "(sem 72h)"
                }
            });
        }
    }

    private void mostrar(List<Estacao> todas) {
        Set<String> favoritas = Favoritos.listar(this);
        List<Estacao> acompanhadas = FiltroEstacoes.filtrar(todas, "", null,
                FiltroEstacoes.TIPO_TODOS, favoritas);
        adapter.atualizar(acompanhadas);

        // conta quantas estações tem em cada nível
        int[] contagem = new int[NivelAlerta.values().length];
        for (Estacao e : acompanhadas) {
            Chuva72h chuva72h = repositorio.getChuva72hEmCache(e.codigo);
            contagem[TextoEstacao.estadoGeral(e, chuva72h).ordinal()]++;
        }

        StringBuilder resumo = new StringBuilder("Estações acompanhadas: " + acompanhadas.size());
        for (NivelAlerta nivel : NivelAlerta.values()) {
            resumo.append("\n• ").append(nivel.texto).append(": ").append(contagem[nivel.ordinal()]);
        }
        textoResumo.setText(resumo.toString());
        textoVazio.setVisibility(favoritas.isEmpty() ? TextView.VISIBLE : TextView.GONE);
    }
}
