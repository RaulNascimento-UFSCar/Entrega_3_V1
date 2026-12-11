package br.ufscar.dc.dsw.controller;

import org.springframework.web.bind.annotation.RequestParam;
import br.ufscar.dc.dsw.domain.DisponibilidadeGato;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.List;
import br.ufscar.dc.dsw.service.impl.InteresseService;
import br.ufscar.dc.dsw.domain.AcaoContato;
import br.ufscar.dc.dsw.domain.EspecieAnimal;
import br.ufscar.dc.dsw.security.UsuarioDetails;
import br.ufscar.dc.dsw.service.spec.IGatoService;
import br.ufscar.dc.dsw.service.spec.RegistroNaoEncontradoException;
import br.ufscar.dc.dsw.service.spec.RegraNegocioException;
import br.ufscar.dc.dsw.web.form.DadosAnuncioForm;
import br.ufscar.dc.dsw.web.form.GatoForm;
import br.ufscar.dc.dsw.web.view.GatoDetalheView;
import br.ufscar.dc.dsw.web.view.GatoPainelView;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.view.RedirectView;

import java.util.stream.Collectors;

@Controller
public class GatoController {

    private final IGatoService gatoService;

    private final InteresseService interesses;

    @Autowired
    public GatoController(IGatoService gatoService, InteresseService interesses) {
        this.interesses = interesses;
        this.gatoService = gatoService;
    }

    @GetMapping("/gatos/meus")
    public String meusAnuncios(@AuthenticationPrincipal UsuarioDetails principal, Model model) {
        model.addAttribute("anuncios", gatoService.listarDoUsuario(principal.getUsuarioId()).stream()
            .map(GatoPainelView::de)
            .collect(Collectors.toList()));
        return "gato/lista";
    }

    @GetMapping("/gatos/{id}")
    public ModelAndView detalhe(@PathVariable Long id) {
        try {
            var pagina = new ModelAndView("gato/detalhe", "gato", GatoDetalheView.de(gatoService.buscarDisponivel(id)));
            pagina.addObject("temFoto", gatoService.idsComFoto(List.of(id)).contains(id));
            pagina.addObject("ocupacao", interesses.ocupacao(id));
            return pagina;
        } catch (RegistroNaoEncontradoException erro) {
            ModelAndView pagina = new ModelAndView("error");
            pagina.setStatus(HttpStatus.NOT_FOUND);
            pagina.addObject("status", HttpStatus.NOT_FOUND.value());
            pagina.addObject("mensagem", "Este anúncio está indisponível.");
            return pagina;
        }
    }

    @GetMapping("/gatos/novo")
    public String novoAnuncio(Model model) {
        model.addAttribute("form", new GatoForm());
        model.addAttribute("especies", EspecieAnimal.values());
        return "gato/cadastro";
    }

    @PostMapping("/gatos/{id}/excluir")
    public Object excluir(@PathVariable Long id, @AuthenticationPrincipal UsuarioDetails conta,
                          @RequestParam(defaultValue = "false") boolean confirmado, RedirectAttributes avisos) {
        if (!confirmado) {
            avisos.addFlashAttribute("erro", "Confirme a exclusão do anúncio.");
            return "redirect:/gatos/meus";
        }
        try {
            gatoService.excluir(conta.getUsuarioId(), id);
        } catch (org.springframework.dao.DataAccessException erro) {
            avisos.addFlashAttribute("erro", "Não foi possível excluir o anúncio. Tente novamente.");
            return "redirect:/gatos/meus";
        }
        return redirecionarAoPainel(avisos, "Anúncio excluído.");
    }

