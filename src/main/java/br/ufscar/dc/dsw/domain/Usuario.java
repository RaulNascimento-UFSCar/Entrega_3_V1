package br.ufscar.dc.dsw.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "usuario",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_usuario_login_normalizado",
                columnNames = "login_normalizado"
        )
)
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false, columnDefinition = "boolean default false")
    private boolean administrador;

    public boolean isAdministrador() {
        return administrador;
    }

    @Column(name = "nome_exibicao", nullable = false, length = 100)
    private String nomeExibicao;

    @Column(
            name = "login_normalizado",
            nullable = false,
            length = 60,
            columnDefinition = "varchar(60) collate utf8mb4_0900_bin"
    )
    private String loginNormalizado;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    // Campos do perfil legado. A publicação usa somente o contato e a autorização de Gato.
    @Column(name = "email_contato", length = 254)
    private String emailContato;

    @Column(name = "autoriza_email", nullable = false)
    private boolean autorizaEmail;

    protected Usuario() {
        // Construtor exigido pelo JPA.
    }

    public Usuario(String nomeExibicao, String loginNormalizado, String senhaHash) {
        this.nomeExibicao = nomeExibicao;
        this.loginNormalizado = loginNormalizado;
        this.senhaHash = senhaHash;
    }

    public Long getId() {
        return id;
    }

    public String getNomeExibicao() {
        return nomeExibicao;
    }

    public void setNomeExibicao(String nomeExibicao) {
        this.nomeExibicao = nomeExibicao;
    }

    public String getLoginNormalizado() {
        return loginNormalizado;
    }

    public void setLoginNormalizado(String loginNormalizado) {
        this.loginNormalizado = loginNormalizado;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public void setSenhaHash(String senhaHash) {
        this.senhaHash = senhaHash;
    }

    public String getEmailContato() {
        return emailContato;
    }

    public void setEmailContato(String emailContato) {
        this.emailContato = emailContato;
    }

    public boolean isAutorizaEmail() {
        return autorizaEmail;
    }

    public void setAutorizaEmail(boolean autorizaEmail) {
        this.autorizaEmail = autorizaEmail;
    }
}
