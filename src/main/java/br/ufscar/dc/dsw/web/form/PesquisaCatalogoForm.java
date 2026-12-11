package br.ufscar.dc.dsw.web.form;

import br.ufscar.dc.dsw.domain.EspecieAnimal;
import br.ufscar.dc.dsw.domain.FaixaEtaria;
import br.ufscar.dc.dsw.domain.SexoGato;
import jakarta.validation.constraints.Size;

public class PesquisaCatalogoForm {

    @Size(max = 80, message = "{catalogo.nome.tamanho}")
    private String nome;
    private EspecieAnimal especie;
    private SexoGato sexo;
    private FaixaEtaria faixaEtaria;

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public EspecieAnimal getEspecie() {
        return especie;
    }

    public void setEspecie(EspecieAnimal especie) {
        this.especie = especie;
    }

    public SexoGato getSexo() {
        return sexo;
    }

    public void setSexo(SexoGato sexo) {
        this.sexo = sexo;
    }

    public FaixaEtaria getFaixaEtaria() {
        return faixaEtaria;
    }

    public void setFaixaEtaria(FaixaEtaria faixaEtaria) {
        this.faixaEtaria = faixaEtaria;
    }

    public boolean isFiltrada() {
        return (nome != null && nome.codePoints().anyMatch(codigo ->
                !Character.isWhitespace(codigo) && !Character.isSpaceChar(codigo)))
            || especie != null || sexo != null || faixaEtaria != null;
    }
}
