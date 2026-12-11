package br.ufscar.dc.dsw.dao;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import br.ufscar.dc.dsw.domain.FotoAnuncio;
import org.springframework.data.repository.CrudRepository;
import java.util.Optional;

public interface IFotoDAO extends CrudRepository<FotoAnuncio, Long> {
    @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from FotoAnuncio registro where registro.gato.id = :anuncio")
    int excluirDoAnuncio(@Param("anuncio") Long anuncio);

    @Query("""
            select f.conteudo from FotoAnuncio f where f.gato.id = :id
            and f.gato.disponibilidade = br.ufscar.dc.dsw.domain.DisponibilidadeGato.DISPONIVEL
            and f.gato.autorizaContato = true and f.gato.contato is not null
            """)
    Optional<byte[]> fotoPublica(@Param("id") Long id);

    Optional<FotoAnuncio> findByGato_Id(Long gatoId);
}
