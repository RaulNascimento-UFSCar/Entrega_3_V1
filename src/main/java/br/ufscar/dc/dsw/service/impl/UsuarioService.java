package br.ufscar.dc.dsw.service.impl;

import br.ufscar.dc.dsw.web.view.PerfilView;
import org.springframework.beans.factory.annotation.Autowired;
import br.ufscar.dc.dsw.dao.IUsuarioDAO;
import br.ufscar.dc.dsw.dao.IGatoDAO;
import br.ufscar.dc.dsw.dao.IInteresseDAO;
import br.ufscar.dc.dsw.domain.LoginCanonico;
import br.ufscar.dc.dsw.domain.Usuario;
import br.ufscar.dc.dsw.security.PoliticaSenha;
import br.ufscar.dc.dsw.service.spec.IUsuarioService;
import br.ufscar.dc.dsw.service.spec.RegraNegocioException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import br.ufscar.dc.dsw.service.spec.RegistroNaoEncontradoException;
import br.ufscar.dc.dsw.security.SessaoUsuarioService;
import org.springframework.transaction.annotation.Transactional;
import java.sql.SQLException;

@Service
public class UsuarioService implements IUsuarioService {

    private static final String ERRO_LOGIN_DUPLICADO = "Esse nome de usuário já está em uso.";

    private final IUsuarioDAO usuarioDAO;
    private final PasswordEncoder passwordEncoder;

    private final IGatoDAO anuncios;
    private final IInteresseDAO interesses;
    private final SessaoUsuarioService sessoes;

