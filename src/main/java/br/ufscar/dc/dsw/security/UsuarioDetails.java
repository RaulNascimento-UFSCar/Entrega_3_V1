package br.ufscar.dc.dsw.security;

import br.ufscar.dc.dsw.domain.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

/** Principal autenticado da aplicação; não contém campos editáveis pelo formulário. */
public final class UsuarioDetails implements UserDetails {

    private static final long serialVersionUID = 1L;

    private final boolean administrador;
    private final Long usuarioId;
    private final String loginNormalizado;
    private final String senhaHash;

    public UsuarioDetails(Usuario usuario) {
        this.administrador = usuario.isAdministrador();
        this.usuarioId = usuario.getId();
        this.loginNormalizado = usuario.getLoginNormalizado();
        this.senhaHash = usuario.getSenhaHash();
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return administrador ? List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN")) : List.of();
    }

    @Override
    public String getPassword() {
        return senhaHash;
    }

    @Override
    public String getUsername() {
        return loginNormalizado;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public boolean equals(Object objeto) {
        if (this == objeto) {
            return true;
        }
        if (!(objeto instanceof UsuarioDetails outro)) {
            return false;
        }
        return Objects.equals(usuarioId, outro.usuarioId);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(usuarioId);
    }

    @Override
    public String toString() {
        return "UsuarioDetails{id=" + usuarioId + ", login='" + loginNormalizado + "'}";
    }
}
