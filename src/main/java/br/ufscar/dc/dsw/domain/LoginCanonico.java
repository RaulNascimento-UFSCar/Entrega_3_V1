package br.ufscar.dc.dsw.domain;

import java.util.Locale;

public final class LoginCanonico {

    private LoginCanonico() {
    }

    public static String normalizar(String login) {
        if (login == null) {
            return "";
        }
        return login.trim().toLowerCase(Locale.ROOT);
    }
}
