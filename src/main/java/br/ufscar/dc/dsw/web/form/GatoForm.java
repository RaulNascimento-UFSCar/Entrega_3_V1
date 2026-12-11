package br.ufscar.dc.dsw.web.form;

import br.ufscar.dc.dsw.domain.Gato;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class GatoForm extends DadosAnuncioForm {

    @NotBlank(message = "{gato.contato.obrigatorio}")
    @Size(max = Gato.LIMITE_CONTATO, message = "{gato.contato.tamanho}")
    private String contato;

    @AssertTrue(message = "{gato.autorizaContato.obrigatoria}")
    private boolean autorizaContato;

    public String getContato() {
        return contato;
    }

    public void setContato(String contato) {
        this.contato = contato;
    }

    public boolean isAutorizaContato() {
        return autorizaContato;
    }

    public void setAutorizaContato(boolean autorizaContato) {
        this.autorizaContato = autorizaContato;
    }
}
