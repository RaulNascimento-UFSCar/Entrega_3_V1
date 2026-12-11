package br.ufscar.dc.dsw.controller;

import br.ufscar.dc.dsw.dao.IGatoDAO;
import br.ufscar.dc.dsw.dao.IUsuarioDAO;
import br.ufscar.dc.dsw.domain.DisponibilidadeGato;
import br.ufscar.dc.dsw.domain.EspecieAnimal;
import br.ufscar.dc.dsw.domain.FaixaEtaria;
import br.ufscar.dc.dsw.domain.Gato;
import br.ufscar.dc.dsw.domain.SexoGato;
import br.ufscar.dc.dsw.domain.Usuario;
import br.ufscar.dc.dsw.service.spec.IGatoService;
import br.ufscar.dc.dsw.service.spec.IUsuarioService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.springframework.mock.web.MockMultipartFile;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CatalogoMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IUsuarioDAO usuarioDAO;

    @Autowired
    private IGatoDAO gatoDAO;

    @Autowired
    private IUsuarioService usuarioService;

    @Autowired
    private IGatoService gatoService;

    @Test
    void homeMostraGatosDisponiveisETextoDeListaVazia() throws Exception {
        Long donoId = criarDono("home");
        salvarAnuncioPublicado(donoId, "Mingau público", "Procura uma família.");

        mockMvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(view().name("home"))
            .andExpect(content().string(containsString("Mingau público")))
            .andExpect(content().string(containsString("Conhecer este animal")));
    }

    @Test
    void homeNaoListaGatoIndisponivel() throws Exception {
        Long donoId = criarDono("indisponivel");
        salvarAnuncioLegado(donoId, "Gato pausado");

        mockMvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(content().string(not(containsString("Gato pausado"))))
            .andExpect(content().string(containsString("Ainda não há animais disponíveis")));
    }

    @Test
    void detalhePublicoIdentificaResponsavelMasNaoExpoeLoginHashNemEmail() throws Exception {
        Long donoId = criarDono("detalhe");
        Usuario dono = usuarioDAO.findById(donoId).orElseThrow();
        dono.setEmailContato("contato-privado@example.org");
        dono.setAutorizaEmail(true);
        usuarioDAO.save(dono);
        String descricao = "Descrição pública do animal. " + "Texto completo. ".repeat(10) + "Final da ficha.";
        Gato gato = publicar(donoId, "Luna pública", EspecieAnimal.COELHO, descricao, SexoGato.FEMEA, FaixaEtaria.ADULTO);

        mockMvc.perform(get("/gatos/{id}", gato.getId()))
            .andExpect(status().isOk())
            .andExpect(view().name("gato/detalhe"))
            .andExpect(content().string(containsString("Luna pública")))
            .andExpect(content().string(containsString(">Coelho</dd>")))
            .andExpect(content().string(containsString(">Fêmea</dd>")))
            .andExpect(content().string(containsString(">Adulto</dd>")))
            .andExpect(content().string(containsString("Disponível para adoção")))
            .andExpect(content().string(containsString("Final da ficha.")))
            .andExpect(content().string(containsString("Responsável detalhe")))
            .andExpect(content().string(not(containsString("contato-privado@example.org"))))
            .andExpect(content().string(not(containsString("contato-anuncio@example.invalid"))))
            .andExpect(content().string(not(containsString("senhaHash"))))
            .andExpect(content().string(not(containsString("loginNormalizado"))));
    }

    @Test
    void descricaoComHtmlEExibidaComoTextoEscapado() throws Exception {
        Long donoId = criarDono("xss");
        Gato gato = salvarAnuncioPublicado(donoId, "Gato XSS", "<script>alert('x')</script>");

        mockMvc.perform(get("/gatos/{id}", gato.getId()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("&lt;script&gt;")))
            .andExpect(content().string(not(containsString("<script>alert('x')</script>"))));
    }

    @Test
    void detalheIndisponivelOuInexistenteRetorna404() throws Exception {
        Long donoId = criarDono("nao-encontrado");
        Gato gato = salvarAnuncioLegado(donoId, "Gato sem anúncio");
        mockMvc.perform(get("/gatos/{id}", gato.getId()))
            .andExpect(status().isNotFound())
            .andExpect(content().string(containsString("Este anúncio está indisponível.")));
        mockMvc.perform(get("/gatos/{id}", Long.MAX_VALUE))
            .andExpect(status().isNotFound())
            .andExpect(content().string(containsString("Este anúncio está indisponível.")));
    }

    @Test
    void detalhePublicoNaoLiberaRotasPrivadasDeGerenciamento() throws Exception {
        mockMvc.perform(get("/gatos/meus"))
            .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/gatos/novo"))
            .andExpect(status().is3xxRedirection());
    }

    @Test
    void catalogoOrdenaPorRecenciaEExibeResumoECaracteristicasConhecidas() throws Exception {
        Long dono = criarDono("ordem");
        Gato antigo = salvarAnuncioPublicado(dono, "Ordem antiguidade", "Descrição de teste.");
        antigo.setDataCadastro(LocalDateTime.of(2026, 10, 3, 10, 0));
        LocalDateTime recente = LocalDateTime.of(2026, 11, 3, 10, 0);
        Gato primeiroDaData = salvarAnuncioPublicado(dono, "Primeiro na mesma data", "Descrição de teste.");
        primeiroDaData.setDataCadastro(recente);
        Gato ultimoDaData = publicar(dono, "Último na mesma data", EspecieAnimal.AVE_DOMESTICA,
            "a".repeat(150) + " Trecho exclusivo do detalhe.", SexoGato.FEMEA, FaixaEtaria.IDOSO);
        ultimoDaData.setDataCadastro(recente);

        mockMvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(content().string(stringContainsInOrder("Último na mesma data", "Primeiro na mesma data",
                "Ordem antiguidade")))
            .andExpect(content().string(containsString(">Ave doméstica</li>")))
            .andExpect(content().string(containsString(">Fêmea</li>")))
            .andExpect(content().string(containsString(">Idoso</li>")))
            .andExpect(content().string(containsString("a".repeat(150) + "…")))
            .andExpect(content().string(not(containsString("Trecho exclusivo do detalhe."))))
            .andExpect(content().string(not(containsString("contato-anuncio@example.invalid"))));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void pesquisaCombinaNomeEspecieSexoEFaixaSemExibirIndisponiveis(boolean autenticado) throws Exception {
        Long dono = criarDono("filtros");
        publicar(dono, "Pérola escolhida", EspecieAnimal.COELHO, "Descrição.", SexoGato.FEMEA, FaixaEtaria.ADULTO);
        publicar(dono, "Pérola de outra espécie", EspecieAnimal.GATO, "Descrição.", SexoGato.FEMEA, FaixaEtaria.ADULTO);
        publicar(dono, "Pérola de outro sexo", EspecieAnimal.COELHO, "Descrição.", SexoGato.MACHO, FaixaEtaria.ADULTO);
        publicar(dono, "Pérola de outra idade", EspecieAnimal.COELHO, "Descrição.", SexoGato.FEMEA, FaixaEtaria.FILHOTE);
        publicar(dono, "Pérola sem características", EspecieAnimal.COELHO, "Descrição.", null, null);
        publicar(dono, "Mingau fora do nome", EspecieAnimal.COELHO, "Descrição.", SexoGato.FEMEA, FaixaEtaria.ADULTO);
        Gato retirado = publicar(dono, "Pérola retirada", EspecieAnimal.COELHO, "Descrição.", SexoGato.FEMEA, FaixaEtaria.ADULTO);
        retirado.setDisponibilidade(DisponibilidadeGato.INDISPONIVEL);

        MockHttpServletRequestBuilder pesquisa = get("/")
            .param("nome", "  PÉROLA  ").param("especie", "COELHO").param("sexo", "FEMEA").param("faixaEtaria", "ADULTO");
        MockHttpSession sessao = autenticado ? entrar(usuarioDAO.findById(dono).orElseThrow().getLoginNormalizado()) : null;
        if (sessao != null) {
            pesquisa.session(sessao);
        }

        mockMvc.perform(pesquisa)
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Pérola escolhida")))
            .andExpect(content().string(containsString("value=\"COELHO\" selected")))
            .andExpect(content().string(not(containsString("Pérola de outra espécie"))))
            .andExpect(content().string(not(containsString("Pérola de outro sexo"))))
            .andExpect(content().string(not(containsString("Pérola de outra idade"))))
            .andExpect(content().string(not(containsString("Pérola sem características"))))
            .andExpect(content().string(not(containsString("Mingau fora do nome"))))
            .andExpect(content().string(not(containsString("Pérola retirada"))));

        MockHttpServletRequestBuilder semResultados = get("/").param("nome", "Pérola retirada");
        if (sessao != null) {
            semResultados.session(sessao);
        }
        mockMvc.perform(semResultados)
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Nenhum animal atende aos critérios da pesquisa")));
    }

    @Test
    void filtrosIndividuaisEBuscaLiteralComPontuacao() throws Exception {
        Long dono = criarDono("literal");
        publicar(dono, "Nome %_ literal", EspecieAnimal.GATO, "Descrição.", SexoGato.FEMEA, FaixaEtaria.ADULTO);
        publicar(dono, "Nome ab literal", EspecieAnimal.CAO, "Descrição.", SexoGato.MACHO, FaixaEtaria.IDOSO);
        mockMvc.perform(get("/").param("nome", "%_"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Nome %_ literal")))
            .andExpect(content().string(not(containsString("Nome ab literal"))));

        mockMvc.perform(get("/").param("especie", "CAO"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Nome ab literal")))
            .andExpect(content().string(not(containsString("Nome %_ literal"))));
        mockMvc.perform(get("/").param("sexo", "MACHO"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Nome ab literal")))
            .andExpect(content().string(not(containsString("Nome %_ literal"))));
        mockMvc.perform(get("/").param("faixaEtaria", "IDOSO"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Nome ab literal")))
            .andExpect(content().string(not(containsString("Nome %_ literal"))));
    }

    @Test
    void especieInvalidaENomeLongoSaoRecusados() throws Exception {
        Long dono = criarDono("invalido");
        salvarAnuncioPublicado(dono, "Anúncio fora da pesquisa inválida", "Descrição.");
        mockMvc.perform(get("/").param("especie", "INVALIDA").param("nome", "x".repeat(81)))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Selecione uma das espécies disponíveis.")))
            .andExpect(content().string(containsString("O nome pesquisado pode ter até 80 caracteres.")))
            .andExpect(content().string(not(containsString("Anúncio fora da pesquisa inválida"))));
    }

    @Test
    void mostraOcupacaoPublicaEPaineisSomenteDaContaAutenticada() throws Exception {
        Long dono = criarDono("tutor");
        Long pessoa = criarDono("adotante");
        Long outro = criarDono("terceiro");
        Long id = salvarAnuncioPublicado(dono, "Lua dos testes", "Gata adulta.").getId();
        MockHttpSession sessaoPessoa = entrar(usuarioDAO.findById(pessoa).orElseThrow().getLoginNormalizado());
        MockHttpSession sessaoDono = entrar(usuarioDAO.findById(dono).orElseThrow().getLoginNormalizado());
        String recebidos = "/gatos/" + id + "/interesses/recebidos";

        mockMvc.perform(get("/interesses/meus")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get(recebidos)).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/gatos/{id}", id))
            .andExpect(content().string(containsString("Vagas restantes: 3")));
        mockMvc.perform(post("/gatos/{id}/interesse", id).session(sessaoPessoa).with(csrf()))
            .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/gatos/{id}", id))
            .andExpect(content().string(containsString("Interesses ativos: 1")))
            .andExpect(content().string(containsString("Vagas restantes: 2")))
            .andExpect(content().string(not(containsString("Responsável adotante"))));
        mockMvc.perform(get("/interesses/meus").session(sessaoPessoa))
            .andExpect(content().string(containsString("Lua dos testes")))
            .andExpect(content().string(containsString(">Ativa<")));
        mockMvc.perform(get(recebidos).session(sessaoDono))
            .andExpect(content().string(containsString("Responsável adotante")));
        mockMvc.perform(get(recebidos).session(sessaoPessoa)).andExpect(status().isNotFound());
        mockMvc.perform(get("/interesses/meus").session(entrar(
                usuarioDAO.findById(outro).orElseThrow().getLoginNormalizado())))
            .andExpect(content().string(not(containsString("Lua dos testes"))));
    }

    @Autowired
    private br.ufscar.dc.dsw.dao.IInteresseDAO interesses;

    @Test
    void cancelamentoProtegidoLiberaSomenteAVagaDoPedidoOriginal() throws Exception {
        Long dono = criarDono("titular");
        Long id = salvarAnuncioPublicado(dono, "Lua", "Gata adulta.").getId();
        Long pessoa = criarDono("pessoa");
        Long outra = criarDono("outra");
        var titular = entrar(usuarioDAO.findById(pessoa).orElseThrow().getLoginNormalizado());
        var terceira = entrar(usuarioDAO.findById(outra).orElseThrow().getLoginNormalizado());
        var confirmar = "/gatos/" + id + "/interesse";
        mockMvc.perform(post(confirmar).session(titular).with(csrf())).andExpect(status().is3xxRedirection());
        var cancelar = "/interesses/" + interesses.daConta(pessoa).get(0).getId() + "/cancelar";
        mockMvc.perform(post(cancelar).session(titular)).andExpect(status().isForbidden());
        mockMvc.perform(post(cancelar).session(terceira).with(csrf())).andExpect(status().isNotFound());
        mockMvc.perform(get(cancelar).session(titular)).andExpect(status().isMethodNotAllowed());
        org.junit.jupiter.api.Assertions.assertEquals(1L, interesses.countByGato_IdAndEncerradoEmIsNull(id));
        mockMvc.perform(post(cancelar).session(titular).with(csrf())).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/gatos/{id}", id)).andExpect(content().string(containsString("Vagas restantes: 3")));
        mockMvc.perform(get("/interesses/meus").session(titular))
                .andExpect(content().string(containsString(">Encerrada<")));
        mockMvc.perform(post(confirmar).session(terceira).with(csrf())).andExpect(status().is3xxRedirection());
        mockMvc.perform(post(confirmar).session(titular).with(csrf())).andExpect(status().is3xxRedirection());
        mockMvc.perform(post(cancelar).session(titular).with(csrf())).andExpect(status().is3xxRedirection());
        org.junit.jupiter.api.Assertions.assertEquals(2L, interesses.countByGato_IdAndEncerradoEmIsNull(id));
    }

    @Test
    void contatoSoApareceNaConsultaPrivadaEnquantoInteresseEstaAtivo() throws Exception {
        Long dono = criarDono("dono-contato");
        Long interessado = criarDono("interessado");
        Long terceiro = criarDono("terceiro-contato");
        Long id = salvarAnuncioPublicado(dono, "Lua", "Gata adulta.").getId();
        var sessao = entrar(usuarioDAO.findById(interessado).orElseThrow().getLoginNormalizado());
        var outra = entrar(usuarioDAO.findById(terceiro).orElseThrow().getLoginNormalizado());
        mockMvc.perform(post("/gatos/{id}/interesse", id).session(sessao).with(csrf()))
                .andExpect(status().is3xxRedirection());
        Long pedido = interesses.daConta(interessado).get(0).getId();
        String url = "/interesses/" + pedido + "/contato";
        String contato = "contato-anuncio@example.invalid";
        mockMvc.perform(get(url)).andExpect(status().is3xxRedirection())
                .andExpect(content().string(not(containsString(contato))));
        mockMvc.perform(get(url).session(outra)).andExpect(status().isNotFound())
                .andExpect(content().string(not(containsString(contato))));
        mockMvc.perform(get(url).session(sessao)).andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Cache-Control", "private, no-store"))
                .andExpect(content().string(containsString(contato)));
        mockMvc.perform(post("/interesses/{id}/cancelar", pedido).session(sessao).with(csrf()));
        mockMvc.perform(get(url).session(sessao)).andExpect(status().isNotFound())
                .andExpect(content().string(not(containsString(contato))));
    }

    @Test
    void retirarERepublicarMantemEncerradoOInteresseAnterior() throws Exception {
        Long dono = criarDono("retirar");
        Long pessoa = criarDono("candidato");
        Long id = salvarAnuncioPublicado(dono, "Lua", "Gata adulta.").getId();
        var titular = entrar(usuarioDAO.findById(dono).orElseThrow().getLoginNormalizado());
        var candidato = entrar(usuarioDAO.findById(pessoa).orElseThrow().getLoginNormalizado());
        String url = "/gatos/" + id + "/disponibilidade";
        mockMvc.perform(post("/gatos/{id}/interesse", id).session(candidato).with(csrf()));
        Long pedido = interesses.daConta(pessoa).get(0).getId();
        mockMvc.perform(post(url).session(candidato).with(csrf()).param("destino", "INDISPONIVEL"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post(url).session(titular).param("destino", "INDISPONIVEL"))
                .andExpect(status().isForbidden());
        for (int vez = 0; vez < 2; vez++) {
            mockMvc.perform(post(url).session(titular).with(csrf()).param("destino", "INDISPONIVEL"))
                    .andExpect(status().is3xxRedirection());
        }
        mockMvc.perform(get("/gatos/{id}", id)).andExpect(status().isNotFound());
        mockMvc.perform(get("/interesses/{id}/contato", pedido).session(candidato)).andExpect(status().isNotFound());
        mockMvc.perform(post(url).session(titular).with(csrf()).param("destino", "DISPONIVEL"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/gatos/{id}", id)).andExpect(content().string(containsString("Vagas restantes: 3")));
        mockMvc.perform(get("/interesses/{id}/contato", pedido).session(candidato)).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"REVOGAR", "REMOVER"})
    void trocarContatoExigeNovoConsentimentoERetiradaEncerraAcesso(String acao) throws Exception {
        Long dono = criarDono("dono");
        Long pessoa = criarDono("pessoa");
        Long id = salvarAnuncioPublicado(dono, "Lua", "Gata adulta.").getId();
        var titular = entrar(usuarioDAO.findById(dono).orElseThrow().getLoginNormalizado());
        var candidato = entrar(usuarioDAO.findById(pessoa).orElseThrow().getLoginNormalizado());
        String editar = "/gatos/" + id + "/contato";
        String novo = "novo@example.invalid";
        mockMvc.perform(post("/gatos/{id}/interesse", id).session(candidato).with(csrf()));
        String consulta = "/interesses/" + interesses.daConta(pessoa).get(0).getId() + "/contato";
        mockMvc.perform(post(editar).session(titular).with(csrf()).param("acao", "SALVAR").param("contato", novo));
        mockMvc.perform(get(consulta).session(candidato))
                .andExpect(content().string(containsString("contato-anuncio@example.invalid")));
        mockMvc.perform(post(editar).session(titular).with(csrf()).param("acao", "SALVAR")
                .param("contato", novo).param("autorizado", "true"));
        mockMvc.perform(get(consulta).session(candidato)).andExpect(content().string(containsString(novo)))
                .andExpect(content().string(not(containsString("contato-anuncio@example.invalid"))));
        mockMvc.perform(post(editar).session(titular).with(csrf()).param("acao", acao));
        Gato retirado = gatoDAO.findById(id).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(acao.equals("REMOVER") ? null : novo, retirado.getContato());
        org.junit.jupiter.api.Assertions.assertFalse(retirado.isAutorizaContato());
        org.junit.jupiter.api.Assertions.assertEquals(0L, interesses.countByGato_IdAndEncerradoEmIsNull(id));
        mockMvc.perform(get("/gatos/{id}", id)).andExpect(status().isNotFound());
        mockMvc.perform(get(consulta).session(candidato)).andExpect(status().isNotFound())
                .andExpect(content().string(not(containsString(novo))));
    }

    @Test
    void fotoSomentePodeSerAlteradaPeloTitularComCsrf() throws Exception {
        Long dono = criarDono("foto");
        Long outro = criarDono("leitor");
        Long id = salvarAnuncioPublicado(dono, "Lua", "Gata adulta.").getId();
        var titular = entrar(usuarioDAO.findById(dono).orElseThrow().getLoginNormalizado());
        var leitor = entrar(usuarioDAO.findById(outro).orElseThrow().getLoginNormalizado());
        String foto = "/gatos/" + id + "/foto";
        var original = fotoDeTeste(0);
        var substituta = fotoDeTeste(0xffffff);

        mockMvc.perform(multipart(foto).file(original).session(titular).with(csrf()))
                .andExpect(status().is3xxRedirection());
        byte[] antes = mockMvc.perform(get(foto)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertTrue(antes.length > 0);
        mockMvc.perform(multipart(foto).file(substituta).session(leitor).with(csrf()))
                .andExpect(status().isNotFound());
        mockMvc.perform(multipart(foto).file(substituta).session(titular))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(foto + "/remover").session(leitor).with(csrf()))
                .andExpect(status().isNotFound());
        mockMvc.perform(post(foto + "/remover").session(titular).with(csrf().useInvalidToken()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(foto + "/remover").session(titular)).andExpect(status().isMethodNotAllowed());
        mockMvc.perform(get(foto)).andExpect(status().isOk()).andExpect(content().bytes(antes));
        mockMvc.perform(post(foto + "/remover").session(titular).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get(foto)).andExpect(status().isNotFound());
    }

    @Test
    void exclusaoDoTitularExigeConfirmacaoERemoveDependencias() throws Exception {
        Long dono = criarDono("exclusao");
        Long outro = criarDono("interessado");
        Long id = salvarAnuncioPublicado(dono, "Lua especial", "Gata adulta.").getId();
        var titular = entrar(usuarioDAO.findById(dono).orElseThrow().getLoginNormalizado());
        var leitor = entrar(usuarioDAO.findById(outro).orElseThrow().getLoginNormalizado());
        String base = "/gatos/" + id;
        String excluir = base + "/excluir";
        mockMvc.perform(multipart(base + "/foto").file(fotoDeTeste(0)).session(titular).with(csrf()))
            .andExpect(status().is3xxRedirection());
        mockMvc.perform(post(base + "/interesse").session(leitor).with(csrf()))
            .andExpect(status().is3xxRedirection());
        assertFalse(interesses.daConta(outro).isEmpty());
        mockMvc.perform(get(excluir).session(titular)).andExpect(status().isMethodNotAllowed());
        mockMvc.perform(post(excluir).session(titular).param("confirmado", "true")).andExpect(status().isForbidden());
        mockMvc.perform(post(excluir).session(leitor).with(csrf()).param("confirmado", "true")).andExpect(status().isNotFound());
        mockMvc.perform(post(excluir).session(titular).with(csrf())).andExpect(status().is3xxRedirection());
        mockMvc.perform(get(base + "/foto")).andExpect(status().isOk());
        mockMvc.perform(post(excluir).session(titular).with(csrf()).param("confirmado", "true")).andExpect(status().isSeeOther());
        assertTrue(interesses.daConta(outro).isEmpty());
        mockMvc.perform(get(base)).andExpect(status().isNotFound());
        mockMvc.perform(get(base + "/foto")).andExpect(status().isNotFound());
        mockMvc.perform(get("/")).andExpect(content().string(not(containsString("Lua especial"))));
        mockMvc.perform(get("/gatos/meus").session(titular)).andExpect(content().string(not(containsString("Lua especial"))));
    }

    @Autowired
    private org.springframework.transaction.PlatformTransactionManager transacoes;

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;

    @Test
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void falhaDePersistenciaReverteExclusaoCompleta() throws Exception {
        Long dono = criarDono("rollback");
        Long outro = criarDono("pedido");
        Long id = salvarAnuncioPublicado(dono, "Lua rollback", "Gata adulta.").getId();
        String base = "/gatos/" + id;
        try {
            var titular = entrar(usuarioDAO.findById(dono).orElseThrow().getLoginNormalizado());
            var leitor = entrar(usuarioDAO.findById(outro).orElseThrow().getLoginNormalizado());
            mockMvc.perform(multipart(base + "/foto").file(fotoDeTeste(0)).session(titular).with(csrf()))
                .andExpect(status().is3xxRedirection());
            mockMvc.perform(post(base + "/interesse").session(leitor).with(csrf()))
                .andExpect(status().is3xxRedirection());
            var transacao = new org.springframework.transaction.support.TransactionTemplate(transacoes);
            assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () ->
                transacao.executeWithoutResult(tx -> {
                    gatoService.excluir(dono, id);
                    // Força uma violação de chave primária na mesma transação.
                    jdbc.update("insert into usuario select * from usuario where id = ?", dono);
                }));
            assertTrue(gatoDAO.existsById(id));
            mockMvc.perform(get(base + "/foto")).andExpect(status().isOk());
            assertEquals(1, interesses.daConta(outro).size());
        } finally {
            if (gatoDAO.existsById(id)) gatoService.excluir(dono, id);
            usuarioDAO.deleteById(outro);
            usuarioDAO.deleteById(dono);
        }
    }

    @Test
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void excluirContaProtegeAnunciosELiberaVagaDoInteressado() throws Exception {
        Long dono = criarDono("excluir");
        Long pessoa = criarDono("candidato");
        Long id = salvarAnuncioPublicado(dono, "Lua", "Gata adulta.").getId();
        String login = usuarioDAO.findById(pessoa).orElseThrow().getLoginNormalizado();
        try {
            var titular = entrar(usuarioDAO.findById(dono).orElseThrow().getLoginNormalizado());
            var candidato = entrar(login);
            var outraSessao = entrar(login);
            for (DisponibilidadeGato estado : java.util.List.of(DisponibilidadeGato.INDISPONIVEL, DisponibilidadeGato.DISPONIVEL)) {
                gatoService.definirDisponibilidade(dono, id, estado);
                mockMvc.perform(post("/perfil/excluir").session(titular).with(csrf())
                    .param("senhaAtual", "senha-forte-123").param("confirmado", "true")).andExpect(status().isConflict());
                assertTrue(usuarioDAO.existsById(dono));
                assertTrue(gatoDAO.existsById(id));
            }
            mockMvc.perform(post("/gatos/{id}/interesse", id).session(candidato).with(csrf()))
                .andExpect(status().is3xxRedirection());
            mockMvc.perform(post("/perfil/excluir").session(candidato)
                .param("senhaAtual", "senha-forte-123").param("confirmado", "true")).andExpect(status().isForbidden());
            mockMvc.perform(post("/perfil/excluir").session(candidato).with(csrf()).param("senhaAtual", "senha-forte-123"))
                .andExpect(content().string(containsString("Confirme que deseja excluir")));
            mockMvc.perform(post("/perfil/excluir").session(candidato).with(csrf())
                .param("senhaAtual", "errada").param("confirmado", "true"))
                .andExpect(content().string(containsString("senha atual está incorreta")));
            assertEquals(1L, interesses.countByGato_IdAndEncerradoEmIsNull(id));
            mockMvc.perform(post("/perfil/excluir").session(candidato).with(csrf()).param("usuarioId", dono.toString())
                .param("senhaAtual", "senha-forte-123").param("confirmado", "true")).andExpect(status().isSeeOther());
            assertFalse(usuarioDAO.existsById(pessoa));
            assertTrue(candidato.isInvalid());
            mockMvc.perform(get("/perfil").session(outraSessao)).andExpect(status().is3xxRedirection());
            assertEquals(0L, interesses.countByGato_IdAndEncerradoEmIsNull(id));
            assertTrue(gatoDAO.existsById(id));
            mockMvc.perform(get("/perfil").session(titular)).andExpect(status().isOk());
        } finally {
            if (gatoDAO.existsById(id)) gatoService.excluir(dono, id);
            usuarioDAO.deleteById(dono);
            if (usuarioDAO.existsById(pessoa)) usuarioDAO.deleteById(pessoa);
        }
    }

    @Autowired
    private jakarta.persistence.EntityManager entidadesModeracao;

    @Test
    void moderacaoExigePapelDoBancoEExibeAnunciosNosDoisEstados() throws Exception {
        Long dono = criarDono("pessoa");
        Long admin = criarDono("moderador");
        String login = usuarioDAO.findById(dono).orElseThrow().getLoginNormalizado();
        String loginAdmin = usuarioDAO.findById(admin).orElseThrow().getLoginNormalizado();
        salvarAnuncioPublicado(dono, "Animal visível", "Descrição");
        Long retirado = salvarAnuncioPublicado(dono, "Animal retirado", "Descrição").getId();
        gatoService.definirDisponibilidade(dono, retirado, DisponibilidadeGato.INDISPONIVEL);
        entidadesModeracao.flush();
        jdbc.update("update usuario set administrador = true where id = ?", admin);
        entidadesModeracao.clear();
        mockMvc.perform(get("/admin")).andExpect(status().is3xxRedirection());
        var comum = entrar(login);
        mockMvc.perform(post("/perfil").session(comum).with(csrf()).param("nomeExibicao", "Pessoa")
                .param("login", login).param("administrador", "true")).andExpect(status().is3xxRedirection());
        entidadesModeracao.clear();
        assertFalse(usuarioDAO.findById(dono).orElseThrow().isAdministrador());
        mockMvc.perform(get("/admin").session(comum)).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin").session(entrar(loginAdmin))).andExpect(status().isOk())
            .andExpect(content().string(containsString("Pessoa")))
            .andExpect(content().string(containsString("Animal visível")))
            .andExpect(content().string(containsString("Animal retirado")))
            .andExpect(content().string(not(containsString("contato-anuncio@example.invalid"))));
    }

    private MockMultipartFile fotoDeTeste(int cor) throws Exception {
        var imagem = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        imagem.setRGB(0, 0, cor);
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(imagem, "png", bytes);
        return new MockMultipartFile("arquivo", "foto.png", "image/png", bytes.toByteArray());
    }

    @ParameterizedTest
    @ValueSource(strings = {"SALVAR", "REVOGAR", "REMOVER"})
    void contatoProtegidoPreservaAnuncioESolicitacao(String acao) throws Exception {
        Long dono = criarDono("anuncio");
        Long outro = criarDono("interessado");
        Long id = salvarAnuncioPublicado(dono, "Lua", "Gata adulta.").getId();
        var titular = entrar(usuarioDAO.findById(dono).orElseThrow().getLoginNormalizado());
        var candidato = entrar(usuarioDAO.findById(outro).orElseThrow().getLoginNormalizado());
        String base = "/gatos/" + id;
        mockMvc.perform(get(base + "/interesse").session(candidato)).andExpect(status().isOk());
        mockMvc.perform(post(base + "/interesse").session(candidato)).andExpect(status().isForbidden());
        assertEquals(0L, interesses.countByGato_IdAndEncerradoEmIsNull(id));
        mockMvc.perform(post(base + "/interesse").session(candidato).with(csrf()))
                .andExpect(status().is3xxRedirection());
        String contatoOriginal = gatoDAO.findById(id).orElseThrow().getContato();
        String url = base + "/contato";
        mockMvc.perform(post(url).session(candidato).with(csrf()).param("acao", acao)
                        .param("contato", "novo@example.invalid").param("autorizado", "true"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post(url).session(titular).param("acao", acao)
                        .param("contato", "novo@example.invalid").param("autorizado", "true"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(url).session(titular)).andExpect(status().isMethodNotAllowed());
        Gato atual = gatoDAO.findById(id).orElseThrow();
        assertEquals(contatoOriginal, atual.getContato());
        assertTrue(atual.isAutorizaContato());
        assertEquals(DisponibilidadeGato.DISPONIVEL, atual.getDisponibilidade());
        assertEquals(1L, interesses.countByGato_IdAndEncerradoEmIsNull(id));
    }

    private MockHttpSession entrar(String login) throws Exception {
        return (MockHttpSession) mockMvc.perform(post("/login").with(csrf())
                .param("username", login).param("password", "senha-forte-123"))
            .andExpect(status().is3xxRedirection())
            .andReturn().getRequest().getSession(false);
    }

    private Gato publicar(Long dono, String nome, EspecieAnimal especie, String descricao,
                          SexoGato sexo, FaixaEtaria faixaEtaria) {
        return gatoService.cadastrar(dono, nome, especie, descricao, faixaEtaria, sexo,
            "contato-anuncio@example.invalid", true);
    }

    private Gato salvarAnuncioPublicado(Long donoId, String nome, String descricao) {
        return publicar(donoId, nome, EspecieAnimal.GATO, descricao, null, null);
    }

    private Gato salvarAnuncioLegado(Long donoId, String nome) {
        Usuario dono = usuarioDAO.findById(donoId).orElseThrow();
        Gato gato = new Gato(nome, "Anúncio legado indisponível.", dono);
        gato.setDataCadastro(LocalDateTime.of(2026, 11, 3, 10, 0));
        return gatoDAO.save(gato);
    }

    private Long criarDono(String contexto) {
        String login = "catalogo-" + contexto + "-" + UUID.randomUUID().toString().replace("-", "");
        usuarioService.cadastrar("Responsável " + contexto, login, "senha-forte-123");
        Usuario dono = usuarioDAO.findByLoginNormalizado(login).orElseThrow();
        return dono.getId();
    }
}
