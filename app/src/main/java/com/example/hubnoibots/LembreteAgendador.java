package com.example.hubnoibots;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import java.util.List;

public final class LembreteAgendador {

    public static final String ACAO_LEMBRETE =
            "com.example.hubnoibots.LEMBRETE_TAREFA";

    public static final String EXTRA_TAREFA_ID = "tarefa_id";
    public static final String EXTRA_HORARIO = "horario_agendado";

    private LembreteAgendador() {
    }

    public static boolean podeUsarHorarioExato(Context context) {
        AlarmManager alarmes =
                (AlarmManager) context.getSystemService(
                        Context.ALARM_SERVICE
                );

        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || alarmes.canScheduleExactAlarms();
    }

    public static void agendar(Context context, Tarefa tarefa) {
        if (tarefa.concluida
                || tarefa.dataHora <= System.currentTimeMillis()) {
            cancelar(context, tarefa.id);
            return;
        }

        Intent intent = new Intent(context, LembreteReceiver.class);
        intent.setAction(ACAO_LEMBRETE);
        intent.setData(
                Uri.parse("hubnoibots://lembrete/" + tarefa.id)
        );

        intent.putExtra(EXTRA_TAREFA_ID, tarefa.id);
        intent.putExtra(EXTRA_HORARIO, tarefa.dataHora);

        PendingIntent pendente = PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmes =
                (AlarmManager) context.getSystemService(
                        Context.ALARM_SERVICE
                );

        if (podeUsarHorarioExato(context)) {
            try {
                alarmes.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        tarefa.dataHora,
                        pendente
                );

                return;

            } catch (SecurityException erro) {
                Log.w(
                        "Hubnoibots",
                        "Horário exato indisponível; usando aproximado",
                        erro
                );
            }
        }

        alarmes.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                tarefa.dataHora,
                pendente
        );
    }
    public static void restaurar(Context context) {
        List<Tarefa> tarefas = AppDataBase.getInstance(context)
                .tarefaDao()
                .listarTodasFuturas(System.currentTimeMillis());

        for (Tarefa tarefa : tarefas) {
            try {
                agendar(context, tarefa);
            } catch (Exception erro) {
                Log.e(
                        "Hubnoibots",
                        "Erro ao restaurar lembrete " + tarefa.id,
                        erro
                );
            }
        }
    }
    public static void cancelar(Context context, long tarefaId) {
        Intent intent = new Intent(context, LembreteReceiver.class);

        intent.setAction(ACAO_LEMBRETE);
        intent.setData(
                Uri.parse("hubnoibots://lembrete/" + tarefaId)
        );

        PendingIntent pendente = PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_NO_CREATE
                        | PendingIntent.FLAG_IMMUTABLE
        );

        if (pendente != null) {
            AlarmManager alarmes =
                    (AlarmManager) context.getSystemService(
                            Context.ALARM_SERVICE
                    );

            alarmes.cancel(pendente);
            pendente.cancel();
        }

        androidx.core.app.NotificationManagerCompat.from(context)
                .cancel("tarefa_" + tarefaId, 0);
    }
}