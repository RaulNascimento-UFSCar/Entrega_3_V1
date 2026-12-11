package br.ufscar.dc.dsw.controller;

import org.springframework.beans.factory.annotation.Autowired;
import java.io.IOException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import br.ufscar.dc.dsw.security.UsuarioDetails;
import br.ufscar.dc.dsw.service.impl.FotoService;
import br.ufscar.dc.dsw.service.spec.RegraNegocioException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/gatos/{id}/foto")
public class FotoController {
    private final FotoService fotos;

    @Autowired
    public FotoController(FotoService fotos) {
        this.fotos = fotos;
    }

    @GetMapping(produces = "image/jpeg")
    @ResponseBody
    public ResponseEntity<byte[]> exibir(@PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean miniatura) throws IOException {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.IMAGE_JPEG)
                .body(fotos.publica(id, miniatura));
    }

    @PostMapping
    public String salvar(@PathVariable Long id, @AuthenticationPrincipal UsuarioDetails conta,
                         @RequestParam(required = false) MultipartFile arquivo, RedirectAttributes avisos) {
        try {
            fotos.salvar(id, conta.getUsuarioId(), arquivo);
            avisos.addFlashAttribute("sucesso", "Foto salva.");
        } catch (RegraNegocioException erro) {
            avisos.addFlashAttribute("erro", erro.getMessage());
        }
        return "redirect:/gatos/meus";
    }

    @PostMapping("/remover")
    public String remover(@PathVariable Long id, @AuthenticationPrincipal UsuarioDetails conta,
                          RedirectAttributes avisos) {
        fotos.remover(id, conta.getUsuarioId());
        avisos.addFlashAttribute("sucesso", "Anúncio sem foto.");
        return "redirect:/gatos/meus";
    }
}
