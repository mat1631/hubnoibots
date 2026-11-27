package com.example.hubnoibots;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class LembreteReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!LembreteAgendador.ACAO_LEMBRETE.equals(
                intent.getAction()
        )) {
            return;
        }

        long tarefaId = intent.getLongExtra(
                LembreteAgendador.EXTRA_TAREFA_ID,
                -1
        );

        long horarioAgendado = intent.getLongExtra(
                LembreteAgendador.EXTRA_HORARIO,
                -1
        );

        if (tarefaId <= 0 || horarioAgendado <= 0) {
            return;
        }

        PendingResult resultado = goAsync();
        Context appContext = context.getApplicationContext();

        new Thread(() -> {
            try {
                Tarefa tarefa = AppDataBase.getInstance(appContext)
                        .tarefaDao()
                        .buscarPorId(tarefaId);

                if (tarefa == null || tarefa.concluida) {
                    return;
                }

                if (tarefa.dataHora != horarioAgendado) {
                    return;
                }

                if (System.currentTimeMillis() < horarioAgendado) {
                    return;
                }

                NotificacaoHelper.mostrarTarefa(appContext, tarefa);

            } catch (Exception erro) {
                Log.e(
                        "Hubnoibots",
                        "Erro ao mostrar lembrete",
                        erro
                );

            } finally {
                resultado.finish();
            }
        }).start();
    }
}