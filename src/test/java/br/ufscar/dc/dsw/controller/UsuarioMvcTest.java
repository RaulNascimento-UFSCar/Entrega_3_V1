package br.ufscar.dc.dsw.controller;

import br.ufscar.dc.dsw.dao.IUsuarioDAO;
import br.ufscar.dc.dsw.domain.LoginCanonico;
import br.ufscar.dc.dsw.domain.Usuario;
import br.ufscar.dc.dsw.service.spec.IUsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import br.ufscar.dc.dsw.security.UsuarioDetails;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UsuarioMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IUsuarioDAO usuarioDAO;

    @Autowired
    private IUsuarioService usuarioService;

    @Test
    void editarPerfilPreservaContaEmColisaoEExigeLoginAposRenomear() throws Exception {
        String login = loginUnico();
        String ocupado = loginUnico();
        usuarioService.cadastrar("Nome inicial", login, "senha-forte-123");
        usuarioService.cadastrar("Outra conta", ocupado, "senha-forte-456");
        Usuario titular = usuarioPorLogin(login);
        UsuarioDetails principal = new UsuarioDetails(titular);
        mockMvc.perform(post("/perfil").with(user(principal)).with(csrf())
                .param("nomeExibicao", "Tentativa").param("login", " " + ocupado.toUpperCase(java.util.Locale.ROOT) + " "))
            .andExpect(view().name("usuario/perfil"))
            .andExpect(content().string(containsString("já está em uso")));
        assertEquals("Nome inicial", usuarioPorLogin(login).getNomeExibicao());
        mockMvc.perform(post("/perfil").with(user(principal)).with(csrf())
                .param("nomeExibicao", " Nome novo ").param("login", login.toUpperCase(java.util.Locale.ROOT)))
            .andExpect(redirectedUrl("/perfil"));
        assertEquals("Nome novo", usuarioPorLogin(login).getNomeExibicao());
        String novo = loginUnico();
        mockMvc.perform(post("/perfil").with(user(principal)).with(csrf())
                .param("nomeExibicao", "Nome final").param("login", novo)
                .param("id", usuarioPorLogin(ocupado).getId().toString()).param("role", "ADMIN"))
            .andExpect(redirectedUrl("/login?perfilAlterado"));
        assertEquals(titular.getId(), usuarioPorLogin(novo).getId());
        assertEquals("Outra conta", usuarioPorLogin(ocupado).getNomeExibicao());
    }

    @Test
    void visitantePrecisaAutenticarParaConsultarPerfil() throws Exception {
        mockMvc.perform(get("/perfil"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("http://localhost/login"));
    }

    @Test
    void perfilUsaSomenteATitularidadeDaSessao() throws Exception {
        String login = loginUnico();
        String outroLogin = loginUnico();
        usuarioService.cadastrar("Nome da titular", login, "senha-forte-123");
        usuarioService.cadastrar("Outro titular", outroLogin, "senha-forte-456");
        Usuario titular = usuarioDAO.findByLoginNormalizado(login).orElseThrow();
        Usuario outro = usuarioDAO.findByLoginNormalizado(outroLogin).orElseThrow();

        mockMvc.perform(get("/perfil").with(user(new UsuarioDetails(titular)))
                .param("id", outro.getId().toString()).param("usuarioId", outro.getId().toString()))
            .andExpect(status().isOk())
            .andExpect(view().name("usuario/perfil"))
            .andExpect(content().string(containsString("Nome da titular")))
            .andExpect(content().string(containsString(login)))
            .andExpect(content().string(not(containsString("Outro titular"))))
            .andExpect(content().string(not(containsString(outroLogin))))
            .andExpect(content().string(not(containsString(titular.getSenhaHash()))));
    }

    @Test
    void formularioDeCadastroEPublicoERenderiza() throws Exception {
        mockMvc.perform(get("/usuarios/cadastro"))
            .andExpect(status().isOk())
            .andExpect(view().name("usuario/cadastro"))
            .andExpect(content().string(containsString("Criar sua conta")))
            .andExpect(content().string(containsString("_csrf")));
    }

    @Test
    void cadastroValidoPersisteEEncaminhaAoLoginSemAutenticar() throws Exception {
        String login = loginUnico();

        mockMvc.perform(post("/usuarios/cadastro")
                .with(csrf())
                .param("nomeExibicao", "Pessoa de Teste")
                .param("login", login)
                .param("senha", "senha-forte-123")
                .param("confirmacaoSenha", "senha-forte-123"))
            .andExpect(status().is(303))
            .andExpect(redirectedUrl("/login"));

        org.junit.jupiter.api.Assertions.assertTrue(
            usuarioDAO.existsByLoginNormalizado(LoginCanonico.normalizar(login)));
    }

    @Test
    void cadastroIgnoraCamposInternosFalsificadosEnviadosPeloNavegador() throws Exception {
        String login = loginUnico();

        mockMvc.perform(post("/usuarios/cadastro")
                .with(csrf())
                .param("id", "999999")
                .param("role", "ADMIN")
                .param("senhaHash", "hash-falsificado")
                .param("senha_hash", "hash-falsificado")
                .param("nomeExibicao", "Nome legítimo")
                .param("login", login)
                .param("senha", "senha-forte-123")
                .param("confirmacaoSenha", "senha-forte-123")
                .param("emailContato", "invasor@example.org")
                .param("autorizaEmail", "true"))
            .andExpect(status().is(303))
            .andExpect(redirectedUrl("/login"));

        Usuario salvo = usuarioPorLogin(login);
        assertNotEquals(999999L, salvo.getId());
        assertNotEquals("hash-falsificado", salvo.getSenhaHash());
        assertEquals("Nome legítimo", salvo.getNomeExibicao());
        assertNull(salvo.getEmailContato());
        assertFalse(salvo.isAutorizaEmail());
    }

    @Test
    void cadastroInvalidoPreservaDadosSegurosEMostraErrosSemDevolverSenha() throws Exception {
        String login = loginUnico();
        String segredo = "senha-forte-123";

        mockMvc.perform(post("/usuarios/cadastro")
                .with(csrf())
                .param("nomeExibicao", "")
                .param("login", login)
                .param("senha", segredo)
                .param("confirmacaoSenha", segredo))
            .andExpect(status().isOk())
            .andExpect(view().name("usuario/cadastro"))
            .andExpect(content().string(containsString("Informe seu nome público.")))
            .andExpect(content().string(containsString(login)))
            .andExpect(content().string(not(containsString(segredo))));

        org.junit.jupiter.api.Assertions.assertFalse(
            usuarioDAO.existsByLoginNormalizado(LoginCanonico.normalizar(login)));
    }

    @Test
    void senhasDiferentesSaoRecusadasESegredosNaoVoltamAoHtml() throws Exception {
        String senha = "senha-forte-123";

        mockMvc.perform(post("/usuarios/cadastro")
                .with(csrf())
                .param("nomeExibicao", "Pessoa de Teste")
                .param("login", loginUnico())
                .param("senha", senha)
                .param("confirmacaoSenha", "outra-senha-forte"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("As senhas não coincidem.")))
            .andExpect(content().string(not(containsString(senha))))
            .andExpect(content().string(not(containsString("outra-senha-forte"))));
    }

    @Test
    void loginDuplicadoMostraMensagemENaoCriaOutraConta() throws Exception {
        String login = loginUnico();
        usuarioService.cadastrar("Primeira conta", login, "senha-forte-123");

        mockMvc.perform(post("/usuarios/cadastro")
                .with(csrf())
                .param("nomeExibicao", "Outra pessoa")
                .param("login", login.toUpperCase())
                .param("senha", "senha-forte-456")
                .param("confirmacaoSenha", "senha-forte-456"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Esse nome de usuário já está em uso.")))
            .andExpect(content().string(not(containsString("senha-forte-456"))));
    }

    @Test
    void postSemTokenCsrfERecusado() throws Exception {
        mockMvc.perform(post("/usuarios/cadastro")
                .param("nomeExibicao", "Pessoa de Teste")
                .param("login", loginUnico())
                .param("senha", "senha-forte-123")
                .param("confirmacaoSenha", "senha-forte-123"))
            .andExpect(status().isForbidden());
    }

    private String loginUnico() {
        return "mvc" + UUID.randomUUID().toString().replace("-", "");
    }

    private Usuario usuarioPorLogin(String login) {
        String normalizado = LoginCanonico.normalizar(login);
        for (Usuario usuario : usuarioDAO.findAll()) {
            if (usuario.getLoginNormalizado().equals(normalizado)) {
                return usuario;
            }
        }
        throw new AssertionError("O usuário de teste não foi encontrado no banco.");
    }
}
