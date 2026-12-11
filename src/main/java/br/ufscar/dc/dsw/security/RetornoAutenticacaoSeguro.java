package br.ufscar.dc.dsw.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.io.IOException;

/** Redireciona somente para o caminho interno salvo; ignora host e URL absolutos. */
public class RetornoAutenticacaoSeguro implements AuthenticationSuccessHandler {

    private final InternalGetRequestCache requestCache;
    private final String destinoPadrao;

    public RetornoAutenticacaoSeguro(InternalGetRequestCache requestCache, String destinoPadrao) {
        this.requestCache = requestCache;
        this.destinoPadrao = destinoPadrao;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        String caminho = requestCache.getDestinoInterno(request);
        requestCache.removeRequest(request, response);

        String contexto = request.getContextPath() == null ? "" : request.getContextPath();
        String destino = contexto + (caminho == null ? destinoPadrao : caminho);
        response.sendRedirect(response.encodeRedirectURL(destino));
    }
}
