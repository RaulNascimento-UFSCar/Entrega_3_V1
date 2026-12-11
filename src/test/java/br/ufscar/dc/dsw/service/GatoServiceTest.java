package br.ufscar.dc.dsw.service;

import br.ufscar.dc.dsw.dao.IGatoDAO;
import br.ufscar.dc.dsw.dao.IInteresseDAO;
import br.ufscar.dc.dsw.dao.IUsuarioDAO;
import br.ufscar.dc.dsw.domain.DisponibilidadeGato;
import br.ufscar.dc.dsw.domain.EspecieAnimal;
import br.ufscar.dc.dsw.domain.FaixaEtaria;
import br.ufscar.dc.dsw.domain.Gato;
import br.ufscar.dc.dsw.domain.SexoGato;
import br.ufscar.dc.dsw.domain.Usuario;
import br.ufscar.dc.dsw.service.impl.GatoService;
import br.ufscar.dc.dsw.service.spec.RegistroNaoEncontradoException;
import br.ufscar.dc.dsw.service.spec.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GatoServiceTest {

    private static final String CONTATO = "(11) 90000-0000";

    @Mock
    private IGatoDAO gatoDAO;

    @Mock
    private IUsuarioDAO usuarioDAO;

    @Mock
    private IInteresseDAO interesses;

    private GatoService gatoService;

    @BeforeEach
    void configurar() {
        gatoService = new GatoService(gatoDAO, usuarioDAO, interesses, org.mockito.Mockito.mock(br.ufscar.dc.dsw.dao.IFotoDAO.class));
    }

    @Test
    void publicaGatoComResponsavelEContatoAutorizado() {
        Usuario responsavel = new Usuario("Responsável", "responsavel", "hash");
        when(usuarioDAO.findById(27L)).thenReturn(Optional.of(responsavel));
        when(gatoDAO.save(any(Gato.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        gatoService.cadastrar(27L, "  Mingau ", EspecieAnimal.GATO, "  Gato carinhoso.  ", FaixaEtaria.ADULTO, SexoGato.MACHO, CONTATO, true);

        ArgumentCaptor<Gato> captor = ArgumentCaptor.forClass(Gato.class);
        verify(gatoDAO).save(captor.capture());
        Gato salvo = captor.getValue();
        assertEquals("Mingau", salvo.getNome());
        assertEquals("Gato carinhoso.", salvo.getDescricao());
        assertEquals(responsavel, salvo.getUsuario());
        assertEquals(DisponibilidadeGato.DISPONIVEL, salvo.getDisponibilidade());
        assertEquals(EspecieAnimal.GATO, salvo.getEspecie());
        assertEquals(CONTATO, salvo.getContato());
        assertTrue(salvo.isAutorizaContato());
        assertEquals(FaixaEtaria.ADULTO, salvo.getFaixaEtaria());
        assertEquals(SexoGato.MACHO, salvo.getSexo());
        assertNotNull(salvo.getDataCadastro());
        assertEquals(ZoneOffset.UTC, salvo.getDataCadastro().atOffset(ZoneOffset.UTC).getOffset());
    }

    @Test
    void rejeitaContaInexistenteSemSalvar() {
        when(usuarioDAO.findById(91L)).thenReturn(Optional.empty());

        assertThrows(RegistroNaoEncontradoException.class,
                () -> gatoService.cadastrar(91L, "Luna", EspecieAnimal.GATO, "Descrição", null, null, CONTATO, true));

        verify(gatoDAO, never()).save(any(Gato.class));
    }

    @Test
    void recusaDadosObrigatoriosInvalidos() {
        when(usuarioDAO.findById(27L)).thenReturn(Optional.of(
                new Usuario("Responsável", "responsavel", "hash")));

        assertThrows(RegraNegocioException.class,
                () -> gatoService.cadastrar(27L, "\u00a0", EspecieAnimal.GATO, "Descrição", null, null, CONTATO, true));
        assertThrows(RegraNegocioException.class,
                () -> gatoService.cadastrar(27L, "x".repeat(81), EspecieAnimal.GATO, "Descrição", null, null, CONTATO, true));
        assertThrows(RegraNegocioException.class,
                () -> gatoService.cadastrar(27L, "Luna", EspecieAnimal.GATO, " ", null, null, CONTATO, true));
        assertThrows(RegraNegocioException.class,
                () -> gatoService.cadastrar(27L, "Luna", EspecieAnimal.GATO, "x".repeat(4001), null, null, CONTATO, true));
        assertThrows(RegraNegocioException.class,
                () -> gatoService.cadastrar(27L, "Luna", null, "Descrição", null, null, CONTATO, true));

        verify(gatoDAO, never()).save(any(Gato.class));
    }

    @Test
    void recusaPublicacaoComContatoInvalidoOuSemAutorizacao() {
        when(usuarioDAO.findById(27L)).thenReturn(Optional.of(
                new Usuario("Responsável", "responsavel", "hash")));

        assertThrows(RegraNegocioException.class,
                () -> gatoService.cadastrar(27L, "Luna", EspecieAnimal.GATO, "Descrição", null, null, null, true));
        assertThrows(RegraNegocioException.class,
                () -> gatoService.cadastrar(27L, "Luna", EspecieAnimal.GATO, "Descrição", null, null, " \u00a0\t", true));
        assertThrows(RegraNegocioException.class,
                () -> gatoService.cadastrar(27L, "Luna", EspecieAnimal.GATO, "Descrição", null, null, "x".repeat(255), true));
        assertThrows(RegraNegocioException.class,
                () -> gatoService.cadastrar(27L, "Luna", EspecieAnimal.GATO, "Descrição", null, null, CONTATO, false));

        verify(gatoDAO, never()).save(any(Gato.class));
    }

    @Test
    void listaSomentePelaConsultaAssociadaAoUsuarioSolicitado() {
        when(usuarioDAO.existsById(27L)).thenReturn(true);
        when(gatoDAO.findAllByUsuario_IdOrderByDataCadastroDescIdDesc(27L)).thenReturn(List.of());

        assertEquals(List.of(), gatoService.listarDoUsuario(27L));

        verify(gatoDAO).findAllByUsuario_IdOrderByDataCadastroDescIdDesc(27L);
    }

    @Test
    void catalogoPublicoConsultaSomenteGatosDisponiveis() {
        when(gatoDAO.pesquisarPublicados(DisponibilidadeGato.DISPONIVEL, null, null, null, null))
            .thenReturn(List.of());

        assertEquals(List.of(), gatoService.listarDisponiveisPublicamente());

        verify(gatoDAO).pesquisarPublicados(DisponibilidadeGato.DISPONIVEL, null, null, null, null);
    }

    @Test
    void detalhePublicoRecusaGatoAusenteOuIndisponivel() {
        when(gatoDAO.findByIdAndDisponibilidadeAndAutorizaContatoTrueAndContatoIsNotNull(
                71L, DisponibilidadeGato.DISPONIVEL))
            .thenReturn(Optional.empty());

        assertThrows(RegistroNaoEncontradoException.class, () -> gatoService.buscarDisponivel(71L));
        verify(gatoDAO).findByIdAndDisponibilidadeAndAutorizaContatoTrueAndContatoIsNotNull(
                71L, DisponibilidadeGato.DISPONIVEL);
    }
}
