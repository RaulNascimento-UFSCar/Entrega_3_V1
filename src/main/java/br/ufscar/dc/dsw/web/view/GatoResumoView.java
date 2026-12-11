package br.ufscar.dc.dsw.web.view;

import br.ufscar.dc.dsw.domain.EspecieAnimal;
import br.ufscar.dc.dsw.domain.FaixaEtaria;
import br.ufscar.dc.dsw.domain.Gato;
import br.ufscar.dc.dsw.domain.SexoGato;

/** Dados permitidos no cartão público; não contém conta, login ou contato privado. */
public record GatoResumoView(Long id, String nome, EspecieAnimal especie, String resumo,
                             FaixaEtaria faixaEtaria, SexoGato sexo) {

    private static final int LIMITE_RESUMO = 150;

    public static GatoResumoView de(Gato gato) {
        return new GatoResumoView(gato.getId(), gato.getNome(), gato.getEspecie(), resumir(gato.getDescricao()),
            gato.getFaixaEtaria(), gato.getSexo());
    }

    private static String resumir(String descricao) {
        String texto = descricao == null ? "" : descricao.trim();
        int quantidade = texto.codePointCount(0, texto.length());
        if (quantidade <= LIMITE_RESUMO) {
            return texto;
        }
        int fim = texto.offsetByCodePoints(0, LIMITE_RESUMO);
        return texto.substring(0, fim) + "…";
    }
}
