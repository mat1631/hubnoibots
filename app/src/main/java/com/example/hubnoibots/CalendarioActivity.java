package com.example.hubnoibots;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CalendarioActivity extends AppCompatActivity {

    public static final String EXTRA_USUARIO_ID = "usuario_id";

    private long usuarioId;

    private Long diaSelecionado = null;

    private TextView txtFiltro;
    private TextView txtListaVazia;

    private ArrayAdapter<String> adapter;
    private final List<Tarefa> tarefasExibidas = new ArrayList<>();

    private AppDataBase banco;

    private int numeroConsulta = 0;
    private boolean alterando = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_calendario);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.telaCalendario),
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

        if (usuarioId <= 0) {
            finish();
            return;
        }

        banco = AppDataBase.getInstance(this);

        CalendarView calendario =
                findViewById(R.id.calendarioTarefas);

        ListView listaTarefas = findViewById(R.id.listaTarefas);

        txtFiltro = findViewById(R.id.txtFiltro);
        txtListaVazia = findViewById(R.id.txtListaVazia);

        Button btnProximas = findViewById(R.id.btnProximasTarefas);
        Button btnVoltar = findViewById(R.id.btnVoltar);

        adapter = new ArrayAdapter<>(
                this,
                R.layout.activity_tarefacalendario,
                new ArrayList<>()
        );

        listaTarefas.setAdapter(adapter);
        listaTarefas.setEmptyView(txtListaVazia);

        if (savedInstanceState != null
                && savedInstanceState.containsKey("dia_selecionado")) {

            diaSelecionado = savedInstanceState.getLong(
                    "dia_selecionado"
            );

            calendario.setDate(diaSelecionado);
        }

        calendario.setOnDateChangeListener(
                (view, ano, mes, dia) -> {
                    Calendar data = Calendar.getInstance();

                    data.clear();
                    data.set(ano, mes, dia, 0, 0, 0);

                    diaSelecionado = data.getTimeInMillis();
                    carregarTarefas();
                }
        );

        btnProximas.setOnClickListener(view -> {
            diaSelecionado = null;
            carregarTarefas();
        });

        btnVoltar.setOnClickListener(view -> finish());

        listaTarefas.setOnItemClickListener(
                (parent, view, position, id) -> {
                    if (alterando
                            || position >= tarefasExibidas.size()) {
                        return;
                    }

                    mostrarAcoes(tarefasExibidas.get(position));
                }
        );
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (banco != null) {
            carregarTarefas();
        }
    }

    private void carregarTarefas() {
        final int consultaAtual = ++numeroConsulta;
        final Long filtroDia = diaSelecionado;

        if (filtroDia == null) {
            txtFiltro.setText(R.string.filtro_proximas_tarefas);
            txtListaVazia.setText(R.string.sem_tarefas_futuras);

        } else {
            SimpleDateFormat formato = new SimpleDateFormat(
                    "dd/MM/yyyy",
                    new Locale("pt", "BR")
            );

            txtFiltro.setText(
                    getString(
                            R.string.filtro_tarefas_dia,
                            formato.format(new Date(filtroDia))
                    )
            );

            txtListaVazia.setText(R.string.sem_tarefas_dia);
        }

        tarefasExibidas.clear();
        adapter.clear();

        AppDataBase.EXECUTOR.execute(() -> {
            try {
                List<Tarefa> tarefas;

                if (filtroDia == null) {
                    tarefas = banco.tarefaDao().listarPendentes(usuarioId);


                } else {
                    Calendar fimDoDia = Calendar.getInstance();
                    fimDoDia.setTimeInMillis(filtroDia);
                    fimDoDia.add(Calendar.DAY_OF_MONTH, 1);

                    tarefas = banco.tarefaDao().listarDoDia(
                            usuarioId,
                            filtroDia,
                            fimDoDia.getTimeInMillis()
                    );
                }

                SimpleDateFormat formatoDataHora =
                        new SimpleDateFormat(
                                "dd/MM/yyyy 'às' HH:mm",
                                new Locale("pt", "BR")
                        );

                List<String> itens = new ArrayList<>();

                for (Tarefa tarefa : tarefas) {
                    String status = getString(
                            tarefa.concluida
                                    ? R.string.status_tarefa_concluida
                                    : R.string.status_tarefa_pendente
                    );

                    String texto = tarefa.titulo
                            + "\n"
                            + formatoDataHora.format(
                            new Date(tarefa.dataHora)
                    )
                            + "\n"
                            + status;

                    if (!tarefa.descricao.trim().isEmpty()) {
                        texto += "\n" + tarefa.descricao;
                    }

                    itens.add(texto);
                }

                runOnUiThread(() -> {
                    if (isFinishing()
                            || isDestroyed()
                            || consultaAtual != numeroConsulta) {
                        return;
                    }

                    tarefasExibidas.clear();
                    tarefasExibidas.addAll(tarefas);

                    adapter.clear();
                    adapter.addAll(itens);
                });

            } catch (Exception erro) {
                Log.e(
                        "Hubnoibots",
                        "Erro ao consultar tarefas",
                        erro
                );

                runOnUiThread(() -> {
                    if (isFinishing()
                            || isDestroyed()
                            || consultaAtual != numeroConsulta) {
                        return;
                    }

                    txtListaVazia.setText(
                            R.string.erro_carregar_tarefas
                    );
                });
            }
        });
    }

    private void mostrarAcoes(Tarefa tarefa) {
        String[] opcoes;

        if (tarefa.concluida) {
            opcoes = new String[]{
                    getString(R.string.acao_excluir)
            };
        } else {
            opcoes = new String[]{
                    getString(R.string.acao_concluir),
                    getString(R.string.acao_excluir)
            };
        }

        new AlertDialog.Builder(this)
                .setTitle(tarefa.titulo)
                .setItems(opcoes, (dialog, posicao) -> {
                    boolean concluir =
                            !tarefa.concluida && posicao == 0;

                    confirmarAcao(tarefa, concluir);
                })
                .setNegativeButton(R.string.acao_cancelar, null)
                .show();
    }

    private void confirmarAcao(Tarefa tarefa, boolean concluir) {
        int titulo = concluir
                ? R.string.confirmar_conclusao
                : R.string.confirmar_exclusao;

        String mensagem = getString(
                concluir
                        ? R.string.texto_conclusao
                        : R.string.texto_exclusao,
                tarefa.titulo
        );

        int botao = concluir
                ? R.string.acao_concluir
                : R.string.sim_excluir;

        new AlertDialog.Builder(this)
                .setTitle(titulo)
                .setMessage(mensagem)
                .setPositiveButton(
                        botao,
                        (dialog, which) -> executarAcao(tarefa, concluir)
                )
                .setNegativeButton(R.string.acao_cancelar, null)
                .show();
    }

    private void executarAcao(Tarefa tarefa, boolean concluir) {
        if (alterando) {
            return;
        }

        alterando = true;

        numeroConsulta++;

        Context appContext = getApplicationContext();

        AppDataBase.EXECUTOR.execute(() -> {
            try {
                int alterados;

                if (concluir) {
                    alterados = banco.tarefaDao().concluir(
                            tarefa.id,
                            usuarioId
                    );
                } else {
                    alterados = banco.tarefaDao().excluir(
                            tarefa.id,
                            usuarioId
                    );
                }

                if (alterados == 0) {
                    finalizarAcao(
                            getString(R.string.registro_nao_encontrado)
                    );
                    return;
                }
                try {
                    LembreteAgendador.cancelar(
                            appContext,
                            tarefa.id
                    );
                } catch (Exception erro) {
                    Log.e(
                            "Hubnoibots",
                            "Erro ao cancelar lembrete",
                            erro
                    );
                }

                finalizarAcao(
                        getString(
                                concluir
                                        ? R.string.mensagem_tarefa_concluida
                                        : R.string.mensagem_excluido
                        )
                );

            } catch (Exception erro) {
                Log.e(
                        "Hubnoibots",
                        "Erro ao alterar tarefa",
                        erro
                );

                finalizarAcao(
                        getString(R.string.erro_alterar_tarefa)
                );
            }
        });
    }

    private void finalizarAcao(String mensagem) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }

            alterando = false;

            Toast.makeText(
                    this,
                    mensagem,
                    Toast.LENGTH_LONG
            ).show();

            carregarTarefas();
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (diaSelecionado != null) {
            outState.putLong(
                    "dia_selecionado",
                    diaSelecionado
            );
        }

        super.onSaveInstanceState(outState);
    }
}