package br.ufscar.dc.dsw.service;

import br.ufscar.dc.dsw.dao.*;
import br.ufscar.dc.dsw.domain.*;
import br.ufscar.dc.dsw.service.impl.InteresseService;
import br.ufscar.dc.dsw.service.spec.RegraNegocioException;
import br.ufscar.dc.dsw.service.spec.RegistroNaoEncontradoException;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class InteresseConcorrenciaTest {
    @Autowired InteresseService servico;
    @Autowired IGatoDAO anuncios;
    @Autowired IUsuarioDAO contas;
    @Autowired IInteresseDAO interesses;

    private final java.util.List<Long> anunciosCriados = new java.util.ArrayList<>();
    private final java.util.List<Long> contasCriadas = new java.util.ArrayList<>();
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;

    @org.junit.jupiter.api.AfterEach
    void limparDadosDoTeste() {
        for (Long id : anunciosCriados) {
            jdbc.update("DELETE FROM interesse WHERE gato_id = ?", id);
            anuncios.deleteById(id);
        }
        contasCriadas.forEach(contas::deleteById);
    }

    private Usuario conta() {
        Usuario pessoa = contas.save(new Usuario("Pessoa", UUID.randomUUID().toString(), "x".repeat(60)));
        contasCriadas.add(pessoa.getId());
        return pessoa;
    }

    private Gato anuncio(Usuario dono) {
        Gato gato = new Gato("Lua", "Descrição de teste", dono);
        gato.definirContato("teste@example.invalid", true);
        gato.setDisponibilidade(DisponibilidadeGato.DISPONIVEL);
        gato.setDataCadastro(LocalDateTime.now());
        Gato salvo = anuncios.save(gato);
        anunciosCriados.add(salvo.getId());
        return salvo;
    }

    @Test
    void confirmaUmaVezPorParEDisputaUltimaVaga() throws Exception {
        Usuario dono = conta();
        Long id = anuncio(dono).getId();
        Long primeiro = conta().getId();
        assertThrows(RegraNegocioException.class, () -> servico.confirmar(id, dono.getId()));
        servico.confirmar(id, primeiro);
        assertThrows(RegraNegocioException.class, () -> servico.confirmar(id, primeiro));
        servico.confirmar(id, conta().getId());
        Gato outro = anuncio(dono);
        servico.confirmar(outro.getId(), primeiro);
        outro.setDisponibilidade(DisponibilidadeGato.INDISPONIVEL);
        anuncios.save(outro);
        assertThrows(RegistroNaoEncontradoException.class, () -> servico.confirmar(outro.getId(), primeiro));

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CyclicBarrier inicio = new CyclicBarrier(2);
        try {
            Long a = conta().getId();
            Long b = conta().getId();
            Future<Boolean> primeira = pool.submit(() -> disputar(id, a, inicio));
            Future<Boolean> segunda = pool.submit(() -> disputar(id, b, inicio));
            assertNotEquals(primeira.get(20, TimeUnit.SECONDS), segunda.get(20, TimeUnit.SECONDS));
            assertEquals(3L, interesses.countByGato_IdAndEncerradoEmIsNull(id));
        } finally {
            pool.shutdownNow();
        }
    }

    private boolean disputar(Long id, Long pessoa, CyclicBarrier inicio) throws Exception {
        inicio.await(10, TimeUnit.SECONDS);
        try {
            servico.confirmar(id, pessoa);
            return true;
        } catch (RegraNegocioException erro) {
            assertTrue(erro.getMessage().contains("ocupadas"));
            return false;
        }
    }
}
