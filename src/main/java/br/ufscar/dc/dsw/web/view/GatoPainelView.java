package br.ufscar.dc.dsw.web.view;

import br.ufscar.dc.dsw.domain.DisponibilidadeGato;
import br.ufscar.dc.dsw.domain.EspecieAnimal;
import br.ufscar.dc.dsw.domain.FaixaEtaria;
import br.ufscar.dc.dsw.domain.Gato;
import br.ufscar.dc.dsw.domain.SexoGato;

import java.time.LocalDateTime;

public record GatoPainelView(
        Long id,
        String nome,
        EspecieAnimal especie,
        String descricao,
        boolean disponivel,
        String faixaEtaria,
        String sexo,
        LocalDateTime dataCadastro,
        String contato,
        boolean autorizaContato) {

    public static GatoPainelView de(Gato gato) {
        return new GatoPainelView(
            gato.getId(), gato.getNome(), gato.getEspecie(), gato.getDescricao(),
            gato.getDisponibilidade() == DisponibilidadeGato.DISPONIVEL,
            faixaEtaria(gato.getFaixaEtaria()), sexo(gato.getSexo()), gato.getDataCadastro(),
            gato.getContato(), gato.isAutorizaContato());
    }

    private static String faixaEtaria(FaixaEtaria faixa) {
        if (faixa == null) {
            return "Não informada";
        }
        return switch (faixa) {
            case FILHOTE -> "Filhote";
            case ADULTO -> "Adulto";
            case IDOSO -> "Idoso";
        };
    }

    private static String sexo(SexoGato sexo) {
        if (sexo == null) {
            return "Não informado";
        }
        return sexo == SexoGato.MACHO ? "Macho" : "Fêmea";
    }
}
