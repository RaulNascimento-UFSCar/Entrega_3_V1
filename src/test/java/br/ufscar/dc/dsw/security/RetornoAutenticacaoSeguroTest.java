package br.ufscar.dc.dsw.security;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RetornoAutenticacaoSeguroTest {

    @Test
    void usaCaminhoLocalMesmoQuandoUrlCompletaSalvaOutroHost() throws IOException, ServletException {
        InternalGetRequestCache cache = mock(InternalGetRequestCache.class);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/login");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(cache.getDestinoInterno(request)).thenReturn("/gatos/meus");

        new RetornoAutenticacaoSeguro(cache, "/gatos/meus")
            .onAuthenticationSuccess(request, response, mock(Authentication.class));

        assertEquals("/gatos/meus", response.getRedirectedUrl());
        verify(cache).removeRequest(request, response);
    }

    @Test
    void usaPainelPadraoQuandoNaoHaCaminhoSalvo() throws IOException, ServletException {
        InternalGetRequestCache cache = mock(InternalGetRequestCache.class);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/login");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(cache.getDestinoInterno(request)).thenReturn(null);

        new RetornoAutenticacaoSeguro(cache, "/gatos/meus")
            .onAuthenticationSuccess(request, response, mock(Authentication.class));

        assertEquals("/gatos/meus", response.getRedirectedUrl());
        verify(cache).removeRequest(request, response);
    }

    @Test
    void preservaOContextPathAoRedirecionarParaRotaInterna() throws IOException, ServletException {
        InternalGetRequestCache cache = mock(InternalGetRequestCache.class);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/adocao/login");
        request.setContextPath("/adocao");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(cache.getDestinoInterno(request)).thenReturn("/gatos/meus");

        new RetornoAutenticacaoSeguro(cache, "/gatos/meus")
            .onAuthenticationSuccess(request, response, mock(Authentication.class));

        assertEquals("/adocao/gatos/meus", response.getRedirectedUrl());
    }
}
