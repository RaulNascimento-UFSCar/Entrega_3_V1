package br.ufscar.dc.dsw.service.spec;

import br.ufscar.dc.dsw.web.view.PerfilView;
public interface IUsuarioService {

    boolean excluirSeSemAnuncios(Long usuarioId, String senhaAtual, boolean confirmado);

    void trocarSenha(Long usuarioId, String atual, String nova, String confirmacao);

    String atualizarPerfil(Long usuarioId, String nomeExibicao, String login);

    PerfilView consultarPerfil(Long usuarioId);

    void cadastrar(String nomeExibicao, String login, String senha);
}
