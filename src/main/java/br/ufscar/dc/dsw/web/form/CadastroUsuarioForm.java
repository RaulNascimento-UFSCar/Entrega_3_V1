package br.ufscar.dc.dsw.web.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CadastroUsuarioForm {

    @NotBlank(message = "{cadastro.nome.obrigatorio}")
    @Size(max = 100, message = "{cadastro.nome.tamanho}")
    private String nomeExibicao;

    @NotBlank(message = "{cadastro.login.obrigatorio}")
    @Size(max = 60, message = "{cadastro.login.tamanho}")
    private String login;

    @NotBlank(message = "{cadastro.senha.obrigatoria}")
    private String senha;

    @NotBlank(message = "{cadastro.confirmacao.obrigatoria}")
    private String confirmacaoSenha;

    public String getNomeExibicao() {
        return nomeExibicao;
    }

    public void setNomeExibicao(String nomeExibicao) {
        this.nomeExibicao = nomeExibicao;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public String getConfirmacaoSenha() {
        return confirmacaoSenha;
    }

    public void setConfirmacaoSenha(String confirmacaoSenha) {
        this.confirmacaoSenha = confirmacaoSenha;
    }

    public void limparSenhas() {
        this.senha = "";
        this.confirmacaoSenha = "";
    }
}
