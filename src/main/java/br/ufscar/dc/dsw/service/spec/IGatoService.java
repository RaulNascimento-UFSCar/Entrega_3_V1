package br.ufscar.dc.dsw.service.spec;

import br.ufscar.dc.dsw.domain.DisponibilidadeGato;
import java.util.Collection;
import java.util.Set;
import br.ufscar.dc.dsw.domain.AcaoContato;
import br.ufscar.dc.dsw.domain.EspecieAnimal;
import br.ufscar.dc.dsw.domain.FaixaEtaria;
import br.ufscar.dc.dsw.domain.Gato;
import br.ufscar.dc.dsw.domain.SexoGato;

import java.util.List;

public interface IGatoService {

    Gato cadastrar(Long usuarioId, String nome, EspecieAnimal especie, String descricao,
                   FaixaEtaria faixaEtaria, SexoGato sexo, String contato, boolean autorizaContato);

    void atualizarContato(Long usuarioId, Long gatoId, AcaoContato acao, String contato, boolean autorizado);

    void definirDisponibilidade(Long usuarioId, Long gatoId, DisponibilidadeGato destino);

    Gato buscarDoUsuario(Long usuarioId, Long gatoId);

    void excluir(Long usuarioId, Long gatoId);

    void editar(Long usuarioId, Long gatoId, String nome, EspecieAnimal especie, String descricao,
                FaixaEtaria faixaEtaria, SexoGato sexo);

    List<Gato> listarDoUsuario(Long usuarioId);

    List<Gato> listarDisponiveisPublicamente();

    List<Gato> pesquisarDisponiveisPublicamente(String nome, EspecieAnimal especie, SexoGato sexo, FaixaEtaria faixaEtaria);

    Set<Long> idsComFoto(Collection<Long> ids);

    Gato buscarDisponivel(Long gatoId);
}
