package com.example.hubnoibots;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class NotificacaoHelper {

    public static final String CANAL_ID = "lembretes_tarefas";

    private NotificacaoHelper() {
    }

    public static void criarCanal(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel canal = new NotificationChannel(
                    CANAL_ID,
                    context.getString(R.string.canal_lembretes),
                    NotificationManager.IMPORTANCE_HIGH
            );

            canal.setDescription(
                    context.getString(R.string.descricao_canal_lembretes)
            );

            NotificationManager manager =
                    context.getSystemService(NotificationManager.class);

            manager.createNotificationChannel(canal);
        }
    }

    public static boolean podeNotificar(Context context) {
        criarCanal(context);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED) {

            return false;
        }

        if (!NotificationManagerCompat.from(context)
                .areNotificationsEnabled()) {
            return false;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager =
                    context.getSystemService(NotificationManager.class);

            NotificationChannel canal =
                    manager.getNotificationChannel(CANAL_ID);

            return canal != null
                    && canal.getImportance()
                    != NotificationManager.IMPORTANCE_NONE;
        }

        return true;
    }

    public static void mostrarTarefa(Context context, Tarefa tarefa) {
        String horario = new SimpleDateFormat(
                "dd/MM/yyyy 'às' HH:mm",
                new Locale("pt", "BR")
        ).format(new Date(tarefa.dataHora));

        String texto = context.getString(
                R.string.texto_notificacao_tarefa,
                tarefa.titulo,
                horario
        );

        publicar(
                context,
                "tarefa_" + tarefa.id,
                context.getString(R.string.titulo_notificacao_tarefa),
                texto
        );
    }

    public static void testar(Context context) {
        publicar(
                context,
                "teste",
                context.getString(R.string.titulo_teste_notificacao),
                context.getString(R.string.texto_teste_notificacao)
        );
    }

    private static void publicar(
            Context context,
            String identificador,
            String titulo,
            String texto
    ) {
        if (!podeNotificar(context)) {
            return;
        }
        Intent abrirApp = new Intent(context, MainActivity.class);

        abrirApp.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        PendingIntent toque = PendingIntent.getActivity(
                context,
                0,
                abrirApp,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder notificacao =
                new NotificationCompat.Builder(context, CANAL_ID)
                        .setSmallIcon(R.drawable.ic_notificacao)
                        .setContentTitle(titulo)
                        .setContentText(texto)
                        .setStyle(
                                new NotificationCompat.BigTextStyle()
                                        .bigText(texto)
                        )
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                        .setContentIntent(toque)
                        .setAutoCancel(true);

        try {
            NotificationManagerCompat.from(context).notify(
                    identificador,
                    0,
                    notificacao.build()
            );
        } catch (SecurityException erro) {
            android.util.Log.w(
                    "Hubnoibots",
                    "Notificação não autorizada",
                    erro
            );
        }
    }
}