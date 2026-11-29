package com.example.warningrs.notificacao;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.warningrs.api.Repositorio;
import com.example.warningrs.model.Chuva72h;
import com.example.warningrs.model.NivelAlerta;
import com.example.warningrs.model.TagsDataResponse.Estacao;
import com.example.warningrs.ui.TextoEstacao;
import com.example.warningrs.util.Datas;
import com.example.warningrs.util.Favoritos;

import java.io.IOException;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Verifica as favoritas de tempos em tempos e notifica se o nível SUBIR.
 *
 * Limitação: isso NÃO é push. Não existe serviço de disparo disponível, então
 * o próprio celular pergunta pra API. O mínimo do Android é 15 em 15 minutos,
 * e ele pode atrasar pra economizar bateria.
 */
public class AlertasWorker extends Worker {

    private static final String NOME_TRABALHO = "verificar_alertas";
    private static final String ARQUIVO = "alertas";
    private static final String CHAVE_LIGADO = "ligado";

    public AlertasWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE);
    }

    public static boolean estaLigado(Context context) {
        return prefs(context).getBoolean(CHAVE_LIGADO, false);
    }

    public static void ligar(Context context, boolean ligado) {
        prefs(context).edit().putBoolean(CHAVE_LIGADO, ligado).apply();
        WorkManager manager = WorkManager.getInstance(context);
        if (!ligado) {
            manager.cancelUniqueWork(NOME_TRABALHO);
            return;
        }
        Constraints comInternet = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
        PeriodicWorkRequest pedido =
                new PeriodicWorkRequest.Builder(AlertasWorker.class, 15, TimeUnit.MINUTES)
                        .setConstraints(comInternet)
                        .build();
        // "unique" pra não agendar duas vezes
        manager.enqueueUniquePeriodicWork(NOME_TRABALHO, ExistingPeriodicWorkPolicy.KEEP, pedido);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        Set<String> favoritas = Favoritos.listar(context);
        if (favoritas.isEmpty()) return Result.success();

        Repositorio repositorio = Repositorio.get(context);
        List<Estacao> estacoes;
        try {
            estacoes = repositorio.carregarEstacoesAgora();
        } catch (IOException | RuntimeException e) {
            return Result.retry(); // sem internet ou API fora: tenta mais tarde
        }

        for (Estacao estacao : estacoes) {
            if (favoritas.contains(estacao.codigo)) verificar(context, repositorio, estacao);
        }
        return Result.success();
    }

    private void verificar(Context context, Repositorio repositorio, Estacao e) {
        // não alerto com dado velho ou estação em manutenção
        if (e.isEmManutencao() || Datas.estaAtrasada(Datas.lerDaApi(e.timestamp), new Date())) {
            return;
        }

        Chuva72h chuva72h = null;
        try {
            chuva72h = repositorio.carregarChuva72hAgora(e.codigo);
        } catch (IOException | RuntimeException erro) {
            // segue só com 24h e 48h
        }

        NivelAlerta atual = TextoEstacao.estadoGeral(e, chuva72h);
        if (atual == NivelAlerta.SEM_DADOS) return;

        String chave = "nivel_" + e.codigo;
        int anterior = prefs(context).getInt(chave, NivelAlerta.NORMAL.ordinal());

        if (RegraAlerta.deveNotificar(anterior, atual)) {
            boolean enviou = Notificacoes.mostrar(context, e.codigo.hashCode(),
                    atual.texto + ": " + e.getNome(),
                    TextoEstacao.resumo(e, chuva72h)
                            + "\nAlerta indicativo. Siga os comunicados da Defesa Civil.",
                    e.codigo);
            if (enviou) prefs(context).edit().putInt(chave, atual.ordinal()).apply();
        } else if (chuva72h != null) {
            // só baixo o nível salvo quando o cálculo está completo,
            // senão a mesma notificação poderia repetir
            prefs(context).edit().putInt(chave, atual.ordinal()).apply();
        }
    }
}
