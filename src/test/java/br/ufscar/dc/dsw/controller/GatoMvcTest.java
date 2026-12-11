package br.ufscar.dc.dsw.controller;

import br.ufscar.dc.dsw.dao.IGatoDAO;
import br.ufscar.dc.dsw.dao.IUsuarioDAO;
import br.ufscar.dc.dsw.domain.DisponibilidadeGato;
import br.ufscar.dc.dsw.domain.EspecieAnimal;
import br.ufscar.dc.dsw.domain.FaixaEtaria;
import br.ufscar.dc.dsw.domain.Gato;
import br.ufscar.dc.dsw.domain.LoginCanonico;
import br.ufscar.dc.dsw.domain.SexoGato;
import br.ufscar.dc.dsw.domain.Usuario;
import br.ufscar.dc.dsw.service.spec.IGatoService;
import br.ufscar.dc.dsw.service.spec.IUsuarioService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class GatoMvcTest {

    private static final String CONTATO = "(11) 90000-0000";
    private static final Pattern CAMPO_AUTORIZACAO =
            Pattern.compile("<input(?=[^>]*type=\"checkbox\")(?=[^>]*name=\"autorizaContato\")[^>]*>");
    private static final String TEXTO_AUTORIZACAO =
            "Autorizo a exibição deste contato somente a usuários com uma solicitação de interesse ativa neste anúncio";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IUsuarioDAO usuarioDAO;

    @Autowired
    private IGatoDAO gatoDAO;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private IUsuarioService usuarioService;

    @Autowired
    private IGatoService gatoService;

    @Test
    void visitanteEEncaminhadoAoLoginAoTentarAbrirFormularioPrivado() throws Exception {
        mockMvc.perform(get("/gatos/novo"))
            .andExpect(status().is3xxRedirection())
            .andExpect(header().string("Location", "http://localhost/login"));
    }

    @Test
    void formularioExibeEspeciesContatoEAutorizacaoDesmarcada() throws Exception {
        MockHttpSession sessao = autenticar("formulario").sessao();

        mockMvc.perform(get("/gatos/novo").session(sessao))
            .andExpect(status().isOk())
            .andExpect(view().name("gato/cadastro"))
            .andExpect(content().string(containsString("Publicar anúncio")))
            .andExpect(content().string(containsString("WhatsApp")))
            .andExpect(content().string(containsString("name=\"especie\"")))
            .andExpect(content().string(containsString("Selecione a espécie")))
            .andExpect(content().string(containsString(">Gato</option>")))
            .andExpect(content().string(containsString(">Cão</option>")))
            .andExpect(content().string(containsString(">Coelho</option>")))
            .andExpect(content().string(containsString(">Ave doméstica</option>")))
            .andExpect(content().string(containsString(">Outro animal</option>")))
            .andExpect(content().string(containsString("name=\"contato\"")))
            .andExpect(autorizacaoDesmarcada())
            .andExpect(content().string(containsString(TEXTO_AUTORIZACAO)))
            .andExpect(content().string(not(containsString("name=\"usuarioId\""))))
            .andExpect(content().string(not(containsString("name=\"disponibilidade\""))))
            .andExpect(content().string(not(containsString("name=\"dataCadastro\""))))
            .andExpect(content().string(containsString("_csrf")));
    }

    @Test
    void cabecalhoIndicaQueAContaEstaConectada() throws Exception {
        MockHttpSession sessao = autenticar("indicador").sessao();

        mockMvc.perform(get("/gatos/meus").session(sessao))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("✓ Conectado")))
            .andExpect(content().string(containsString("Sair")))
            .andExpect(content().string(containsString("/logout")))
            .andExpect(content().string(containsString("_csrf")))
            .andExpect(content().string(not(containsString("Criar conta"))))
            .andExpect(content().string(not(containsString(">Entrar</a>"))));
    }

    @Test
    void cadastroVinculaAoUsuarioAutenticadoIgnorandoCamposFalsificados() throws Exception {
        SessaoAutenticada autenticacao = autenticar("dono");
        MockHttpSession sessao = autenticacao.sessao();
        Usuario dono = usuarioPorLogin(autenticacao.login());
        dono.setEmailContato("perfil@example.invalid");
        dono.setAutorizaEmail(true);
        usuarioDAO.save(dono);
        criarUsuario("outra-conta");
        Long idOutroUsuario = usuarioPorLogin("outra-conta").getId();

        mockMvc.perform(post("/gatos")
                .session(sessao)
                .with(csrf())
                .param("nome", "Mingau")
                .param("descricao", "Cão tranquilo")
                .param("faixaEtaria", "ADULTO")
                .param("sexo", "MACHO")
                .param("usuarioId", idOutroUsuario.toString())
                .param("usuario.id", idOutroUsuario.toString())
                .param("disponibilidade", "INDISPONIVEL")
                .param("especie", "CAO")
                .param("contato", CONTATO)
                .param("autorizaContato", "true")
                .param("dataCadastro", "2000-01-01T00:00:00"))
            .andExpect(status().isSeeOther())
            .andExpect(redirectedUrl("/gatos/meus"));

        Gato salvo = gatoDAO.findAll().iterator().next();
        assertTrue(salvo.getUsuario().getLoginNormalizado().startsWith("gato-dono-"));
        assertFalse(salvo.getUsuario().getId().equals(idOutroUsuario));
        assertEquals(DisponibilidadeGato.DISPONIVEL, salvo.getDisponibilidade());
        assertEquals(EspecieAnimal.CAO, salvo.getEspecie());
        assertEquals(CONTATO, salvo.getContato());
        assertTrue(salvo.isAutorizaContato());
        assertNotNull(salvo.getDataCadastro());
        assertNotEquals(LocalDateTime.of(2000, 1, 1, 0, 0), salvo.getDataCadastro());
        assertEquals("perfil@example.invalid", salvo.getUsuario().getEmailContato());
        assertEquals("Mingau", salvo.getNome());

        mockMvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Mingau")))
            .andExpect(content().string(not(containsString(CONTATO))));
        mockMvc.perform(get("/gatos/{id}", salvo.getId()))
            .andExpect(status().isOk())
            .andExpect(content().string(not(containsString(CONTATO))))
            .andExpect(content().string(not(containsString("perfil@example.invalid"))));
    }

    @ParameterizedTest
    @EnumSource(EspecieAnimal.class)
    void publicaCadaEspecieComSexoEFaixaEtariaDesconhecidos(EspecieAnimal especie) throws Exception {
        SessaoAutenticada titular = autenticar("especies");

        mockMvc.perform(post("/gatos")
                .session(titular.sessao())
                .with(csrf())
                .param("nome", "Pipoca")
                .param("especie", especie.name())
                .param("descricao", "Precisa de um ambiente tranquilo.")
                .param("contato", CONTATO)
                .param("autorizaContato", "true"))
            .andExpect(status().isSeeOther())
            .andExpect(redirectedUrl("/gatos/meus"));

        Gato salvo = gatoDAO.findAll().iterator().next();
        assertEquals(especie, salvo.getEspecie());
        assertEquals(DisponibilidadeGato.DISPONIVEL, salvo.getDisponibilidade());
        assertNull(salvo.getSexo());
        assertNull(salvo.getFaixaEtaria());
        assertEquals(titular.login(), salvo.getUsuario().getLoginNormalizado());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "TARTARUGA"})
    void recusaEspecieAusenteOuForaDasCategorias(String especie) throws Exception {
        MockHttpServletRequestBuilder pedido = post("/gatos")
            .session(autenticar("especie-invalida").sessao())
            .with(csrf())
            .param("nome", "Pipoca")
            .param("descricao", "Precisa de um ambiente tranquilo.")
            .param("contato", CONTATO)
            .param("autorizaContato", "true");
        if (especie != null) {
            pedido.param("especie", especie);
        }

        mockMvc.perform(pedido)
            .andExpect(status().isOk())
            .andExpect(view().name("gato/cadastro"))
            .andExpect(model().attributeHasFieldErrors("form", "especie"))
            .andExpect(content().string(containsString(">Outro animal</option>")));
        assertEquals(0, gatoDAO.count());
    }

    @Test
    void painelMostraEstadosEContatosSomenteDosAnunciosDoTitular() throws Exception {
        SessaoAutenticada titular = autenticar("dono-painel");
        SessaoAutenticada outraConta = autenticar("outro-painel");
        Usuario dono = usuarioPorLogin(titular.login());
        Long outroId = usuarioPorLogin(outraConta.login()).getId();
        String contatoPublicacao = "coelho-painel@example.invalid";
        String contatoOutraConta = "contato-alheio@example.invalid";

        Gato legado = new Gato("Gato legado", "Visível para o responsável.", dono);
        legado.setDataCadastro(LocalDateTime.of(2026, 11, 3, 10, 0));
        gatoDAO.save(legado);
        gatoService.cadastrar(dono.getId(), "Coelho do painel", EspecieAnimal.COELHO,
            "Anúncio do titular.", null, null, contatoPublicacao, true);
        gatoService.cadastrar(outroId, "Ave de outra conta", EspecieAnimal.AVE_DOMESTICA,
            "Anúncio de outra conta.", null, null, contatoOutraConta, true);

        mockMvc.perform(get("/gatos/meus").session(titular.sessao()))
            .andExpect(status().isOk())
            .andExpect(view().name("gato/lista"))
            .andExpect(header().string("Cache-Control", containsString("no-store")))
            .andExpect(content().string(containsString("Gato legado")))
            .andExpect(content().string(containsString("03/11/2026 10:00")))
            .andExpect(content().string(containsString("Indisponível")))
            .andExpect(content().string(containsString("Não autorizado")))
            .andExpect(content().string(containsString("Coelho do painel")))
            .andExpect(content().string(containsString(">Coelho</dd>")))
            .andExpect(content().string(containsString(">Disponível</span>")))
            .andExpect(content().string(containsString(">Autorizado</dd>")))
            .andExpect(content().string(containsString(contatoPublicacao)))
            .andExpect(content().string(not(containsString(contatoOutraConta))));

        mockMvc.perform(get("/gatos/meus").session(outraConta.sessao()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString(contatoOutraConta)))
            .andExpect(content().string(not(containsString(contatoPublicacao))))
            .andExpect(content().string(not(containsString("Gato legado"))));
    }

    @Test
    void formularioInvalidoNaoPersisteGatoENaoDevolveDadosInternos() throws Exception {
        MockHttpSession sessao = autenticar("invalido").sessao();

        mockMvc.perform(post("/gatos")
                .session(sessao)
                .with(csrf())
                .param("nome", "")
                .param("especie", "GATO")
                .param("descricao", "Descrição")
                .param("contato", CONTATO)
                .param("autorizaContato", "true"))
            .andExpect(status().isOk())
            .andExpect(view().name("gato/cadastro"))
            .andExpect(content().string(containsString("Informe o nome do animal.")))
            .andExpect(autorizacaoDesmarcada())
            .andExpect(content().string(not(containsString("name=\"usuarioId\""))));

        assertFalse(gatoDAO.findAll().iterator().hasNext());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  ", "\u00a0"})
    void postDiretoComContatoVazioNaoPersiste(String contato) throws Exception {
        MockHttpSession sessao = autenticar("contato").sessao();
        MockHttpServletRequestBuilder pedido = post("/gatos")
            .session(sessao)
            .with(csrf())
            .param("nome", "Luna")
            .param("especie", "GATO")
            .param("descricao", "Descrição")
            .param("autorizaContato", "true");
        if (contato != null) {
            pedido.param("contato", contato);
        }

        mockMvc.perform(pedido)
            .andExpect(status().isOk())
            .andExpect(view().name("gato/cadastro"))
            .andExpect(content().string(containsString("Informe um contato para o anúncio.")));
        assertEquals(0, gatoDAO.count());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"false"})
    void postDiretoSemAutorizacaoNaoUsaConsentimentoDoPerfil(String autorizacao) throws Exception {
        SessaoAutenticada autenticacao = autenticar("consentimento");
        Usuario dono = usuarioPorLogin(autenticacao.login());
        dono.setEmailContato("perfil@example.invalid");
        dono.setAutorizaEmail(true);
        usuarioDAO.save(dono);
        MockHttpServletRequestBuilder pedido = post("/gatos")
            .session(autenticacao.sessao())
            .with(csrf())
            .param("nome", "Luna")
            .param("especie", "GATO")
            .param("descricao", "Descrição")
            .param("contato", CONTATO);
        if (autorizacao != null) {
            pedido.param("autorizaContato", autorizacao);
        }

        mockMvc.perform(pedido)
            .andExpect(status().isOk())
            .andExpect(view().name("gato/cadastro"))
            .andExpect(content().string(containsString("Autorize o uso deste contato para publicar o anúncio.")));
        assertEquals(0, gatoDAO.count());
    }

    @Test
    void postSemCsrfERecusado() throws Exception {
        MockHttpSession sessao = autenticar("csrf").sessao();

        mockMvc.perform(post("/gatos")
                .session(sessao)
                .param("nome", "Luna")
                .param("especie", "GATO")
                .param("descricao", "Descrição")
                .param("contato", CONTATO)
                .param("autorizaContato", "true"))
            .andExpect(status().isForbidden());

        assertFalse(gatoDAO.findAll().iterator().hasNext());
    }

    @ParameterizedTest
    @EnumSource(DisponibilidadeGato.class)
    void titularEditaAnuncioDisponivelOuLegado(DisponibilidadeGato disponibilidade) throws Exception {
        SessaoAutenticada titular = autenticar("edicao");
        Gato anuncio = anuncioParaEdicao(titular, disponibilidade);
        Long id = anuncio.getId();
        Usuario outraConta = usuarioPorLogin(autenticar("outro-dono").login());
        Long responsavelOriginal = anuncio.getUsuario().getId();
        LocalDateTime dataOriginal = anuncio.getDataCadastro();
        String contatoOriginal = anuncio.getContato();
        boolean autorizacaoOriginal = anuncio.isAutorizaContato();

        mockMvc.perform(get("/gatos/meus").session(titular.sessao()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("/gatos/" + id + "/editar")));
        mockMvc.perform(get("/gatos/{id}/editar", id).session(titular.sessao()))
            .andExpect(status().isOk())
            .andExpect(view().name("gato/edicao"))
            .andExpect(content().string(containsString("value=\"Pipoca\"")))
            .andExpect(resposta -> assertTrue(HtmlUtils.htmlUnescape(resposta.getResponse().getContentAsString())
                .contains("Descrição anterior.")))
            .andExpect(content().string(containsString("name=\"_csrf\"")))
            .andExpect(content().string(not(containsString("name=\"contato\""))))
            .andExpect(content().string(not(containsString("name=\"autorizaContato\""))));

        mockMvc.perform(dadosDeEdicao(id, "Descrição revisada.").session(titular.sessao()).with(csrf())
                .param("id", "999999")
                .param("usuarioId", outraConta.getId().toString())
                .param("usuario.id", outraConta.getId().toString())
                .param("dataCadastro", "2000-01-01T00:00:00")
                .param("contato", "forjado@example.invalid")
                .param("autorizaContato", Boolean.toString(!autorizacaoOriginal))
                .param("disponibilidade", disponibilidade == DisponibilidadeGato.DISPONIVEL
                    ? "INDISPONIVEL" : "DISPONIVEL"))
            .andExpect(status().isSeeOther())
            .andExpect(redirectedUrl("/gatos/meus"));

        entityManager.flush();
        entityManager.clear();
        Gato editado = gatoDAO.findById(id).orElseThrow();
        assertEquals(id, editado.getId());
        assertEquals(responsavelOriginal, editado.getUsuario().getId());
        assertEquals(dataOriginal, editado.getDataCadastro());
        assertEquals(disponibilidade, editado.getDisponibilidade());
        assertEquals(contatoOriginal, editado.getContato());
        assertEquals(autorizacaoOriginal, editado.isAutorizaContato());
        assertEquals("Pipoca revisado", editado.getNome());
        assertEquals(EspecieAnimal.COELHO, editado.getEspecie());
        assertEquals("Descrição revisada.", editado.getDescricao());
        assertNull(editado.getFaixaEtaria());
        assertNull(editado.getSexo());
        assertEquals(1, gatoDAO.count());
    }

    @Test
    void edicaoDeOutraContaEIdInexistenteRecebem404() throws Exception {
        SessaoAutenticada titular = autenticar("dono-edicao");
        SessaoAutenticada outra = autenticar("outra-edicao");
        Long id = anuncioParaEdicao(titular, DisponibilidadeGato.DISPONIVEL).getId();

        mockMvc.perform(get("/gatos/{id}/editar", id).session(outra.sessao()))
            .andExpect(status().isNotFound());
        mockMvc.perform(dadosDeEdicao(id, "Alteração de outra conta.").session(outra.sessao()).with(csrf()))
            .andExpect(status().isNotFound());
        mockMvc.perform(dadosDeEdicao(id, "").session(outra.sessao()).with(csrf()))
            .andExpect(status().isNotFound());
        mockMvc.perform(get("/gatos/{id}/editar", Long.MAX_VALUE).session(titular.sessao()))
            .andExpect(status().isNotFound());
        assertDescricaoOriginal(id);
    }

    @Test
    void visitanteVaiAoLoginETitularSemCsrfNaoGrava() throws Exception {
        SessaoAutenticada titular = autenticar("csrf-edicao");
        Long id = anuncioParaEdicao(titular, DisponibilidadeGato.DISPONIVEL).getId();

        mockMvc.perform(get("/gatos/{id}/editar", id))
            .andExpect(status().is3xxRedirection())
            .andExpect(header().string("Location", "http://localhost/login"));
        mockMvc.perform(dadosDeEdicao(id, "Alteração sem CSRF.").session(titular.sessao()))
            .andExpect(status().isForbidden());
        assertDescricaoOriginal(id);
    }

    @Test
    void dadosInvalidosReexibemFormularioDoTitularSemGravar() throws Exception {
        SessaoAutenticada titular = autenticar("invalido-edicao");
        Long id = anuncioParaEdicao(titular, DisponibilidadeGato.DISPONIVEL).getId();

        mockMvc.perform(dadosDeEdicao(id, "").session(titular.sessao()).with(csrf()))
            .andExpect(status().isOk())
            .andExpect(view().name("gato/edicao"))
            .andExpect(model().attributeHasFieldErrors("form", "descricao"))
            .andExpect(content().string(containsString("Informe uma descrição.")));
        assertDescricaoOriginal(id);
    }

    private Gato anuncioParaEdicao(SessaoAutenticada titular, DisponibilidadeGato disponibilidade) {
        Gato anuncio = new Gato("Pipoca", "Descrição anterior.", usuarioPorLogin(titular.login()));
        anuncio.setDataCadastro(LocalDateTime.of(2026, 11, 3, 10, 0, 0, 123_456_000));
        anuncio.setFaixaEtaria(FaixaEtaria.ADULTO);
        anuncio.setSexo(SexoGato.FEMEA);
        if (disponibilidade == DisponibilidadeGato.DISPONIVEL) {
            anuncio.definirContato(CONTATO, true);
            anuncio.setDisponibilidade(disponibilidade);
        }
        return gatoDAO.save(anuncio);
    }

    private MockHttpServletRequestBuilder dadosDeEdicao(Long id, String descricao) {
        return post("/gatos/{id}/editar", id)
            .param("nome", "Pipoca revisado")
            .param("descricao", descricao)
            .param("especie", "COELHO")
            .param("faixaEtaria", "")
            .param("sexo", "");
    }

    private void assertDescricaoOriginal(Long id) {
        entityManager.flush();
        entityManager.clear();
        assertEquals("Descrição anterior.", gatoDAO.findById(id).orElseThrow().getDescricao());
    }

    private ResultMatcher autorizacaoDesmarcada() {
        return resultado -> {
            var campo = CAMPO_AUTORIZACAO.matcher(resultado.getResponse().getContentAsString());
            assertTrue(campo.find(), "A caixa de autorização deve aparecer no formulário.");
            assertFalse(campo.group().contains(" checked"), "A caixa de autorização deve estar desmarcada.");
        };
    }

    private SessaoAutenticada autenticar(String sufixo) throws Exception {
        String login = loginUnico(sufixo);
        criarUsuario(login);
        MvcResult resultado = mockMvc.perform(post("/login")
                .with(csrf())
                .param("username", login)
                .param("password", "senha-forte-123"))
            .andExpect(status().is3xxRedirection())
            .andReturn();
        assertTrue(resultado.getRequest().getSession(false) instanceof MockHttpSession);
        return new SessaoAutenticada(login, (MockHttpSession) resultado.getRequest().getSession(false));
    }

    private void criarUsuario(String login) {
        usuarioService.cadastrar("Pessoa de teste", login, "senha-forte-123");
    }

    private String loginUnico(String sufixo) {
        return "gato-" + sufixo + "-" + UUID.randomUUID().toString().replace("-", "");
    }

    private Usuario usuarioPorLogin(String login) {
        return usuarioDAO.findByLoginNormalizado(LoginCanonico.normalizar(login)).orElseThrow();
    }

    private record SessaoAutenticada(String login, MockHttpSession sessao) {
    }

}
