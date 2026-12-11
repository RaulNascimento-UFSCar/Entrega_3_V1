package br.ufscar.dc.dsw.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import java.util.Collection;
import java.util.Set;
import br.ufscar.dc.dsw.dao.IFotoDAO;
import br.ufscar.dc.dsw.dao.IGatoDAO;
import br.ufscar.dc.dsw.dao.IInteresseDAO;
import br.ufscar.dc.dsw.dao.IUsuarioDAO;
import br.ufscar.dc.dsw.domain.DisponibilidadeGato;
import br.ufscar.dc.dsw.domain.AcaoContato;
import br.ufscar.dc.dsw.domain.EspecieAnimal;
import br.ufscar.dc.dsw.domain.FaixaEtaria;
import br.ufscar.dc.dsw.domain.Gato;
import br.ufscar.dc.dsw.domain.SexoGato;
import br.ufscar.dc.dsw.domain.Usuario;
import br.ufscar.dc.dsw.service.spec.IGatoService;
import br.ufscar.dc.dsw.service.spec.RegraNegocioException;
import br.ufscar.dc.dsw.service.spec.RegistroNaoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
@Transactional
public class GatoService implements IGatoService {

    private final IGatoDAO gatoDAO;
    private final IUsuarioDAO usuarioDAO;

    private final IInteresseDAO interesses;
    private final IFotoDAO fotos;

    @Autowired
    public GatoService(IGatoDAO gatoDAO, IUsuarioDAO usuarioDAO, IInteresseDAO interesses, IFotoDAO fotos) {
        this.fotos = fotos;
        this.interesses = interesses;
        this.gatoDAO = gatoDAO;
        this.usuarioDAO = usuarioDAO;
    }

    @Override
    public Gato cadastrar(Long usuarioId, String nome, EspecieAnimal especie, String descricao,
                          FaixaEtaria faixaEtaria, SexoGato sexo, String contato, boolean autorizaContato) {
        Usuario responsavel = usuarioDAO.findById(usuarioId)
            .orElseThrow(() -> new RegistroNaoEncontradoException("A conta responsável não foi encontrada."));

        String nomeValidado = validarNome(nome);
        validarEspecie(especie);
        String descricaoValidada = validarDescricao(descricao);
        validarContatoParaPublicar(contato, autorizaContato);

        Gato gato = new Gato(nomeValidado, descricaoValidada, responsavel);
        gato.setEspecie(especie);
        gato.setFaixaEtaria(faixaEtaria);
        gato.setSexo(sexo);
        gato.setDataCadastro(LocalDateTime.now(ZoneOffset.UTC));
        gato.definirContato(contato, autorizaContato);
        gato.setDisponibilidade(DisponibilidadeGato.DISPONIVEL);
        return gatoDAO.save(gato);
    }

    @Override
    @Transactional(readOnly = true)
    public Gato buscarDoUsuario(Long usuarioId, Long gatoId) {
        return buscarAnuncioDoUsuario(usuarioId, gatoId);
    }

    @Override
    public void definirDisponibilidade(Long usuarioId, Long gatoId, DisponibilidadeGato destino) {
        Gato gato = bloquearAnuncioDoUsuario(usuarioId, gatoId);
        if (gato.getDisponibilidade() == destino) return;
        if (destino == DisponibilidadeGato.DISPONIVEL) {
            validarContatoParaPublicar(gato.getContato(), gato.isAutorizaContato());
        } else {
            retirar(gato);
            return;
        }
        gato.setDisponibilidade(destino);
    }

    private Gato bloquearAnuncioDoUsuario(Long usuarioId, Long gatoId) {
        return gatoDAO.bloquearDoResponsavel(gatoId, usuarioId)
                .orElseThrow(() -> new RegistroNaoEncontradoException("Anúncio não encontrado."));
    }

    @Override
    public void excluir(Long usuarioId, Long gatoId) {
        bloquearAnuncioDoUsuario(usuarioId, gatoId);
        interesses.excluirDoAnuncio(gatoId);
        fotos.excluirDoAnuncio(gatoId);
        gatoDAO.deleteById(gatoId);
    }

    private void retirar(Gato gato) {
        interesses.encerrarAtivosDoAnuncio(gato.getId(), LocalDateTime.now(ZoneOffset.UTC));
        gato.setDisponibilidade(DisponibilidadeGato.INDISPONIVEL);
    }

