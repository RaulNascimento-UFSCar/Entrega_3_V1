package br.ufscar.dc.dsw.web.view;

public record OcupacaoAnuncio(long ativos, int limite) {
    public long vagasRestantes() {
        return Math.max(0L, limite - ativos);
    }
}
