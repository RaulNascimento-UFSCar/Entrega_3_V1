package br.ufscar.dc.dsw.controller;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
public class ErroDeUploadAdvice {
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String arquivoGrande(RedirectAttributes avisos) {
        avisos.addFlashAttribute("erro", "Arquivo muito grande. Escolha uma foto menor.");
        return "redirect:/gatos/meus";
    }
}
