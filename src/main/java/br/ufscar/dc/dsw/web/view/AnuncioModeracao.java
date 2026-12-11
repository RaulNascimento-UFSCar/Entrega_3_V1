package br.ufscar.dc.dsw.web.view;

public interface AnuncioModeracao {
    Long getId();
    String getNome();
    String getResponsavel();
    br.ufscar.dc.dsw.domain.DisponibilidadeGato getSituacao();
}