    @PostMapping("/gatos/{id}/contato")
    public String atualizarContato(@PathVariable Long id, @AuthenticationPrincipal UsuarioDetails conta,
                                   @RequestParam AcaoContato acao,
                                   @RequestParam(required = false) String contato,
                                   @RequestParam(defaultValue = "false") boolean autorizado,
                                   RedirectAttributes avisos) {
        try {
            gatoService.atualizarContato(conta.getUsuarioId(), id, acao, contato, autorizado);
            String mensagem = switch (acao) {
                case SALVAR -> "Contato autorizado e salvo.";
                case REVOGAR -> "Autorização revogada. Anúncio fora do catálogo.";
                case REMOVER -> "Contato removido. Anúncio fora do catálogo.";
            };
            avisos.addFlashAttribute("sucesso", mensagem);
        } catch (RegraNegocioException erro) {
            avisos.addFlashAttribute("erro", erro.getMessage());
        }
        return "redirect:/gatos/meus";
    }

    @PostMapping("/gatos/{id}/disponibilidade")
    public String definirDisponibilidade(@PathVariable Long id, @AuthenticationPrincipal UsuarioDetails conta,
            @RequestParam DisponibilidadeGato destino,
            RedirectAttributes avisos) {
        try {
            gatoService.definirDisponibilidade(conta.getUsuarioId(), id, destino);
            avisos.addFlashAttribute("sucesso", destino == DisponibilidadeGato.DISPONIVEL
                    ? "Anúncio disponível no catálogo." : "Anúncio retirado do catálogo.");
        } catch (RegraNegocioException erro) {
            avisos.addFlashAttribute("erro", erro.getMessage());
        }
        return "redirect:/gatos/meus";
    }

    @PostMapping("/gatos")
    public Object cadastrar(@Valid @ModelAttribute("form") GatoForm form,
                            BindingResult resultado,
                            Model model,
                            @AuthenticationPrincipal UsuarioDetails principal,
                            RedirectAttributes redirecionamento) {
        if (!resultado.hasErrors()) {
            try {
                gatoService.cadastrar(principal.getUsuarioId(), form.getNome(), form.getEspecie(), form.getDescricao(),
                    form.getFaixaEtaria(), form.getSexo(), form.getContato(), form.isAutorizaContato());
                return redirecionarAoPainel(redirecionamento, "Anúncio publicado.");
            } catch (RegraNegocioException erro) {
                resultado.reject("gato.regra", erro.getMessage());
            }
        }

        form.setAutorizaContato(false);
        model.addAttribute("especies", EspecieAnimal.values());
        return "gato/cadastro";
    }

    @GetMapping("/gatos/{id}/editar")
    public String editarAnuncio(@PathVariable Long id, @AuthenticationPrincipal UsuarioDetails principal, Model model) {
        model.addAttribute("form", DadosAnuncioForm.de(gatoService.buscarDoUsuario(principal.getUsuarioId(), id)));
        return exibirFormularioEdicao(model, id);
    }

    @PostMapping("/gatos/{id}/editar")
    public Object salvarEdicao(@PathVariable Long id, @Valid @ModelAttribute("form") DadosAnuncioForm form,
                               BindingResult resultado, Model model, @AuthenticationPrincipal UsuarioDetails principal,
                               RedirectAttributes redirecionamento) {
        Long usuarioId = principal.getUsuarioId();
        if (resultado.hasErrors()) {
            gatoService.buscarDoUsuario(usuarioId, id);
        } else {
            try {
                gatoService.editar(usuarioId, id, form.getNome(), form.getEspecie(), form.getDescricao(),
                    form.getFaixaEtaria(), form.getSexo());
                return redirecionarAoPainel(redirecionamento, "Anúncio atualizado.");
            } catch (RegraNegocioException erro) {
                resultado.reject("gato.regra", erro.getMessage());
            }
        }

        return exibirFormularioEdicao(model, id);
    }

    private String exibirFormularioEdicao(Model model, Long id) {
        model.addAttribute("anuncioId", id);
        model.addAttribute("especies", EspecieAnimal.values());
        return "gato/edicao";
    }

    private RedirectView redirecionarAoPainel(RedirectAttributes redirecionamento, String mensagem) {
        redirecionamento.addFlashAttribute("sucesso", mensagem);
        RedirectView redirect = new RedirectView("/gatos/meus", true);
        redirect.setStatusCode(HttpStatus.SEE_OTHER);
        return redirect;
    }
}
