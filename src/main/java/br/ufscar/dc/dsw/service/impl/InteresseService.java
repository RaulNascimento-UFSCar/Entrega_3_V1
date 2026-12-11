package br.ufscar.dc.dsw.service.impl;

import br.ufscar.dc.dsw.dao.IGatoDAO;
import br.ufscar.dc.dsw.dao.IInteresseDAO;
import br.ufscar.dc.dsw.domain.*;
import br.ufscar.dc.dsw.service.spec.*;
import jakarta.persistence.EntityManager;
import br.ufscar.dc.dsw.web.view.OcupacaoAnuncio;
import br.ufscar.dc.dsw.web.view.SolicitacaoResumo;
import java.util.List;
import org.springframework.beans.factory.annotation.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InteresseService {
    private final IGatoDAO anuncios;
    private final IInteresseDAO interesses;
    private final EntityManager entidades;
    private final int limite;

    @Autowired
    public InteresseService(IGatoDAO anuncios, IInteresseDAO interesses, EntityManager entidades,
                            @Value("${adocao.interesses.limite}") int limite) {
        if (limite < 1) throw new IllegalArgumentException("O limite de interesses deve ser positivo.");
        this.anuncios = anuncios;
        this.interesses = interesses;
        this.entidades = entidades;
        this.limite = limite;
    }

    @Transactional(readOnly = true)
    public OcupacaoAnuncio ocupacao(Long anuncio) {
        return new OcupacaoAnuncio(interesses.countByGato_IdAndEncerradoEmIsNull(anuncio), limite);
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoResumo> daConta(Long conta) {
        return interesses.daConta(conta);
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoResumo> recebidos(Long dono, Long anuncio) {
        return interesses.doAnuncio(dono, anuncio);
    }

    @Transactional(readOnly = true)
    public String contatoAutorizado(Long pedido, Long conta) {
        return interesses.contatoAutorizado(pedido, conta).orElseThrow(
                () -> new RegistroNaoEncontradoException("Contato indisponível."));
    }

    @Transactional
    public boolean cancelar(Long pedido, Long conta) {
        anuncios.bloquearParaCancelamento(pedido, conta).orElseThrow(
                () -> new RegistroNaoEncontradoException("Solicitação não encontrada."));
        return interesses.encerrar(pedido, conta, java.time.LocalDateTime.now(java.time.ZoneOffset.UTC)) == 1;
    }

    @Transactional
    public void confirmar(Long anuncioId, Long usuarioId) {
        Gato anuncio = anuncios.bloquearParaInteresse(anuncioId)
                .orElseThrow(() -> new RegistroNaoEncontradoException("Anúncio indisponível."));
        if (anuncio.getDisponibilidade() != DisponibilidadeGato.DISPONIVEL
                || !anuncio.isAutorizaContato() || anuncio.getContato() == null)
            throw new RegistroNaoEncontradoException("Anúncio indisponível.");
        if (anuncio.getUsuario().getId().equals(usuarioId))
            throw new RegraNegocioException("Você é o responsável por este anúncio.");
        if (interesses.existsByGato_IdAndUsuarioAtivo(anuncioId, usuarioId))
            throw new RegraNegocioException("Seu interesse neste animal já está registrado.");
        if (interesses.countByGato_IdAndEncerradoEmIsNull(anuncioId) >= limite)
            throw new RegraNegocioException("Todas as vagas de interesse deste anúncio estão ocupadas.");

        interesses.save(new Interesse(anuncio, entidades.getReference(Usuario.class, usuarioId)));
    }
}
