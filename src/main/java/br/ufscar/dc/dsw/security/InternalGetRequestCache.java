package br.ufscar.dc.dsw.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;

import java.net.URI;

/** Request cache que guarda um destino relativo apenas para requisições GET locais. */
public class InternalGetRequestCache extends HttpSessionRequestCache {

    private static final String DESTINO_INTERNO = InternalGetRequestCache.class.getName() + ".DESTINO";

    public InternalGetRequestCache() {
        setRequestMatcher(request -> "GET".equalsIgnoreCase(request.getMethod()));
    }

    @Override
    public void saveRequest(HttpServletRequest request, HttpServletResponse response) {
        String caminho = caminhoLocal(request);
        if (caminho == null) {
            removeRequest(request, response);
            return;
        }

        super.saveRequest(request, response);
        request.getSession().setAttribute(DESTINO_INTERNO, caminho);
    }

    public String getDestinoInterno(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object destino = session.getAttribute(DESTINO_INTERNO);
        return destino instanceof String caminho && !"/favicon.ico".equals(caminho) ? caminho : null;
    }

    @Override
    public void removeRequest(HttpServletRequest request, HttpServletResponse response) {
        super.removeRequest(request, response);
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(DESTINO_INTERNO);
        }
    }

    private String caminhoLocal(HttpServletRequest request) {
        if (!"GET".equalsIgnoreCase(request.getMethod())) {
            return null;
        }

        String uri = request.getRequestURI();
        String contexto = request.getContextPath() == null ? "" : request.getContextPath();
        if (uri == null || !uri.startsWith(contexto) || (uri.length() > contexto.length()
                && uri.charAt(contexto.length()) != '/')) {
            return null;
        }

        String caminho = uri.substring(contexto.length());
        if (caminho.isEmpty()) {
            caminho = "/";
        }
        if (!caminho.startsWith("/") || caminho.startsWith("//") || caminho.contains("\\")
                || caminho.contains("\r") || caminho.contains("\n")) {
            return null;
        }

        try {
            URI analisada = URI.create(caminho);
            String caminhoDecodificado = analisada.getPath();
            if (analisada.isAbsolute() || analisada.getRawAuthority() != null
                    || analisada.getRawQuery() != null || analisada.getRawFragment() != null
                    || caminhoDecodificado == null || possuiSegmentoDeNavegacao(caminhoDecodificado)
                    || caminhoDecodificado.contains("\\") || caminhoDecodificado.contains("//")
                    || !analisada.normalize().getRawPath().equals(analisada.getRawPath())) {
                return null;
            }
        } catch (IllegalArgumentException invalida) {
            return null;
        }
        return caminho;
    }

    private boolean possuiSegmentoDeNavegacao(String caminho) {
        for (String segmento : caminho.split("/", -1)) {
            if (segmento.equals(".") || segmento.equals("..")) {
                return true;
            }
        }
        return false;
    }
}
