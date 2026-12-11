package br.ufscar.dc.dsw.web.view;

import br.ufscar.dc.dsw.domain.EspecieAnimal;
import br.ufscar.dc.dsw.domain.FaixaEtaria;
import br.ufscar.dc.dsw.domain.Gato;
import br.ufscar.dc.dsw.domain.SexoGato;

/** Projeção pública sem login, hash de senha ou contato privado. */
public record GatoDetalheView(
        Long id,
        String nome,
        EspecieAnimal especie,
        String descricao,
        FaixaEtaria faixaEtaria,
        SexoGato sexo,
        String responsavel) {

    public static GatoDetalheView de(Gato gato) {
        return new GatoDetalheView(gato.getId(), gato.getNome(), gato.getEspecie(), gato.getDescricao(),
            gato.getFaixaEtaria(), gato.getSexo(), gato.getUsuario().getNomeExibicao());
    }
}
