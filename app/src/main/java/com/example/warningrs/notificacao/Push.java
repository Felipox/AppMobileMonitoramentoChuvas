package com.example.warningrs.notificacao;

import android.content.Context;
import android.util.Log;

import com.example.warningrs.util.Favoritos;
import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;

/**
 * HM-07: ligação com o serviço externo de disparo (Firebase Cloud Messaging).
 *
 * Cada aparelho se inscreve em "tópicos":
 *  - "todos": recebe qualquer aviso geral (usado na notificação de teste);
 *  - "estacao_CODIGO": um por estação favorita.
 * Quem dispara (o console do Firebase, ou um backend no futuro) manda a
 * mensagem para o tópico, e só os aparelhos inscritos recebem.
 *
 * Se o projeto não tiver o google-services.json, o Firebase não é iniciado
 * e tudo aqui vira "não faz nada" (o app continua funcionando sem push).
 */
public class Push {

    public static final String TAG = "WarningRS-Push";
    public static final String TOPICO_GERAL = "todos";

    public static boolean disponivel(Context context) {
        return !FirebaseApp.getApps(context).isEmpty();
    }

    // O Firebase só aceita letras, números e - _ . ~ % no nome do tópico
    public static String topico(String codigoEstacao) {
        return "estacao_" + codigoEstacao.replaceAll("[^a-zA-Z0-9\\-_.~%]", "_");
    }

    /** Chamado quando o usuário liga/desliga a chave de notificações. */
    public static void ligar(Context context, boolean ligado) {
        if (!disponivel(context)) return;
        FirebaseMessaging fm = FirebaseMessaging.getInstance();
        fm.setAutoInitEnabled(ligado);
        inscrever(fm, TOPICO_GERAL, ligado);
        for (String codigo : Favoritos.listar(context)) {
            inscrever(fm, topico(codigo), ligado);
        }
        if (ligado) mostrarTokenNoLog(fm);
    }

    /** Chamado quando uma estação entra ou sai das favoritas. */
    public static void favoritaMudou(Context context, String codigo, boolean favorita) {
        if (!disponivel(context)) return;
        // estação desmarcada sempre sai do tópico; marcada só entra se as notificações estão ligadas
        boolean inscrever = favorita && AlertasWorker.estaLigado(context);
        inscrever(FirebaseMessaging.getInstance(), topico(codigo), inscrever);
    }

    /** Refaz as inscrições ao abrir o app (garante que ficou tudo certo). */
    public static void sincronizar(Context context) {
        ligar(context, AlertasWorker.estaLigado(context));
    }

    private static void inscrever(FirebaseMessaging fm, String topico, boolean entrar) {
        (entrar ? fm.subscribeToTopic(topico) : fm.unsubscribeFromTopic(topico))
                .addOnCompleteListener(t -> Log.d(TAG, (entrar ? "inscrito em " : "saiu de ")
                        + topico + (t.isSuccessful() ? "" : " (falhou, tenta de novo depois)")));
    }

    // O token identifica este aparelho. Serve pra mandar um teste direto
    // pra ele pelo console do Firebase (aparece no Logcat com a tag WarningRS-Push)
    private static void mostrarTokenNoLog(FirebaseMessaging fm) {
        fm.getToken().addOnSuccessListener(token -> Log.d(TAG, "token do aparelho: " + token));
    }
}
