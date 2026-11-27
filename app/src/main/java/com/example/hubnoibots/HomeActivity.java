package com.example.hubnoibots;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class HomeActivity extends AppCompatActivity {

    public static final String EXTRA_USUARIO_ID = "usuario_id";
    public static final String EXTRA_USUARIO_EMAIL = "usuario_email";

    private long usuarioId = -1;

    private final ActivityResultLauncher<String> permissaoNotificacao =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    permitido -> {
                        if (permitido) {
                            testarEConfigurarLembretes();
                        } else {
                            Toast.makeText(
                                    this,
                                    "As tarefas continuam salvas, mas os avisos estão desativados.",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.home_activity);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.telaHome),
                (view, insets) -> {
                    Insets barras = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    view.setPadding(
                            barras.left,
                            barras.top,
                            barras.right,
                            barras.bottom
                    );

                    return insets;
                }
        );

        usuarioId = getIntent().getLongExtra(
                EXTRA_USUARIO_ID,
                -1
        );

        String email = getIntent().getStringExtra(
                EXTRA_USUARIO_EMAIL
        );

        if (usuarioId <= 0 || email == null) {
            sair();
            return;
        }

        TextView txtUsuario = findViewById(R.id.txtUsuario);

        Button btnNovaTarefa = findViewById(R.id.btnNovaTarefa);
        Button btnVerCalendario = findViewById(R.id.btnVerCalendario);
        Button btnAtivarLembretes = findViewById(R.id.btnAtivarLembretes);
        Button btnSair = findViewById(R.id.btnSair);

        txtUsuario.setText(
                getString(R.string.sessao_usuario, email)
        );

        NotificacaoHelper.criarCanal(this);

        btnNovaTarefa.setOnClickListener(view -> {
            Intent intent = new Intent(
                    HomeActivity.this,
                    CadastroTarefaActivity.class
            );

            intent.putExtra(
                    CadastroTarefaActivity.EXTRA_USUARIO_ID,
                    usuarioId
            );

            startActivity(intent);
        });

        btnVerCalendario.setOnClickListener(view -> {
            Intent intent = new Intent(
                    HomeActivity.this,
                    CalendarioActivity.class
            );

            intent.putExtra(
                    CalendarioActivity.EXTRA_USUARIO_ID,
                    usuarioId
            );

            startActivity(intent);
        });

        btnAtivarLembretes.setOnClickListener(view -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {

                permissaoNotificacao.launch(
                        Manifest.permission.POST_NOTIFICATIONS
                );

            } else {
                testarEConfigurarLembretes();
            }
        });

        btnSair.setOnClickListener(view -> sair());
    }

    private void testarEConfigurarLembretes() {
        if (!NotificacaoHelper.podeNotificar(this)) {
            new AlertDialog.Builder(this)
                    .setTitle("Notificações desativadas")
                    .setMessage(
                            "Ative as notificações e o canal Lembretes de tarefas nas configurações do aplicativo."
                    )
                    .setPositiveButton(
                            "Abrir configurações",
                            (dialog, which) -> {
                                Intent intent = new Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse(
                                                "package:" + getPackageName()
                                        )
                                );

                                startActivity(intent);
                            }
                    )
                    .setNegativeButton("Agora não", null)
                    .show();

            return;
        }

        NotificacaoHelper.testar(this);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && !LembreteAgendador.podeUsarHorarioExato(this)) {

            new AlertDialog.Builder(this)
                    .setTitle("Permitir horário exato?")
                    .setMessage(
                            "Para receber o lembrete no horário marcado, autorize Alarmes e lembretes. Sem isso, o Android pode atrasar o aviso."
                    )
                    .setPositiveButton(
                            "Configurar",
                            (dialog, which) -> {
                                Intent intent = new Intent(
                                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                        Uri.parse(
                                                "package:" + getPackageName()
                                        )
                                );

                                startActivity(intent);
                            }
                    )
                    .setNegativeButton("Usar aproximado", null)
                    .show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (usuarioId <= 0 || isFinishing()) {
            return;
        }

        Context appContext = getApplicationContext();
        AppDataBase.EXECUTOR.execute(() -> {
            try {
                LembreteAgendador.restaurar(appContext);

            } catch (Exception erro) {
                Log.e(
                        "Hubnoibots",
                        "Erro ao restaurar lembretes",
                        erro
                );
            }
        });
    }

    private void sair() {
        usuarioId = -1;

        Intent intent = new Intent(
                HomeActivity.this,
                MainActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}