package br.ufscar.dc.dsw.controller;

import org.springframework.beans.factory.annotation.Autowired;
import br.ufscar.dc.dsw.domain.EspecieAnimal;
import br.ufscar.dc.dsw.domain.FaixaEtaria;
import br.ufscar.dc.dsw.domain.SexoGato;
import br.ufscar.dc.dsw.service.spec.IGatoService;
import br.ufscar.dc.dsw.web.form.PesquisaCatalogoForm;
import br.ufscar.dc.dsw.web.view.GatoResumoView;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

@Controller
public class HomeController {

    private final IGatoService gatoService;

    @Autowired
    public HomeController(IGatoService gatoService) {
        this.gatoService = gatoService;
    }

    @GetMapping("/")
    public String home(@Valid @ModelAttribute("filtros") PesquisaCatalogoForm filtros, BindingResult resultado,
                       Model model, HttpServletResponse resposta) {
        model.addAttribute("especies", EspecieAnimal.values());
        model.addAttribute("sexos", SexoGato.values());
        model.addAttribute("faixasEtarias", FaixaEtaria.values());

        if (resultado.hasErrors()) {
            resposta.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return "home";
        }

        var gatos = gatoService.pesquisarDisponiveisPublicamente(
                filtros.getNome(), filtros.getEspecie(), filtros.getSexo(), filtros.getFaixaEtaria()).stream()
            .map(GatoResumoView::de)
            .toList();
        model.addAttribute("gatos", gatos);
        model.addAttribute("comFoto", gatoService.idsComFoto(gatos.stream().map(GatoResumoView::id).toList()));
        return "home";
    }
}
