package br.ufscar.dc.dsw.controller;

import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EstruturaMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void homePublicaAbreSemAutenticacao() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(view().name("home"));
    }

    @Test
    void paginaLoginAbreSemAutenticacao() throws Exception {
        mockMvc.perform(get("/login"))
            .andExpect(status().isOk())
            .andExpect(view().name("login"));
    }

    @Test
    void recursoCssEstaDisponivel() throws Exception {
        mockMvc.perform(get("/css/style.css"))
            .andExpect(status().isOk());
    }

    @Test
    void paginaPrivadaEncaminhaVisitanteAoLogin() throws Exception {
        mockMvc.perform(get("/gatos/meus"))
            .andExpect(status().is3xxRedirection());
    }

    @Test
    void erro404MantemStatusEApresentaMensagemSimples() throws Exception {
        mockMvc.perform(get("/error").requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 404))
            .andExpect(status().isNotFound())
            .andExpect(view().name("error"))
            .andExpect(model().attribute("status", 404))
            .andExpect(content().string(containsString("não foi encontrada")))
            .andExpect(content().string(not(containsString("TemplateInputException"))));
    }

    @Test
    void erro500NaoRevelaDetalhesInternos() throws Exception {
        mockMvc.perform(get("/error").requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 500))
            .andExpect(status().isInternalServerError())
            .andExpect(view().name("error"))
            .andExpect(model().attribute("status", 500))
            .andExpect(content().string(containsString("Ocorreu um erro ao processar sua solicitação.")))
            .andExpect(content().string(not(containsString("Exception"))));
    }
}
