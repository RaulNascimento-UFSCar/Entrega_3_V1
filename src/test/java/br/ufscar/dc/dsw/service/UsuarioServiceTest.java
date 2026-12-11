package br.ufscar.dc.dsw.service;

import br.ufscar.dc.dsw.dao.IUsuarioDAO;
import br.ufscar.dc.dsw.domain.LoginCanonico;
import br.ufscar.dc.dsw.domain.Usuario;
import br.ufscar.dc.dsw.service.impl.UsuarioService;
import br.ufscar.dc.dsw.service.spec.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.sql.SQLIntegrityConstraintViolationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private IUsuarioDAO usuarioDAO;

    @Mock
    private br.ufscar.dc.dsw.security.SessaoUsuarioService sessoes;

    @Mock
    private br.ufscar.dc.dsw.dao.IGatoDAO anuncios;
    @Mock
    private br.ufscar.dc.dsw.dao.IInteresseDAO interesses;

    private PasswordEncoder passwordEncoder;
    private UsuarioService usuarioService;

    @BeforeEach
    void configurar() {
        passwordEncoder = new BCryptPasswordEncoder();
        usuarioService = new UsuarioService(usuarioDAO, passwordEncoder, sessoes, anuncios, interesses);
    }

    @Test
    void cadastraLoginCanonicoComSenhaCriptografadaESemContatoPublico() {
        when(usuarioDAO.existsByLoginNormalizado("ana")).thenReturn(false);
        when(usuarioDAO.save(any(Usuario.class)))
                .thenAnswer(invocation -> (Usuario) invocation.getArgument(0));

        String senha = "senha-segura-12";
        usuarioService.cadastrar(" Ana Silva ", "  ANA  ", senha);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioDAO).save(captor.capture());
        Usuario salvo = captor.getValue();

        assertEquals("Ana Silva", salvo.getNomeExibicao());
        assertEquals("ana", salvo.getLoginNormalizado());
        assertNotEquals(senha, salvo.getSenhaHash());
        assertTrue(passwordEncoder.matches(senha, salvo.getSenhaHash()));
        assertNull(salvo.getEmailContato());
        assertFalse(salvo.isAutorizaEmail());
    }

    @Test
    void recusaLoginQueJaExisteAntesDeTentarSalvar() {
        when(usuarioDAO.existsByLoginNormalizado("ana")).thenReturn(true);

        RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                () -> usuarioService.cadastrar("Ana Silva", " ANA ", "senha-segura-12"));

        assertEquals("Esse nome de usuário já está em uso.", erro.getMessage());
        verify(usuarioDAO, never()).save(any(Usuario.class));
    }

    @Test
    void transformaConflitoUniqueDeCorridaEmErroDeLogin() {
        when(usuarioDAO.existsByLoginNormalizado("ana")).thenReturn(false);
        SQLIntegrityConstraintViolationException causa =
                new SQLIntegrityConstraintViolationException("duplicate", "23000", 1062);
        when(usuarioDAO.save(any(Usuario.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate key", causa));

        RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                () -> usuarioService.cadastrar("Ana Silva", "ana", "senha-segura-12"));

        assertEquals("Esse nome de usuário já está em uso.", erro.getMessage());
    }

    @Test
    void normalizaEspacosECaixaSemRemoverAcentos() {
        assertEquals("ána", LoginCanonico.normalizar("  ÁNA "));
        assertNotEquals(LoginCanonico.normalizar("ána"), LoginCanonico.normalizar("ana"));
    }

    @Test
    void aceitaSenhaComMinimoEExatamenteSetentaEDoisBytes() {
        when(usuarioDAO.existsByLoginNormalizado("ana")).thenReturn(false);
        when(usuarioDAO.save(any(Usuario.class)))
                .thenAnswer(invocation -> (Usuario) invocation.getArgument(0));

        String senha = "a".repeat(72);
        usuarioService.cadastrar("Ana Silva", "ana", senha);

        verify(usuarioDAO).save(any(Usuario.class));
    }

    @Test
    void aceitaSenhaUnicodeQuandoPossuiDozeCaracteresESetentaEDoisBytes() {
        when(usuarioDAO.existsByLoginNormalizado("ana")).thenReturn(false);
        when(usuarioDAO.save(any(Usuario.class)))
                .thenAnswer(invocation -> (Usuario) invocation.getArgument(0));

        String senha = "á".repeat(36);
        usuarioService.cadastrar("Ana Silva", "ana", senha);

        verify(usuarioDAO).save(any(Usuario.class));
    }

    @Test
    void rejeitaSenhaCurtaOuAcimaDoLimiteDeBytesSemTruncaLa() {
        assertThrows(RegraNegocioException.class,
                () -> usuarioService.cadastrar("Ana Silva", "ana", "a".repeat(11)));
        assertThrows(RegraNegocioException.class,
                () -> usuarioService.cadastrar("Ana Silva", "ana", "a".repeat(73)));
        assertThrows(RegraNegocioException.class,
                () -> usuarioService.cadastrar("Ana Silva", "ana", "á".repeat(37)));

        verify(usuarioDAO, never()).save(any(Usuario.class));
    }

    @Test
    void rejeitaLoginMaiorQueSessentaCaracteresDepoisDaNormalizacao() {
        assertThrows(RegraNegocioException.class,
                () -> usuarioService.cadastrar("Ana Silva", "a".repeat(61), "senha-segura-12"));

        verify(usuarioDAO, never()).existsByLoginNormalizado(any());
        verify(usuarioDAO, never()).save(any(Usuario.class));
    }
}
