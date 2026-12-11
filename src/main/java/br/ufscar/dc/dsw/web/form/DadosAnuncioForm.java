package br.ufscar.dc.dsw.web.form;

import br.ufscar.dc.dsw.domain.EspecieAnimal;
import br.ufscar.dc.dsw.domain.FaixaEtaria;
import br.ufscar.dc.dsw.domain.Gato;
import br.ufscar.dc.dsw.domain.SexoGato;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class DadosAnuncioForm {

    @NotBlank(message = "{gato.nome.obrigatorio}")
    @Size(max = 80, message = "{gato.nome.tamanho}")
    private String nome;

    @NotNull(message = "{gato.especie.obrigatoria}")
    private EspecieAnimal especie;

    @NotBlank(message = "{gato.descricao.obrigatoria}")
    @Size(max = 4000, message = "{gato.descricao.tamanho}")
    private String descricao;

    private FaixaEtaria faixaEtaria;

    private SexoGato sexo;

    public static DadosAnuncioForm de(Gato gato) {
        DadosAnuncioForm form = new DadosAnuncioForm();
        form.setNome(gato.getNome());
        form.setEspecie(gato.getEspecie());
        form.setDescricao(gato.getDescricao());
        form.setFaixaEtaria(gato.getFaixaEtaria());
        form.setSexo(gato.getSexo());
        return form;
    }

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

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public FaixaEtaria getFaixaEtaria() {
        return faixaEtaria;
    }

    public void setFaixaEtaria(FaixaEtaria faixaEtaria) {
        this.faixaEtaria = faixaEtaria;
    }

    public SexoGato getSexo() {
        return sexo;
    }

    public void setSexo(SexoGato sexo) {
        this.sexo = sexo;
    }
}
