package br.ufscar.dc.dsw.controller;

import br.ufscar.dc.dsw.security.UsuarioDetails;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Disponibiliza a condição de sessão ativa para o cabeçalho comum das páginas. */
@ControllerAdvice
public class UsuarioLogadoAdvice {

    @ModelAttribute("moderador")
    public boolean moderador(Authentication conta) {
        return conta != null && conta.getAuthorities().stream()
            .anyMatch(papel -> papel.getAuthority().equals("ROLE_ADMIN"));
    }

    @ModelAttribute("usuarioLogado")
    public boolean usuarioLogado() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getPrincipal() instanceof UsuarioDetails;
    }
}
