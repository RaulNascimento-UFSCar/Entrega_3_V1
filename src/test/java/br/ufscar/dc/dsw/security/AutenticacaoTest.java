package br.ufscar.dc.dsw.security;

import br.ufscar.dc.dsw.dao.IGatoDAO;
import br.ufscar.dc.dsw.service.spec.IUsuarioService;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AutenticacaoTest {

    private static final String SENHA = "senha-forte-123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IUsuarioService usuarioService;

    @Autowired
    private SessionRegistry sessionRegistry;

    @Autowired
    private IGatoDAO gatoDAO;

    @Test
    void loginCanonicoAutenticaComBCryptERegistraPrincipalESessao() throws Exception {
        String login = loginUnico();
        usuarioService.cadastrar("Pessoa autenticada", login, SENHA);
        MockHttpSession sessaoAntes = new MockHttpSession();
        String idAntes = sessaoAntes.getId();

        MvcResult resultado = mockMvc.perform(post("/login")
                .session(sessaoAntes)
                .with(csrf())
                .param("username", "  " + login.toUpperCase() + "  ")
                .param("password", SENHA))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/gatos/meus"))
            .andExpect(authenticated().withUsername(login))
            .andReturn();

        HttpSession sessaoAutenticada = resultado.getRequest().getSession(false);
        assertTrue(sessaoAutenticada != null);
        assertNotEquals(idAntes, sessaoAutenticada.getId(),
            "A autenticação deve trocar o identificador da sessão existente.");

        SecurityContext contexto = (SecurityContext) sessaoAutenticada.getAttribute(
            HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        UsuarioDetails principal = (UsuarioDetails) contexto.getAuthentication().getPrincipal();
        assertTrue(principal.getUsuarioId() != null, "O principal deve manter o id estável do usuário.");
        var registro = sessionRegistry.getSessionInformation(sessaoAutenticada.getId());
        org.junit.jupiter.api.Assertions.assertNotNull(registro);
        assertEquals(principal, registro.getPrincipal());
        org.junit.jupiter.api.Assertions.assertFalse(registro.isExpired());
        org.junit.jupiter.api.Assertions.assertNull(sessionRegistry.getSessionInformation(idAntes));

        sessionRegistry.removeSessionInformation(sessaoAutenticada.getId());
        sessaoAutenticada.invalidate();
    }

    @Test
    void loginRetornaApenasAoGetProtegidoQueFoiSalvo() throws Exception {
        String login = loginUnico();
        usuarioService.cadastrar("Pessoa autenticada", login, SENHA);

        MvcResult acessoProtegido = mockMvc.perform(get("/gatos/meus"))
            .andExpect(status().is3xxRedirection())
            .andReturn();
        MockHttpSession sessao = (MockHttpSession) acessoProtegido.getRequest().getSession(false);

        mockMvc.perform(post("/login")
                .session(sessao)
                .with(csrf())
                .param("username", login)
                .param("password", SENHA))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/gatos/meus"))
            .andExpect(authenticated().withUsername(login));
    }

    @Test
    void postProtegidoNaoEReaplicadoDepoisDoLogin() throws Exception {
        String login = loginUnico();
        usuarioService.cadastrar("Pessoa autenticada", login, SENHA);
        MockHttpSession sessao = new MockHttpSession();

        mockMvc.perform(post("/gatos")
                .session(sessao)
                .with(csrf())
                .param("nome", "Não deve ser gravado")
                .param("descricao", "POST anterior ao login"))
            .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/login")
                .session(sessao)
                .with(csrf())
                .param("username", login)
                .param("password", SENHA))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/gatos/meus"));

        org.junit.jupiter.api.Assertions.assertFalse(gatoDAO.findAll().iterator().hasNext());
    }

    @Test
    void logoutExigeCsrfInvalidaSessaoERedirecionaParaHome() throws Exception {
        String login = loginUnico();
        usuarioService.cadastrar("Pessoa autenticada", login, SENHA);
        MvcResult entrada = mockMvc.perform(post("/login")
                .with(csrf())
                .param("username", login)
                .param("password", SENHA))
            .andExpect(status().is3xxRedirection())
            .andReturn();
        MockHttpSession sessao = (MockHttpSession) entrada.getRequest().getSession(false);

        mockMvc.perform(post("/logout").session(sessao))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/logout").session(sessao).with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/"));

        assertThrows(IllegalStateException.class, () -> sessao.getAttribute(
            HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY));

        mockMvc.perform(get("/gatos/meus"))
            .andExpect(status().is3xxRedirection());
    }

    @Test
    void senhaIncorretaELoginInexistenteUsamRespostaGenerica() throws Exception {
        String loginExistente = loginUnico();
        usuarioService.cadastrar("Pessoa de teste", loginExistente, SENHA);

        mockMvc.perform(post("/login")
                .with(csrf())
                .param("username", loginExistente)
                .param("password", "senha-errada-123"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?erro"));

        mockMvc.perform(get("/login").param("erro", ""))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString(
                "Login ou senha inválidos. Confira os dados e tente novamente.")));

        mockMvc.perform(post("/login")
                .with(csrf())
                .param("username", loginUnico())
                .param("password", SENHA))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?erro"));
    }

    @Autowired
    private br.ufscar.dc.dsw.dao.IUsuarioDAO usuarios;

    @Autowired
    private org.springframework.transaction.PlatformTransactionManager transacoes;

    @Test
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void duasSessoesExpiramSomenteAposCommitDaTrocaDeLogin() throws Exception {
        String login = loginUnico();
        String outro = loginUnico();
        usuarioService.cadastrar("Titular", login, SENHA);
        usuarioService.cadastrar("Outra pessoa", outro, SENHA);
        Long id = usuarios.findByLoginNormalizado(login).orElseThrow().getId();
        Long outroId = usuarios.findByLoginNormalizado(outro).orElseThrow().getId();
        java.util.List<String> registradas = new java.util.ArrayList<>();
        try {
            MockHttpSession primeira = entrar(login, registradas);
            MockHttpSession segunda = entrar(login, registradas);
            MockHttpSession independente = entrar(outro, registradas);
            usuarioService.atualizarPerfil(id, "Nome atualizado", login);
            var transacao = new org.springframework.transaction.support.TransactionTemplate(transacoes);
            transacao.executeWithoutResult(tx -> {
                usuarioService.atualizarPerfil(id, "Nome temporário", loginUnico());
                org.junit.jupiter.api.Assertions.assertFalse(sessionRegistry.getSessionInformation(primeira.getId()).isExpired());
                tx.setRollbackOnly();
            });
            assertEquals(id, usuarios.findByLoginNormalizado(login).orElseThrow().getId());
            for (MockHttpSession sessao : java.util.List.of(primeira, segunda)) {
                mockMvc.perform(get("/perfil").session(sessao)).andExpect(status().isOk());
            }

            usuarioService.atualizarPerfil(id, "Nome atualizado", loginUnico());
            for (MockHttpSession sessao : java.util.List.of(primeira, segunda)) {
                assertTrue(sessionRegistry.getSessionInformation(sessao.getId()).isExpired());
                mockMvc.perform(get("/perfil").session(sessao))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?sessaoEncerrada"));
            }
            mockMvc.perform(get("/perfil").session(independente)).andExpect(status().isOk());
        } finally {
            registradas.forEach(sessionRegistry::removeSessionInformation);
            usuarios.deleteById(id);
            usuarios.deleteById(outroId);
        }
    }

    @Test
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void trocaSenhaValidaCamposEncerraDuasSessoesEAtualizaCredencial() throws Exception {
        String login = loginUnico();
        String nova = "é".repeat(36);
        usuarioService.cadastrar("Titular", login, SENHA);
        Long id = usuarios.findByLoginNormalizado(login).orElseThrow().getId();
        java.util.List<String> registradas = new java.util.ArrayList<>();
        try {
            MockHttpSession primeira = entrar(login, registradas);
            MockHttpSession segunda = entrar(login, registradas);
            String hashAnterior = usuarios.findById(id).orElseThrow().getSenhaHash();
            for (String[] campos : java.util.List.of(
                    new String[]{"incorreta", nova, nova}, new String[]{SENHA, nova, "diferente"},
                    new String[]{SENHA, "curta", "curta"}, new String[]{SENHA, nova + "x", nova + "x"})) {
                mockMvc.perform(post("/perfil/senha").session(primeira).with(csrf())
                        .param("senhaAtual", campos[0]).param("novaSenha", campos[1]).param("confirmacao", campos[2]))
                    .andExpect(status().isOk())
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.model().attributeExists("erroSenha"))
                    .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(nova))));
                assertEquals(hashAnterior, usuarios.findById(id).orElseThrow().getSenhaHash());
            }
            mockMvc.perform(post("/perfil/senha").session(primeira).with(csrf())
                    .param("senhaAtual", SENHA).param("novaSenha", nova).param("confirmacao", nova))
                .andExpect(redirectedUrl("/login?senhaAlterada"));
            assertTrue(primeira.isInvalid());
            mockMvc.perform(get("/perfil").session(segunda)).andExpect(redirectedUrl("/login?sessaoEncerrada"));
            mockMvc.perform(post("/login").with(csrf()).param("username", login).param("password", SENHA))
                .andExpect(redirectedUrl("/login?erro"));
            var entrada = mockMvc.perform(post("/login").with(csrf()).param("username", login).param("password", nova))
                .andExpect(authenticated().withUsername(login)).andReturn();
            registradas.add(entrada.getRequest().getSession(false).getId());
        } finally {
            registradas.forEach(sessionRegistry::removeSessionInformation);
            usuarios.deleteById(id);
        }
    }

    private MockHttpSession entrar(String login, java.util.List<String> registradas) throws Exception {
        var resultado = mockMvc.perform(post("/login").with(csrf())
                .param("username", login).param("password", SENHA))
            .andExpect(authenticated().withUsername(login)).andReturn();
        MockHttpSession sessao = (MockHttpSession) resultado.getRequest().getSession(false);
        registradas.add(sessao.getId());
        return sessao;
    }

    private String loginUnico() {
        return "auth" + UUID.randomUUID().toString().replace("-", "");
    }
}
