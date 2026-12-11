package br.ufscar.dc.dsw.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class InternalGetRequestCacheTest {

    @Test
    void guardaCaminhoGetRelativoAoContextPathSemQueryString() {
        InternalGetRequestCache cache = new InternalGetRequestCache();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/adocao/gatos/meus");
        request.setContextPath("/adocao");
        request.setQueryString("externo=https://exemplo.invalid");
        MockHttpServletResponse response = new MockHttpServletResponse();

        cache.saveRequest(request, response);

        assertEquals("/gatos/meus", cache.getDestinoInterno(request));
    }

    @Test
    void naoGuardaPostComoDestinoDeRetorno() {
        InternalGetRequestCache cache = new InternalGetRequestCache();
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/gatos");
        MockHttpServletResponse response = new MockHttpServletResponse();

        cache.saveRequest(request, response);

        assertNull(cache.getDestinoInterno(request));
    }

    @Test
    void rejeitaCaminhoQuePodeRepresentarAuthorityExternaOuTraversal() {
        InternalGetRequestCache cache = new InternalGetRequestCache();
        MockHttpServletResponse response = new MockHttpServletResponse();

        MockHttpServletRequest externo = new MockHttpServletRequest("GET", "//exemplo.invalid/destino");
        cache.saveRequest(externo, response);
        assertNull(cache.getDestinoInterno(externo));

        MockHttpServletRequest traversal = new MockHttpServletRequest("GET", "/../fora");
        traversal.setSession(new MockHttpSession());
        cache.saveRequest(traversal, response);
        assertNull(cache.getDestinoInterno(traversal));

        MockHttpServletRequest traversalCodificado = new MockHttpServletRequest("GET", "/%2e%2e/fora");
        cache.saveRequest(traversalCodificado, response);
        assertNull(cache.getDestinoInterno(traversalCodificado));
    }
}
