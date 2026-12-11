package br.ufscar.dc.dsw.security;

import org.springframework.beans.factory.annotation.Autowired;
import br.ufscar.dc.dsw.dao.IUsuarioDAO;
import br.ufscar.dc.dsw.domain.LoginCanonico;
import br.ufscar.dc.dsw.domain.Usuario;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UsuarioDetailsServiceImpl implements UserDetailsService {

    private static final String ERRO_CREDENCIAIS = "Login ou senha inválidos.";

    private final IUsuarioDAO usuarioDAO;

    @Autowired
    public UsuarioDetailsServiceImpl(IUsuarioDAO usuarioDAO) {
        this.usuarioDAO = usuarioDAO;
    }

    @Override
    public UserDetails loadUserByUsername(String loginInformado) throws UsernameNotFoundException {
        String loginNormalizado = LoginCanonico.normalizar(loginInformado);
        Usuario usuario = usuarioDAO.findByLoginNormalizado(loginNormalizado)
            .orElseThrow(() -> new UsernameNotFoundException(ERRO_CREDENCIAIS));
        return new UsuarioDetails(usuario);
    }
}
