package com.example.hubnoibots;

import android.content.Intent;
import android.database.sqlite.SQLiteConstraintException;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private EditText edtEmail;
    private EditText edtSenha;

    private Button btnEntrar;
    private Button btnCriarConta;

    private ProgressBar progresso;

    private AppDataBase banco;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.telaPrincipal),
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

        edtEmail = findViewById(R.id.edtEmail);
        edtSenha = findViewById(R.id.edtSenha);

        btnEntrar = findViewById(R.id.btnEntrar);
        btnCriarConta = findViewById(R.id.btnCriarConta);

        progresso = findViewById(R.id.progresso);

        banco = AppDataBase.getInstance(this);

        btnEntrar.setOnClickListener(view -> entrar());
        btnCriarConta.setOnClickListener(view -> criarConta());
    }

    private String obterEmail() {
        return edtEmail.getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);
    }

    private boolean validarCampos(boolean cadastro) {
        edtEmail.setError(null);
        edtSenha.setError(null);

        String email = obterEmail();
        String senha = edtSenha.getText().toString();

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtEmail.setError("Informe um e-mail válido.");
            edtEmail.requestFocus();
            return false;
        }

        if (senha.isEmpty()) {
            edtSenha.setError("Informe sua senha.");
            edtSenha.requestFocus();
            return false;
        }

        if (cadastro && senha.length() < 8) {
            edtSenha.setError("Use pelo menos 8 caracteres.");
            edtSenha.requestFocus();
            return false;
        }

        return true;
    }

    private void definirCarregamento(boolean carregando) {
        btnEntrar.setEnabled(!carregando);
        btnCriarConta.setEnabled(!carregando);

        edtEmail.setEnabled(!carregando);
        edtSenha.setEnabled(!carregando);

        progresso.setVisibility(
                carregando ? View.VISIBLE : View.GONE
        );
    }

    private void criarConta() {
        if (!validarCampos(true)) {
            return;
        }

        String email = obterEmail();
        String senha = edtSenha.getText().toString();

        definirCarregamento(true);

        AppDataBase.EXECUTOR.execute(() -> {
            try {
                Usuario existente = banco.usuarioDao()
                        .buscarPorEmail(email);

                if (existente != null) {
                    mostrarResultado("Esse e-mail já está cadastrado.");
                    return;
                }

                Usuario usuario = new Usuario();
                usuario.email = email;
                usuario.salt = SenhaUtils.gerarSalt();

                usuario.senha = SenhaUtils.gerarHash(
                        senha,
                        usuario.salt
                );

                banco.usuarioDao().inserir(usuario);

                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    definirCarregamento(false);
                    edtSenha.setText("");
                    edtSenha.requestFocus();

                    Toast.makeText(
                            this,
                            "Conta criada! Digite a senha e entre.",
                            Toast.LENGTH_LONG
                    ).show();
                });

            } catch (SQLiteConstraintException erro) {
                mostrarResultado("Esse e-mail já está cadastrado.");

            } catch (Exception erro) {
                Log.e("Hubnoibots", "Erro ao criar conta", erro);
                mostrarResultado("Não foi possível criar a conta.");
            }
        });
    }

    private void entrar() {
        if (!validarCampos(false)) {
            return;
        }

        String email = obterEmail();
        String senha = edtSenha.getText().toString();

        definirCarregamento(true);

        AppDataBase.EXECUTOR.execute(() -> {
            try {
                Usuario usuario = banco.usuarioDao()
                        .buscarPorEmail(email);

                if (usuario == null
                        || !SenhaUtils.conferir(senha, usuario)) {

                    mostrarResultado("E-mail ou senha inválidos.");
                    return;
                }

                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    definirCarregamento(false);
                    edtSenha.setText("");

                    Intent intent = new Intent(
                            MainActivity.this,
                            HomeActivity.class
                    );

                    intent.putExtra(
                            HomeActivity.EXTRA_USUARIO_ID,
                            usuario.id
                    );

                    intent.putExtra(
                            HomeActivity.EXTRA_USUARIO_EMAIL,
                            usuario.email
                    );

                    startActivity(intent);
                    finish();
                });

            } catch (Exception erro) {
                Log.e("Hubnoibots", "Erro ao entrar", erro);
                mostrarResultado("Não foi possível entrar.");
            }
        });
    }

    private void mostrarResultado(String mensagem) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }

            definirCarregamento(false);

            Toast.makeText(
                    this,
                    mensagem,
                    Toast.LENGTH_LONG
            ).show();
        });
    }
}