    @Override
    public void atualizarContato(Long usuarioId, Long gatoId, AcaoContato acao, String contato, boolean autorizado) {
        Gato gato = bloquearAnuncioDoUsuario(usuarioId, gatoId);
        switch (acao) {
            case SALVAR -> {
                validarContatoParaPublicar(contato, autorizado);
                gato.definirContato(contato.strip(), true);
            }
            case REMOVER, REVOGAR -> {
                retirar(gato);
                gato.definirContato(acao == AcaoContato.REMOVER ? null : gato.getContato(), false);
            }
        }
    }

    @Override
    public void editar(Long usuarioId, Long gatoId, String nome, EspecieAnimal especie, String descricao,
                       FaixaEtaria faixaEtaria, SexoGato sexo) {
        Gato gato = buscarAnuncioDoUsuario(usuarioId, gatoId);
        String nomeValidado = validarNome(nome);
        validarEspecie(especie);
        String descricaoValidada = validarDescricao(descricao);

        gato.setNome(nomeValidado);
        gato.setEspecie(especie);
        gato.setDescricao(descricaoValidada);
        gato.setFaixaEtaria(faixaEtaria);
        gato.setSexo(sexo);
    }

    private Gato buscarAnuncioDoUsuario(Long usuarioId, Long gatoId) {
        return gatoDAO.findByIdAndUsuario_Id(gatoId, usuarioId)
            .orElseThrow(() -> new RegistroNaoEncontradoException("O anúncio não foi encontrado."));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Gato> listarDoUsuario(Long usuarioId) {
        if (usuarioId == null || !usuarioDAO.existsById(usuarioId)) {
            throw new RegistroNaoEncontradoException("A conta não foi encontrada.");
        }
        return gatoDAO.findAllByUsuario_IdOrderByDataCadastroDescIdDesc(usuarioId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Gato> listarDisponiveisPublicamente() {
        return pesquisarDisponiveisPublicamente(null, null, null, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Gato> pesquisarDisponiveisPublicamente(String nome, EspecieAnimal especie, SexoGato sexo,
                                                      FaixaEtaria faixaEtaria) {
        String termo = estaEmBranco(nome) ? null : nome.strip();
        return gatoDAO.pesquisarPublicados(DisponibilidadeGato.DISPONIVEL, termo, especie, sexo, faixaEtaria);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Long> idsComFoto(Collection<Long> ids) {
        return ids.isEmpty() ? Set.of() : gatoDAO.idsComFoto(ids);
    }

    @Override
    @Transactional(readOnly = true)
    public Gato buscarDisponivel(Long gatoId) {
        if (gatoId == null) {
            throw new RegistroNaoEncontradoException("O anúncio não foi encontrado.");
        }
        return gatoDAO.findByIdAndDisponibilidadeAndAutorizaContatoTrueAndContatoIsNotNull(
                gatoId, DisponibilidadeGato.DISPONIVEL)
            .orElseThrow(() -> new RegistroNaoEncontradoException("O anúncio não foi encontrado."));
    }

    private void validarContatoParaPublicar(String contato, boolean autorizaContato) {
        if (estaEmBranco(contato)) {
            throw new RegraNegocioException("Informe um contato para o anúncio.");
        }
        if (contato.length() > Gato.LIMITE_CONTATO) {
            throw new RegraNegocioException("O contato pode ter até " + Gato.LIMITE_CONTATO + " caracteres.");
        }
        if (!autorizaContato) {
            throw new RegraNegocioException("Autorize o uso deste contato para publicar o anúncio.");
        }
    }

    private boolean estaEmBranco(String texto) {
        return texto == null || texto.codePoints()
                .allMatch(codigo -> Character.isWhitespace(codigo) || Character.isSpaceChar(codigo));
    }

    private String validarNome(String nome) {
        String valor = nome == null ? "" : nome.trim();
        if (estaEmBranco(valor)) {
            throw new RegraNegocioException("Informe o nome do animal.");
        }
        if (valor.codePointCount(0, valor.length()) > 80) {
            throw new RegraNegocioException("O nome do animal pode ter até 80 caracteres.");
        }
        return valor;
    }

    private void validarEspecie(EspecieAnimal especie) {
        if (especie == null) {
            throw new RegraNegocioException("Selecione a espécie do animal.");
        }
    }

    private String validarDescricao(String descricao) {
        String valor = descricao == null ? "" : descricao.trim();
        if (estaEmBranco(valor)) {
            throw new RegraNegocioException("Informe uma descrição.");
        }
        if (valor.codePointCount(0, valor.length()) > 4000) {
            throw new RegraNegocioException("A descrição pode ter até 4.000 caracteres.");
        }
        return valor;
    }
}
