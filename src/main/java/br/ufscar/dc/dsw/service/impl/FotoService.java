package br.ufscar.dc.dsw.service.impl;

import br.ufscar.dc.dsw.dao.*;
import br.ufscar.dc.dsw.domain.*;
import br.ufscar.dc.dsw.service.spec.*;
import java.io.IOException;
import org.springframework.beans.factory.annotation.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional
public class FotoService {
    private final IGatoDAO gatos;
    private final IFotoDAO fotos;
    private final long maxBytes;
    private final long maxPixels;

    @Autowired
    public FotoService(IGatoDAO gatos, IFotoDAO fotos,
                       @Value("${foto.max-tamanho}") DataSize tamanho,
                       @Value("${foto.max-pixels}") long maxPixels) {
        this.gatos = gatos;
        this.fotos = fotos;
        this.maxBytes = tamanho.toBytes();
        this.maxPixels = maxPixels;
    }

    private Gato doResponsavel(Long id, Long dono) {
        return gatos.bloquearDoResponsavel(id, dono).orElseThrow(
                () -> new RegistroNaoEncontradoException("Anúncio não encontrado."));
    }

    public void salvar(Long id, Long dono, MultipartFile arquivo) {
        Gato gato = doResponsavel(id, dono);
        if (arquivo == null || arquivo.isEmpty())
            throw new RegraNegocioException("Escolha uma foto.");
        if (arquivo.getSize() > maxBytes)
            throw new RegraNegocioException("A foto excede o tamanho permitido.");
        byte[] dados;
        try (var entrada = arquivo.getInputStream()) {
            dados = ImagemDoAnuncio.preparar(entrada, maxPixels, maxBytes);
        } catch (IOException erro) {
            throw new RegraNegocioException("Confira se a foto é JPEG ou PNG, está íntegra e tem até "
                    + maxPixels + " pixels.");
        }
        FotoAnuncio foto = fotos.findByGato_Id(id).orElseGet(() -> new FotoAnuncio(gato));
        foto.substituir(dados);
        fotos.save(foto);
    }

    @Transactional(readOnly = true)
    public byte[] publica(Long id, boolean miniatura) throws IOException {
        byte[] dados = fotos.fotoPublica(id).orElseThrow(
                () -> new RegistroNaoEncontradoException("Foto indisponível."));
        return miniatura ? Miniatura.jpeg(dados) : dados;
    }

    public void remover(Long id, Long dono) {
        doResponsavel(id, dono);
        fotos.findByGato_Id(id).ifPresent(fotos::delete);
    }
}
