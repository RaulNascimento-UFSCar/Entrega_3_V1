package br.ufscar.dc.dsw.controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
public class ErrorViewController implements ErrorController {

    @RequestMapping("/error")
    public String error(HttpServletRequest request, HttpServletResponse response, Model model) {
        Object statusAttribute = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = statusAttribute instanceof Integer value ? value : HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
        response.setStatus(status);

        model.addAttribute("status", status);
        model.addAttribute("mensagem", mensagemPara(status));
        return "error";
    }

    private String mensagemPara(int status) {
        if (status == HttpServletResponse.SC_NOT_FOUND) {
            return "A página que você procurou não foi encontrada.";
        }
        if (status == HttpServletResponse.SC_FORBIDDEN) {
            return "Você não tem permissão para acessar este conteúdo.";
        }
        return "Ocorreu um erro ao processar sua solicitação.";
    }
}
