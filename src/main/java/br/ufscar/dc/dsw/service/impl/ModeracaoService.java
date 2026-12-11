package br.ufscar.dc.dsw.service.impl;

import br.ufscar.dc.dsw.dao.IGatoDAO;
import br.ufscar.dc.dsw.dao.IUsuarioDAO;
import br.ufscar.dc.dsw.web.view.AnuncioModeracao;
import br.ufscar.dc.dsw.web.view.ContaModeracao;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ModeracaoService {
    private final IUsuarioDAO contas;
    private final IGatoDAO anuncios;

    @Autowired
    public ModeracaoService(IUsuarioDAO contas, IGatoDAO anuncios) {
        this.contas = contas;
        this.anuncios = anuncios;
    }

    public List<ContaModeracao> contas() {
        return contas.listarParaModeracao();
    }

    public List<AnuncioModeracao> anuncios() {
        return anuncios.listarParaModeracao();
    }
}
