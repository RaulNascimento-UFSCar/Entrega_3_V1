package br.ufscar.dc.dsw.web.view;

import java.time.LocalDateTime;

/** Na lista pessoal o título é o animal; na lista recebida é o nome de exibição do interessado. */
public interface SolicitacaoResumo {
    Long getId();
    String getTitulo();
    LocalDateTime getCriadoEm();
    LocalDateTime getEncerradoEm();
}
