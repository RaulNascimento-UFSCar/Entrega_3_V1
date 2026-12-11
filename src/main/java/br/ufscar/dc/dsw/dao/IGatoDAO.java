package br.ufscar.dc.dsw.dao;

import java.util.Collection;
import java.util.Set;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import br.ufscar.dc.dsw.domain.DisponibilidadeGato;
import br.ufscar.dc.dsw.domain.EspecieAnimal;
import br.ufscar.dc.dsw.domain.FaixaEtaria;
import br.ufscar.dc.dsw.domain.Gato;
import br.ufscar.dc.dsw.domain.SexoGato;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface IGatoDAO extends CrudRepository<Gato, Long> {
    @org.springframework.data.jpa.repository.Query("select g.id as id, g.nome as nome, g.usuario.nomeExibicao as responsavel, g.disponibilidade as situacao from Gato g order by g.id")
    java.util.List<br.ufscar.dc.dsw.web.view.AnuncioModeracao> listarParaModeracao();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from Gato g where g.id = :id")
    Optional<Gato> bloquearParaInteresse(@Param("id") Long id);


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from Gato g where g.id = :id and g.usuario.id = :dono")
    Optional<Gato> bloquearDoResponsavel(@Param("id") Long id, @Param("dono") Long dono);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select g from Gato g where g.id = (
                select i.gato.id from Interesse i where i.id = :pedido and i.usuario.id = :conta
            )
            """)
    Optional<Gato> bloquearParaCancelamento(@Param("pedido") Long pedido, @Param("conta") Long conta);

    boolean existsByUsuario_Id(Long usuarioId);

    List<Gato> findAllByUsuario_IdOrderByDataCadastroDescIdDesc(Long usuarioId);

    Optional<Gato> findByIdAndUsuario_Id(Long id, Long usuarioId);

    @Query("""
            select anuncio from Gato anuncio
            where anuncio.disponibilidade = :disponibilidade
              and anuncio.autorizaContato = true
              and anuncio.contato is not null
              and (:nome is null or locate(lower(:nome), lower(anuncio.nome)) > 0)
              and (:especie is null or anuncio.especie = :especie)
              and (:sexo is null or anuncio.sexo = :sexo)
              and (:faixaEtaria is null or anuncio.faixaEtaria = :faixaEtaria)
            order by anuncio.dataCadastro desc, anuncio.id desc
            """)
    List<Gato> pesquisarPublicados(@Param("disponibilidade") DisponibilidadeGato disponibilidade,
                                   @Param("nome") String nome, @Param("especie") EspecieAnimal especie,
                                   @Param("sexo") SexoGato sexo, @Param("faixaEtaria") FaixaEtaria faixaEtaria);

    @Query("select f.gato.id from FotoAnuncio f where f.gato.id in :ids")
    Set<Long> idsComFoto(@Param("ids") Collection<Long> ids);

    @EntityGraph(attributePaths = "usuario")
    Optional<Gato> findByIdAndDisponibilidadeAndAutorizaContatoTrueAndContatoIsNotNull(
            Long id, DisponibilidadeGato disponibilidade);
}
