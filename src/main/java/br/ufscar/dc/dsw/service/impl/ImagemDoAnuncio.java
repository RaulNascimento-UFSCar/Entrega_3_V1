package br.ufscar.dc.dsw.service.impl;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.*;
import javax.imageio.stream.MemoryCacheImageInputStream;

public final class ImagemDoAnuncio {
    private ImagemDoAnuncio() {}

    public static byte[] preparar(InputStream entrada, long maxPixels, long maxBytes) throws IOException {
        try (var fluxo = new MemoryCacheImageInputStream(entrada)) {
            var leitores = ImageIO.getImageReaders(fluxo);
            if (!leitores.hasNext()) throw new IOException("Formato desconhecido.");
            ImageReader leitor = leitores.next();
            try {
                String tipo = leitor.getFormatName();
                if (!tipo.equalsIgnoreCase("JPEG") && !tipo.equalsIgnoreCase("PNG"))
                    throw new IOException("Use JPEG ou PNG.");
                leitor.setInput(fluxo, true, true);
                int largura = leitor.getWidth(0);
                int altura = leitor.getHeight(0);
                if ((long) largura * altura > maxPixels)
                    throw new IOException("A resolução supera o limite de " + maxPixels + " pixels.");
                boolean[] aviso = {false};
                leitor.addIIOReadWarningListener((origem, mensagem) -> aviso[0] = true);
                BufferedImage original = leitor.read(0);
                if (aviso[0]) throw new IOException("Imagem incompleta.");
                BufferedImage rgb = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
                var desenho = rgb.createGraphics();
                try {
                    desenho.drawImage(original, 0, 0, Color.WHITE, null);
                } finally {
                    desenho.dispose();
                }
                var saida = new ByteArrayOutputStream();
                ImageIO.write(rgb, "jpeg", saida);
                if (saida.size() > Math.min(maxBytes, 16777215L))
                    throw new IOException("A imagem convertida excede o limite de armazenamento.");
                return saida.toByteArray();
            } finally {
                leitor.dispose();
            }
        }
    }
}
