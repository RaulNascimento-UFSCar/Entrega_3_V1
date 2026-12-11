package br.ufscar.dc.dsw.controller;

import org.springframework.beans.factory.annotation.Autowired;
import br.ufscar.dc.dsw.service.spec.IUsuarioService;
import br.ufscar.dc.dsw.service.spec.RegraNegocioException;
import br.ufscar.dc.dsw.web.form.CadastroUsuarioForm;
import br.ufscar.dc.dsw.security.UsuarioDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import jakarta.validation.Valid;
import br.ufscar.dc.dsw.web.form.PerfilForm;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.view.RedirectView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Objects;

@Controller
public class UsuarioController {

    private final IUsuarioService usuarioService;

    @Autowired
    public UsuarioController(IUsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/perfil")
    public String exibirPerfil(@AuthenticationPrincipal UsuarioDetails titular, Model model) {
        model.addAttribute("perfil", usuarioService.consultarPerfil(titular.getUsuarioId()));
        return "usuario/perfil";
    }

    @PostMapping("/perfil")
    public String atualizarPerfil(@AuthenticationPrincipal UsuarioDetails titular, PerfilForm form,
                                 Authentication autenticacao, HttpServletRequest request,
                                 HttpServletResponse response, Model model, RedirectAttributes redirect) {
        String login;
        try {
            login = usuarioService.atualizarPerfil(titular.getUsuarioId(), form.nomeExibicao(), form.login());
        } catch (RegraNegocioException erro) {
            model.addAttribute("perfil", usuarioService.consultarPerfil(titular.getUsuarioId()));
            model.addAttribute("tentativa", form);
            model.addAttribute("erroPerfil", erro.getMessage());
            return "usuario/perfil";
        }
        if (!login.equals(titular.getUsername())) {
            new SecurityContextLogoutHandler().logout(request, response, autenticacao);
            return "redirect:/login?perfilAlterado";
        }
        redirect.addFlashAttribute("sucesso", "Perfil atualizado.");
        return "redirect:/perfil";
    }

    @PostMapping("/perfil/excluir")
    public Object excluirConta(@AuthenticationPrincipal UsuarioDetails titular, HttpServletRequest request,
                               HttpServletResponse response, Authentication autenticacao, Model model,
                               @org.springframework.web.bind.annotation.RequestParam(defaultValue = "false") boolean confirmado) {
        try {
            if (usuarioService.excluirSeSemAnuncios(titular.getUsuarioId(), request.getParameter("senhaAtual"), confirmado)) {
                new SecurityContextLogoutHandler().logout(request, response, autenticacao);
                RedirectView destino = new RedirectView("/login?contaExcluida", true);
                destino.setStatusCode(HttpStatus.SEE_OTHER);
                return destino;
            }
            response.setStatus(HttpStatus.CONFLICT.value());
            model.addAttribute("erroExclusao", "Exclua primeiro os anúncios em Meus anúncios, inclusive os indisponíveis.");
        } catch (RegraNegocioException erro) {
            model.addAttribute("erroExclusao", erro.getMessage());
        } catch (org.springframework.dao.DataAccessException erro) {
            response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
            model.addAttribute("erroExclusao", "Não foi possível concluir a exclusão. Tente novamente.");
        }
        return exibirPerfil(titular, model);
    }

    @PostMapping("/perfil/senha")
    public String trocarSenha(@AuthenticationPrincipal UsuarioDetails titular, HttpServletRequest request,
                              HttpServletResponse response, Authentication autenticacao, Model model) {
        try {
            usuarioService.trocarSenha(titular.getUsuarioId(), request.getParameter("senhaAtual"),
                request.getParameter("novaSenha"), request.getParameter("confirmacao"));
        } catch (RegraNegocioException erro) {
            model.addAttribute("perfil", usuarioService.consultarPerfil(titular.getUsuarioId()));
            model.addAttribute("erroSenha", erro.getMessage());
            return "usuario/perfil";
        }
        new SecurityContextLogoutHandler().logout(request, response, autenticacao);
        return "redirect:/login?senhaAlterada";
    }

    @GetMapping("/usuarios/cadastro")
    public String exibirCadastro(Model model) {
        model.addAttribute("form", new CadastroUsuarioForm());
        return "usuario/cadastro";
    }

    @PostMapping("/usuarios/cadastro")
    public Object cadastrar(@Valid @ModelAttribute("form") CadastroUsuarioForm form,
                            BindingResult resultado,
                            RedirectAttributes redirecionamento) {
        if (!Objects.equals(form.getSenha(), form.getConfirmacaoSenha())) {
            resultado.rejectValue("confirmacaoSenha", "cadastro.confirmacao.diferente",
                "As senhas não coincidem.");
        }

        if (resultado.hasErrors()) {
            form.limparSenhas();
            return "usuario/cadastro";
        }

        try {
            usuarioService.cadastrar(form.getNomeExibicao(), form.getLogin(), form.getSenha());
        } catch (RegraNegocioException erro) {
            resultado.reject("cadastro.regra", erro.getMessage());
            form.limparSenhas();
            return "usuario/cadastro";
        }

        redirecionamento.addFlashAttribute("sucesso", "Conta criada. Agora entre com seu login e senha.");
        RedirectView redirect = new RedirectView("/login", true);
        redirect.setStatusCode(HttpStatus.SEE_OTHER);
        return redirect;
    }
}
