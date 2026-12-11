package br.ufscar.dc.dsw.controller;

import br.ufscar.dc.dsw.service.impl.ModeracaoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ModeracaoController {
    private final ModeracaoService moderacao;

    @Autowired
    public ModeracaoController(ModeracaoService moderacao) {
        this.moderacao = moderacao;
    }

    @GetMapping("/admin")
    public String painel(Model model) {
        model.addAttribute("contas", moderacao.contas());
        model.addAttribute("anuncios", moderacao.anuncios());
        return "admin/painel";
    }
}
