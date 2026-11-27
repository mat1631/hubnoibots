package com.example.hubnoibots;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class CadastroTarefaActivity extends AppCompatActivity {

    public static final String EXTRA_USUARIO_ID = "usuario_id";

    private final Calendar calendario = Calendar.getInstance();

    private EditText edtTitulo;
    private EditText edtDescricao;

    private Button btnData;
    private Button btnHorario;
    private Button btnSalvar;

    private long usuarioId = -1;
    private boolean salvando = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_cadastro_tarefa);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.telaCadastroTarefa),
                (view, insets) -> {
                    Insets barras = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                                    | WindowInsetsCompat.Type.ime()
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

        if (usuarioId <= 0) {
            Toast.makeText(
                    this,
                    R.string.erro_sessao_tarefa,
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        edtTitulo = findViewById(R.id.edtTitulo);
        edtDescricao = findViewById(R.id.edtDescricao);

        btnData = findViewById(R.id.btnData);
        btnHorario = findViewById(R.id.btnHorario);
        btnSalvar = findViewById(R.id.btnSalvar);

        Button btnCancelar = findViewById(R.id.btnCancelar);

        if (savedInstanceState != null
                && savedInstanceState.containsKey("data_hora")) {

            calendario.setTimeInMillis(
                    savedInstanceState.getLong("data_hora")
            );

        } else {
            calendario.add(Calendar.HOUR_OF_DAY, 1);
        }

        calendario.set(Calendar.SECOND, 0);
        calendario.set(Calendar.MILLISECOND, 0);

        atualizarDataHora();

        btnData.setOnClickListener(view -> escolherData());
        btnHorario.setOnClickListener(view -> escolherHorario());
        btnSalvar.setOnClickListener(view -> salvar());

        btnCancelar.setOnClickListener(view -> {
            if (!salvando) {
                finish();
            }
        });
    }

    private void atualizarDataHora() {
        Locale locale = new Locale("pt", "BR");

        SimpleDateFormat formatoData =
                new SimpleDateFormat("dd/MM/yyyy", locale);

        SimpleDateFormat formatoHora =
                new SimpleDateFormat("HH:mm", locale);

        btnData.setText(
                formatoData.format(calendario.getTime())
        );

        btnHorario.setText(
                formatoHora.format(calendario.getTime())
        );
    }

    private void escolherData() {
        new DatePickerDialog(
                this,
                (view, ano, mes, dia) -> {
                    calendario.set(Calendar.DAY_OF_MONTH, 1);
                    calendario.set(Calendar.YEAR, ano);
                    calendario.set(Calendar.MONTH, mes);
                    calendario.set(Calendar.DAY_OF_MONTH, dia);

                    atualizarDataHora();
                },
                calendario.get(Calendar.YEAR),
                calendario.get(Calendar.MONTH),
                calendario.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void escolherHorario() {
        new TimePickerDialog(
                this,
                (view, hora, minuto) -> {
                    calendario.set(Calendar.HOUR_OF_DAY, hora);
                    calendario.set(Calendar.MINUTE, minuto);
                    calendario.set(Calendar.SECOND, 0);
                    calendario.set(Calendar.MILLISECOND, 0);

                    atualizarDataHora();
                },
                calendario.get(Calendar.HOUR_OF_DAY),
                calendario.get(Calendar.MINUTE),
                true
        ).show();
    }

    private void salvar() {
        if (salvando) {
            return;
        }

        String titulo = edtTitulo.getText().toString().trim();
        String descricao = edtDescricao.getText().toString().trim();

        if (titulo.isEmpty()) {
            edtTitulo.setError(getString(R.string.erro_titulo));
            edtTitulo.requestFocus();
            return;
        }

        Tarefa tarefa = new Tarefa();
        tarefa.usuarioId = usuarioId;
        tarefa.titulo = titulo;
        tarefa.descricao = descricao;
        tarefa.dataHora = calendario.getTimeInMillis();

        salvando = true;
        btnSalvar.setEnabled(false);

        Context appContext = getApplicationContext();
        AppDataBase banco = AppDataBase.getInstance(appContext);

        AppDataBase.EXECUTOR.execute(() -> {
            try {
                tarefa.id = banco.tarefaDao().inserir(tarefa);

            } catch (Exception erro) {
                Log.e(
                        "Hubnoibots",
                        "Erro ao salvar tarefa",
                        erro
                );

                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    salvando = false;
                    btnSalvar.setEnabled(true);

                    Toast.makeText(
                            this,
                            R.string.erro_salvar_tarefa,
                            Toast.LENGTH_LONG
                    ).show();
                });

                return;
            }

            String mensagem;

            if (tarefa.dataHora <= System.currentTimeMillis()) {
                mensagem =
                        "Tarefa salva como histórico, sem lembrete futuro.";

            } else {
                try {
                    LembreteAgendador.agendar(
                            appContext,
                            tarefa
                    );

                    if (!NotificacaoHelper.podeNotificar(appContext)) {
                        mensagem =
                                "Tarefa salva. Ative as notificações na Home para receber o lembrete.";

                    } else if (
                            LembreteAgendador.podeUsarHorarioExato(appContext)
                    ) {
                        mensagem =
                                "Tarefa salva com lembrete no horário marcado.";

                    } else {
                        mensagem =
                                "Tarefa salva com lembrete aproximado. O aviso pode atrasar.";
                    }

                } catch (Exception erro) {
                    Log.e(
                            "Hubnoibots",
                            "Erro ao agendar lembrete",
                            erro
                    );

                    mensagem =
                            "Tarefa salva, mas não foi possível agendar o lembrete.";
                }
            }

            final String mensagemFinal = mensagem;

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }

                Toast.makeText(
                        this,
                        mensagemFinal,
                        Toast.LENGTH_LONG
                ).show();

                finish();
            });
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putLong(
                "data_hora",
                calendario.getTimeInMillis()
        );

        super.onSaveInstanceState(outState);
    }
}