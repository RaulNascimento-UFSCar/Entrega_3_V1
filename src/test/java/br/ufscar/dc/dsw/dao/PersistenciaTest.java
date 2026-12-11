package br.ufscar.dc.dsw.dao;

import br.ufscar.dc.dsw.domain.DisponibilidadeGato;
import br.ufscar.dc.dsw.domain.EspecieAnimal;
import br.ufscar.dc.dsw.domain.Gato;
import br.ufscar.dc.dsw.domain.Usuario;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.sql.SQLException;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PersistenciaTest {

    @Autowired
    private IUsuarioDAO usuarioDAO;

    @Autowired
    private IGatoDAO gatoDAO;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void criaConsultaAtualizaEExcluiUsuarioEGato() {
        Usuario usuario = usuarioDAO.save(novoUsuario("persistencia.crud"));
        entityManager.flush();
        entityManager.clear();

        Usuario usuarioLido = usuarioDAO.findById(usuario.getId()).orElseThrow();
        assertEquals("Responsável de teste", usuarioLido.getNomeExibicao());
        assertNotNull(usuarioLido.getId());

        Gato gato = new Gato("Mimi", "Gata de teste para persistência.", usuarioLido);
        gato.setDataCadastro(LocalDateTime.of(2026, 11, 13, 12, 0));
        Gato gatoSalvo = gatoDAO.save(gato);
        entityManager.flush();
        entityManager.clear();

        Gato gatoLido = gatoDAO.findById(gatoSalvo.getId()).orElseThrow();
        assertEquals(usuario.getId(), gatoLido.getUsuario().getId());
        assertEquals(DisponibilidadeGato.INDISPONIVEL, gatoLido.getDisponibilidade());
        assertEquals(EspecieAnimal.GATO, gatoLido.getEspecie());
        assertNull(gatoLido.getContato());
        assertFalse(gatoLido.isAutorizaContato());

        gatoLido.setDescricao("Descrição atualizada no teste.");
        gatoDAO.save(gatoLido);
        entityManager.flush();
        entityManager.clear();
        assertEquals("Descrição atualizada no teste.",
                gatoDAO.findById(gatoSalvo.getId()).orElseThrow().getDescricao());

        gatoDAO.deleteById(gatoSalvo.getId());
        entityManager.flush();
        assertFalse(gatoDAO.existsById(gatoSalvo.getId()));

        usuarioDAO.deleteById(usuario.getId());
        entityManager.flush();
        assertFalse(usuarioDAO.existsById(usuario.getId()));
    }

    @Test
    void persisteEspecieContatoEConsentimentoPorAnuncio() {
        Usuario dono = usuarioDAO.save(novoUsuario("contato.por.anuncio"));
        Gato anuncio = new Gato("Coelho", "Descrição do anúncio.", dono);
        anuncio.setDataCadastro(LocalDateTime.of(2026, 11, 13, 12, 0));
        anuncio.setEspecie(EspecieAnimal.COELHO);
        anuncio.definirContato("anuncio@example.invalid", true);
        anuncio.setDisponibilidade(DisponibilidadeGato.DISPONIVEL);
        gatoDAO.save(anuncio);
        entityManager.flush();
        entityManager.clear();

        Gato publicado = gatoDAO.findByIdAndDisponibilidadeAndAutorizaContatoTrueAndContatoIsNotNull(
                anuncio.getId(), DisponibilidadeGato.DISPONIVEL).orElseThrow();
        assertEquals(EspecieAnimal.COELHO, publicado.getEspecie());
        assertEquals("anuncio@example.invalid", publicado.getContato());
        assertTrue(publicado.isAutorizaContato());
        assertEquals("contato@example.test", publicado.getUsuario().getEmailContato());
        assertFalse(publicado.getUsuario().isAutorizaEmail());
    }

    @Test
    void leEGravaDataUtcComoValorDoBanco() {
        Usuario dono = usuarioDAO.save(novoUsuario("cadastro-em-utc"));
        Gato anuncio = new Gato("Pipoca", "Descrição para o teste da data.", dono);
        anuncio.setDataCadastro(LocalDateTime.of(2026, 11, 3, 10, 0, 0, 123_456_000));
        Long id = gatoDAO.save(anuncio).getId();
        entityManager.flush();

        String dataNoBanco = (String) entityManager.createNativeQuery("""
                SELECT DATE_FORMAT(data_cadastro, '%Y-%m-%d %H:%i:%s.%f') FROM gato WHERE id = :id
                """).setParameter("id", id).getSingleResult();
        assertEquals("2026-11-03 10:00:00.123456", dataNoBanco);

        entityManager.createNativeQuery("""
                UPDATE gato SET data_cadastro = '2026-11-05 15:40:00.654321' WHERE id = :id
                """).setParameter("id", id).executeUpdate();
        entityManager.clear();
        assertEquals(LocalDateTime.of(2026, 11, 5, 15, 40, 0, 654_321_000),
                gatoDAO.findById(id).orElseThrow().getDataCadastro());
    }

    @Test
    void rejeitaLoginDuplicado() {
        usuarioDAO.save(novoUsuario("login.duplicado"));
        entityManager.flush();

        assertViolacaoDeIntegridade(() -> {
            usuarioDAO.save(novoUsuario("login.duplicado"));
            entityManager.flush();
        });
    }

    @Test
    void rejeitaGatoComResponsavelInexistente() {
        Usuario inexistente = entityManager.getReference(Usuario.class, 9_999_999L);
        Gato gato = new Gato("Sem responsável", "Deve ser rejeitado pelo banco.", inexistente);
        gato.setDataCadastro(LocalDateTime.of(2026, 11, 13, 12, 0));
        assertViolacaoDeIntegridade(() -> {
            gatoDAO.save(gato);
            entityManager.flush();
        });
    }

    @Test
    void impedeExcluirUsuarioQueAindaPossuiGato() {
        Usuario usuario = usuarioDAO.save(novoUsuario("responsavel.vinculado"));
        entityManager.flush();

        Gato gato = new Gato("Vinculado", "O vínculo deve impedir a exclusão da conta.", usuario);
        gato.setDataCadastro(LocalDateTime.of(2026, 11, 13, 12, 0));
        gatoDAO.save(gato);
        entityManager.flush();

        assertViolacaoDeIntegridade(() -> {
            entityManager.createNativeQuery("delete from usuario where id = :id")
                    .setParameter("id", usuario.getId())
                    .executeUpdate();
        });
    }

    private Usuario novoUsuario(String login) {
        Usuario usuario = new Usuario("Responsável de teste", login, "hash-de-teste-nao-usado-para-login");
        usuario.setEmailContato("contato@example.test");
        usuario.setAutorizaEmail(false);
        return usuario;
    }

    private void assertViolacaoDeIntegridade(Runnable operacao) {
        RuntimeException erro = assertThrows(RuntimeException.class, operacao::run);
        Throwable causa = erro;
        while (causa != null) {
            if (causa instanceof SQLException sql
                    && sql.getSQLState() != null
                    && sql.getSQLState().startsWith("23")) {
                return;
            }
            causa = causa.getCause();
        }
        fail("Era esperada uma violação de integridade SQL, mas ocorreu "
                + erro.getClass().getName() + ": " + erro.getMessage(), erro);
    }
}
