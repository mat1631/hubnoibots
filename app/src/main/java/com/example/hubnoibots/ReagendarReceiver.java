package com.example.hubnoibots;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class ReagendarReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String acao = intent.getAction();

        if (!Intent.ACTION_BOOT_COMPLETED.equals(acao)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(acao)) {
            return;
        }

        PendingResult resultado = goAsync();
        Context appContext = context.getApplicationContext();

        new Thread(() -> {
            try {
                LembreteAgendador.restaurar(appContext);

            } catch (Exception erro) {
                Log.e(
                        "Hubnoibots",
                        "Erro ao restaurar lembretes",
                        erro
                );

            } finally {
                resultado.finish();
            }
        }).start();
    }
}