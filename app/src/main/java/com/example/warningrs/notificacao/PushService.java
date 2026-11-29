package com.example.warningrs.notificacao;

import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

/**
 * HM-07: recebe as mensagens do serviço de disparo (Firebase) e mostra
 * como notificação local, pelo mesmo código das outras notificações.
 *
 * Formato esperado da mensagem (tudo opcional):
 *  - notificação: título e texto
 *  - dados: "titulo", "texto" e "codigo" (código da estação, abre os detalhes ao tocar)
 *
 * Obs.: com o app fechado, se a mensagem tiver a parte "notificação", quem mostra
 * é o próprio Android (no canal "alertas"), e este método não é chamado.
 */
public class PushService extends FirebaseMessagingService {

    @Override
    public void onMessageReceived(@NonNull RemoteMessage mensagem) {
        // usuário desligou as notificações no app
        if (!AlertasWorker.estaLigado(this)) return;

        Map<String, String> dados = mensagem.getData();
        RemoteMessage.Notification n = mensagem.getNotification();

        String titulo = primeiro(n != null ? n.getTitle() : null, dados.get("titulo"),
                "Aviso das estações");
        String texto = primeiro(n != null ? n.getBody() : null, dados.get("texto"), "");
        String codigo = dados.get("codigo");

        texto += (texto.isEmpty() ? "" : "\n") + "Alerta indicativo. Siga os comunicados da Defesa Civil.";
        int id = (codigo != null) ? codigo.hashCode() : (int) System.currentTimeMillis();
        Notificacoes.mostrar(this, id, titulo, texto, codigo);
    }

    @Override
    public void onNewToken(@NonNull String token) {
        // token novo: refaz as inscrições nos tópicos
        Log.d(Push.TAG, "token novo: " + token);
        Push.sincronizar(this);
    }

    private static String primeiro(String a, String b, String padrao) {
        if (a != null && !a.isEmpty()) return a;
        if (b != null && !b.isEmpty()) return b;
        return padrao;
    }
}