    @Autowired
    public UsuarioService(IUsuarioDAO usuarioDAO, PasswordEncoder passwordEncoder, SessaoUsuarioService sessoes,
                          IGatoDAO anuncios, IInteresseDAO interesses) {
        this.anuncios = anuncios;
        this.interesses = interesses;
        this.sessoes = sessoes;
        this.usuarioDAO = usuarioDAO;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void trocarSenha(Long usuarioId, String atual, String nova, String confirmacao) {
        Usuario titular = usuarioDAO.buscarParaAtualizacao(usuarioId)
            .orElseThrow(() -> new RegistroNaoEncontradoException("Conta não encontrada."));
        validarSenhaAtual(titular, atual);
        validarSenhaNova(nova);
        if (!nova.equals(confirmacao)) {
            throw new RegraNegocioException("A confirmação precisa ser igual à nova senha.");
        }
        if (nova.equals(atual)) {
            throw new RegraNegocioException("Escolha uma senha diferente da atual.");
        }
        titular.setSenhaHash(passwordEncoder.encode(nova));
        sessoes.revogarAposCommit(usuarioId);
    }

    @Override
    @Transactional
    public String atualizarPerfil(Long usuarioId, String nomeExibicao, String login) {
        String nome = normalizarNome(nomeExibicao);
        String canonico = LoginCanonico.normalizar(login);
        validarNome(nome);
        validarLogin(canonico);
        Usuario titular = usuarioDAO.buscarParaAtualizacao(usuarioId)
            .orElseThrow(() -> new RegistroNaoEncontradoException("Conta não encontrada."));
        boolean mudouLogin = !titular.getLoginNormalizado().equals(canonico);
        if (usuarioDAO.existsByLoginNormalizadoAndIdNot(canonico, usuarioId)) {
            throw new RegraNegocioException(ERRO_LOGIN_DUPLICADO);
        }
        try {
            if (usuarioDAO.atualizarPerfil(usuarioId, nome, canonico) == 0) {
                throw new RegistroNaoEncontradoException("Conta não encontrada.");
            }
        } catch (DataIntegrityViolationException erro) {
            if (ehDuplicidadeDeLogin(erro)) {
                throw new RegraNegocioException(ERRO_LOGIN_DUPLICADO);
            }
            throw erro;
        }
        if (mudouLogin) {
            sessoes.revogarAposCommit(usuarioId);
        }
        return canonico;
    }

    @Override
    public PerfilView consultarPerfil(Long usuarioId) {
        Usuario titular = usuarioDAO.findById(usuarioId)
            .orElseThrow(() -> new RegistroNaoEncontradoException("Conta não encontrada."));
        return new PerfilView(titular.getNomeExibicao(), titular.getLoginNormalizado());
    }

    @Override
    public void cadastrar(String nomeExibicao, String login, String senha) {
        String nome = normalizarNome(nomeExibicao);
        String loginNormalizado = LoginCanonico.normalizar(login);
        validarNome(nome);
        validarLogin(loginNormalizado);
        validarSenhaNova(senha);

        if (usuarioDAO.existsByLoginNormalizado(loginNormalizado)) {
            throw new RegraNegocioException(ERRO_LOGIN_DUPLICADO);
        }

        Usuario usuario = new Usuario(nome, loginNormalizado, passwordEncoder.encode(senha));
        // Contas novas começam sem e-mail público; o contato será administrado em fluxo próprio.
        usuario.setAutorizaEmail(false);

        try {
            // O repositório encerra sua transação antes de retornar. A exceção de UNIQUE
            // também é traduzida aqui se duas requisições concorrentes passarem na pré-checagem.
            usuarioDAO.save(usuario);
        } catch (DataIntegrityViolationException erro) {
            if (ehDuplicidadeDeLogin(erro)) {
                throw new RegraNegocioException(ERRO_LOGIN_DUPLICADO);
            }
            throw erro;
        }
    }

    private String normalizarNome(String nomeExibicao) {
        return nomeExibicao == null ? "" : nomeExibicao.trim();
    }

    private void validarNome(String nome) {
        if (nome.isBlank()) {
            throw new RegraNegocioException("Informe seu nome público.");
        }
        if (nome.codePointCount(0, nome.length()) > 100) {
            throw new RegraNegocioException("O nome público pode ter até 100 caracteres.");
        }
    }

    private void validarLogin(String loginNormalizado) {
        if (loginNormalizado.isBlank()) {
            throw new RegraNegocioException("Informe um nome de usuário.");
        }
        if (loginNormalizado.codePointCount(0, loginNormalizado.length()) > 60) {
            throw new RegraNegocioException("O nome de usuário pode ter até 60 caracteres.");
        }
    }

    @Override
    @Transactional
    public boolean excluirSeSemAnuncios(Long usuarioId, String senhaAtual, boolean confirmado) {
        if (!confirmado) {
            throw new RegraNegocioException("Confirme que deseja excluir sua conta.");
        }
        Usuario titular = usuarioDAO.buscarParaAtualizacao(usuarioId)
            .orElseThrow(() -> new RegistroNaoEncontradoException("Conta não encontrada."));
        validarSenhaAtual(titular, senhaAtual);
        if (anuncios.existsByUsuario_Id(usuarioId)) {
            return false;
        }
        interesses.excluirDaConta(usuarioId);
        usuarioDAO.deleteById(usuarioId);
        sessoes.revogarAposCommit(usuarioId);
        return true;
    }

    private void validarSenhaAtual(Usuario titular, String atual) {
        if (atual == null || PoliticaSenha.excedeLimiteBcrypt(atual)
                || !passwordEncoder.matches(atual, titular.getSenhaHash())) {
            throw new RegraNegocioException("A senha atual está incorreta.");
        }
    }

    private void validarSenhaNova(String senha) {
        if (!PoliticaSenha.atendeMinimo(senha)) {
            throw new RegraNegocioException("Use uma senha com pelo menos 12 caracteres.");
        }
        if (PoliticaSenha.excedeLimiteBcrypt(senha)) {
            throw new RegraNegocioException("A senha excede o limite permitido.");
        }
    }

    private boolean ehDuplicidadeDeLogin(Throwable erro) {
        Throwable causa = erro;
        while (causa != null) {
            if (causa instanceof SQLException sql && sql.getErrorCode() == 1062) {
                return true;
            }
            String mensagem = causa.getMessage();
            if (mensagem != null && mensagem.contains("uk_usuario_login_normalizado")) {
                return true;
            }
            causa = causa.getCause();
        }
        return false;
    }
}
