package com.example.hubnoibots;

import android.util.Base64;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class SenhaUtils {
    private static final int ITERACOES = 100_000;
    private static final int TAMANHO_CHAVE = 256;

    private SenhaUtils() {
    }

    public static String gerarSalt() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);

        return Base64.encodeToString(salt, Base64.NO_WRAP);
    }

    public static String gerarHash(String senha, String salt)
            throws GeneralSecurityException {

        byte[] saltBytes = Base64.decode(salt, Base64.NO_WRAP);
        char[] caracteres = senha.toCharArray();

        PBEKeySpec especificacao = new PBEKeySpec(
                caracteres,
                saltBytes,
                ITERACOES,
                TAMANHO_CHAVE
        );

        try {
            SecretKeyFactory fabrica =
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");

            byte[] hash = fabrica
                    .generateSecret(especificacao)
                    .getEncoded();

            return Base64.encodeToString(hash, Base64.NO_WRAP);

        } finally {
            especificacao.clearPassword();
            Arrays.fill(caracteres, '\0');
        }
    }

    public static boolean conferir(String senha, Usuario usuario)
            throws GeneralSecurityException {

        String hashInformado = gerarHash(senha, usuario.salt);

        byte[] informado = Base64.decode(
                hashInformado,
                Base64.NO_WRAP
        );

        byte[] armazenado = Base64.decode(
                usuario.senha,
                Base64.NO_WRAP
        );

        return MessageDigest.isEqual(informado, armazenado);
    }
}