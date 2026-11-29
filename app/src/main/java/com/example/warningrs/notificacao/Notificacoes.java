package com.example.warningrs.notificacao;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationChannelCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.warningrs.MainActivity;
import com.example.warningrs.R;
import com.example.warningrs.ui.DetalheActivity;

// HM-07: criação das notificações locais
public class Notificacoes {

    public static final String CANAL = "alertas";

    // Android 8+ exige um "canal". Criar de novo não dá problema.
    // Também é chamado ao abrir o app, porque o push com o app fechado usa este canal.
    public static void criarCanal(Context context) {
        NotificationManagerCompat.from(context).createNotificationChannel(
                new NotificationChannelCompat.Builder(CANAL, NotificationManagerCompat.IMPORTANCE_HIGH)
                        .setName("Alertas das estações")
                        .build());
    }

    // devolve false se o usuário não deixou o app notificar.
    // codigoEstacao pode ser null (aí o toque abre a tela inicial)
    public static boolean mostrar(Context context, int id, String titulo, String texto,
                                  String codigoEstacao) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                "android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        NotificationManagerCompat gerenciador = NotificationManagerCompat.from(context);
        if (!gerenciador.areNotificationsEnabled()) return false;

        criarCanal(context);

        Intent intent = new Intent(context,
                codigoEstacao == null ? MainActivity.class : DetalheActivity.class);
        if (codigoEstacao != null) intent.putExtra(DetalheActivity.EXTRA_CODIGO, codigoEstacao);
        // o requestCode (id) diferente evita que uma notificação troque o extra da outra
        PendingIntent aoTocar = PendingIntent.getActivity(context, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CANAL)
                .setSmallIcon(R.drawable.ic_notificacao)
                .setContentTitle(titulo)
                .setContentText(texto)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(texto))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(aoTocar)
                .setAutoCancel(true);

        gerenciador.notify(id, builder.build());
        return true;
    }
}
