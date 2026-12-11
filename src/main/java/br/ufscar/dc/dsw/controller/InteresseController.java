package br.ufscar.dc.dsw.controller;

import org.springframework.beans.factory.annotation.Autowired;
import br.ufscar.dc.dsw.security.UsuarioDetails;
import br.ufscar.dc.dsw.service.impl.InteresseService;
import br.ufscar.dc.dsw.service.spec.IGatoService;
import br.ufscar.dc.dsw.service.spec.RegraNegocioException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller

public class InteresseController {
    private final IGatoService anuncios;
    private final InteresseService interesses;

    @Autowired
    public InteresseController(IGatoService anuncios, InteresseService interesses) {
        this.anuncios = anuncios;
        this.interesses = interesses;
    }

    @GetMapping("/interesses/{pedido}/contato")
    public String contato(@PathVariable Long pedido, @AuthenticationPrincipal UsuarioDetails conta,
                          jakarta.servlet.http.HttpServletResponse resposta, Model model) {
        resposta.setHeader("Cache-Control", "private, no-store");
        model.addAttribute("contato", interesses.contatoAutorizado(pedido, conta.getUsuarioId()));
        return "gato/contato";
    }

    @PostMapping("/interesses/{pedido}/cancelar")
    public String cancelar(@PathVariable Long pedido, @AuthenticationPrincipal UsuarioDetails conta,
                           RedirectAttributes avisos) {
        boolean cancelado = interesses.cancelar(pedido, conta.getUsuarioId());
        avisos.addFlashAttribute("sucesso", cancelado
                ? "Interesse cancelado." : "Esta solicitação já estava encerrada.");
        return "redirect:/interesses/meus";
    }

    @GetMapping("/interesses/meus")
    public String meus(@AuthenticationPrincipal UsuarioDetails conta, Model model) {
        model.addAttribute("solicitacoes", interesses.daConta(conta.getUsuarioId()));
        return "gato/meus-interesses";
    }

    @GetMapping("/gatos/{id}/interesses/recebidos")
    public String recebidos(@PathVariable Long id, @AuthenticationPrincipal UsuarioDetails conta, Model model) {
        Long dono = conta.getUsuarioId();
        model.addAttribute("nome", anuncios.buscarDoUsuario(dono, id).getNome());
        model.addAttribute("solicitacoes", interesses.recebidos(dono, id));
        return "gato/interesses-recebidos";
    }

    @GetMapping("/gatos/{id}/interesse")
    public String abrir(@PathVariable Long id, Model model) {
        model.addAttribute("nome", anuncios.buscarDisponivel(id).getNome());
        model.addAttribute("anuncioId", id);
        return "gato/interesse";
    }

    @PostMapping("/gatos/{id}/interesse")
    public String confirmar(@PathVariable Long id, @AuthenticationPrincipal UsuarioDetails conta,
                            RedirectAttributes avisos) {
        try {
            interesses.confirmar(id, conta.getUsuarioId());
            avisos.addFlashAttribute("sucesso", "Seu interesse foi registrado.");
        } catch (RegraNegocioException erro) {
            avisos.addFlashAttribute("erro", erro.getMessage());
        }
        return "redirect:/gatos/{id}";
    }
}
