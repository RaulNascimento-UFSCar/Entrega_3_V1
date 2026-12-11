package br.ufscar.dc.dsw.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class SessaoUsuarioService {
    private final SessionRegistry registro;

    @Autowired
    public SessaoUsuarioService(SessionRegistry registro) {
        this.registro = registro;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void revogarAposCommit(Long usuarioId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                for (Object principal : registro.getAllPrincipals()) {
                    if (principal instanceof UsuarioDetails titular && usuarioId.equals(titular.getUsuarioId())) {
                        registro.getAllSessions(titular, false).forEach(SessionInformation::expireNow);
                    }
                }
            }
        });
    }
}
