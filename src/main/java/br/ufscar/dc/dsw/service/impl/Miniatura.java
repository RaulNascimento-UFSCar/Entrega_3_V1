package br.ufscar.dc.dsw.service.impl;

import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;

public final class Miniatura {
    private Miniatura() {}

    public static byte[] jpeg(byte[] foto) throws IOException {
        var original = ImageIO.read(new ByteArrayInputStream(foto));
        if (original == null) throw new IOException("Imagem armazenada ilegível.");
        double escala = Math.min(1.0, 320.0 / Math.max(original.getWidth(), original.getHeight()));
        if (escala == 1.0) return foto;
        int largura = Math.max(1, (int) Math.round(original.getWidth() * escala));
        int altura = Math.max(1, (int) Math.round(original.getHeight() * escala));
        var reduzida = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        var desenho = reduzida.createGraphics();
        try {
            desenho.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            desenho.drawImage(original, 0, 0, largura, altura, null);
        } finally {
            desenho.dispose();
        }
        var saida = new ByteArrayOutputStream();
        ImageIO.write(reduzida, "jpeg", saida);
        return saida.toByteArray();
    }
}
