package br.ufscar.dc.dsw.dao;

import br.ufscar.dc.dsw.domain.Usuario;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface IUsuarioDAO extends CrudRepository<Usuario, Long> {
    @org.springframework.data.jpa.repository.Query("select u.id as id, u.nomeExibicao as nome, u.administrador as administrador from Usuario u order by u.id")
    java.util.List<br.ufscar.dc.dsw.web.view.ContaModeracao> listarParaModeracao();


    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying(clearAutomatically = true, flushAutomatically = true)
    @org.springframework.data.jpa.repository.Query("update Usuario u set u.nomeExibicao = ?2, u.loginNormalizado = ?3 where u.id = ?1")
    int atualizarPerfil(Long id, String nome, String login);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from Usuario u where u.id = ?1")
    Optional<Usuario> buscarParaAtualizacao(Long id);

    boolean existsByLoginNormalizadoAndIdNot(String login, Long id);

    boolean existsByLoginNormalizado(String loginNormalizado);

    Optional<Usuario> findByLoginNormalizado(String loginNormalizado);
}
