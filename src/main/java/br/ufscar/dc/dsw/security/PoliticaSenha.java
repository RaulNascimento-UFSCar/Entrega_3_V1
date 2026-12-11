package br.ufscar.dc.dsw.security;

import java.nio.charset.StandardCharsets;

public final class PoliticaSenha {

    public static final int MINIMO_CARACTERES = 12;
    public static final int MAXIMO_BYTES_BCRYPT = 72;

    private PoliticaSenha() {
    }

    public static boolean atendeMinimo(String senha) {
        return senha != null
                && !senha.isBlank()
                && senha.codePointCount(0, senha.length()) >= MINIMO_CARACTERES;
    }

    public static boolean excedeLimiteBcrypt(String senha) {
        return senha != null
                && senha.getBytes(StandardCharsets.UTF_8).length > MAXIMO_BYTES_BCRYPT;
    }
}
