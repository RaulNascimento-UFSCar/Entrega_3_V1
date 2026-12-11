package br.ufscar.dc.dsw.dao;

import br.ufscar.dc.dsw.domain.Interesse;
import br.ufscar.dc.dsw.web.view.SolicitacaoResumo;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.repository.CrudRepository;

public interface IInteresseDAO extends CrudRepository<Interesse, Long> {
    @org.springframework.data.jpa.repository.Modifying
    @Query("delete from Interesse registro where registro.gato.id = :anuncio")
    int excluirDoAnuncio(@Param("anuncio") Long anuncio);

    @Query(value = """
            SELECT i.id AS id, g.nome AS titulo, i.criado_em AS criadoEm, i.encerrado_em AS encerradoEm
            FROM interesse i JOIN gato g ON g.id = i.gato_id
            WHERE i.usuario_id = :conta
            ORDER BY i.criado_em DESC, i.id DESC
            """, nativeQuery = true)
    List<SolicitacaoResumo> daConta(@Param("conta") Long conta);

    @Query(value = """
            SELECT i.id AS id, u.nome_exibicao AS titulo, i.criado_em AS criadoEm, i.encerrado_em AS encerradoEm
            FROM interesse i JOIN usuario u ON u.id = i.usuario_id JOIN gato g ON g.id = i.gato_id
            WHERE g.usuario_id = :dono AND g.id = :anuncio
            ORDER BY i.criado_em DESC, i.id DESC
            """, nativeQuery = true)
    List<SolicitacaoResumo> doAnuncio(@Param("dono") Long dono, @Param("anuncio") Long anuncio);

    @org.springframework.data.jpa.repository.Modifying
    @Query("""
            update Interesse i set i.encerradoEm = :agora
            where i.id = :pedido and i.usuario.id = :conta and i.encerradoEm is null
            """)
    int encerrar(@Param("pedido") Long pedido, @Param("conta") Long conta,
                 @Param("agora") java.time.LocalDateTime agora);

    @Query(value = """
            SELECT g.contato FROM interesse i JOIN gato g ON g.id = i.gato_id
            WHERE i.id = :pedido AND i.usuario_id = :conta AND i.encerrado_em IS NULL
              AND g.disponibilidade = 'DISPONIVEL' AND g.autoriza_contato = TRUE
              AND g.contato IS NOT NULL
            """, nativeQuery = true)
    java.util.Optional<String> contatoAutorizado(@Param("pedido") Long pedido, @Param("conta") Long conta);

    @org.springframework.data.jpa.repository.Modifying
    @Query("""
            update Interesse i set i.encerradoEm = :agora
            where i.gato.id = :anuncio and i.encerradoEm is null
            """)
    int encerrarAtivosDoAnuncio(@Param("anuncio") Long anuncio, @Param("agora") java.time.LocalDateTime agora);

    @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Interesse i where i.usuario.id = :conta")
    int excluirDaConta(@Param("conta") Long conta);

    boolean existsByGato_IdAndUsuarioAtivo(Long gatoId, Long usuarioId);
    long countByGato_IdAndEncerradoEmIsNull(Long gatoId);
}
