package com.pos.util;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

public class EscPosImageUtil {

    // Algoritmo per convertire BufferedImage in comando ESC/POS (GS v 0)
    public static byte[] getLogoBytes(BufferedImage originalImage, int maxWidth) throws IOException {
        // 1. Ridimensiona mantenendo l'aspect ratio
        int width = originalImage.getWidth();
        int height = originalImage.getHeight();

        if (width > maxWidth) {
            height = (int) (height * ((double) maxWidth / width));
            width = maxWidth;
        }

        // Le stampanti termiche richiedono larghezza divisibile per 8
        if (width % 8 != 0) {
            width = width - (width % 8);
        }

        BufferedImage resized = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = resized.createGraphics();
        g.drawImage(originalImage, 0, 0, width, height, null);
        g.dispose();

        // 2. Converti i pixel in Bit (Raster Format)
        // Comando GS v 0 (ASCII: 29 118 48) - Raster Bit Image
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        // Header comando
        baos.write(new byte[]{0x1D, 0x76, 0x30, 0x00}); // GS v 0 m

        // xL, xH (Bytes di larghezza)
        int xL = (width / 8) % 256;
        int xH = (width / 8) / 256;
        baos.write(xL);
        baos.write(xH);

        // yL, yH (Bits di altezza)
        int yL = height % 256;
        int yH = height / 256;
        baos.write(yL);
        baos.write(yH);

        // Data processing
        int k = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x += 8) {
                int b = 0x00;
                for (int i = 0; i < 8; i++) {
                    if (x + i < width) {
                        int rgb = resized.getRGB(x + i, y);
                        // Estrai luminosità (se scuro < 128, allora è nero=1 per la stampante)
                        int red = (rgb >> 16) & 0xFF;
                        int green = (rgb >> 8) & 0xFF;
                        int blue = rgb & 0xFF;
                        double luminance = (red * 0.2126 + green * 0.7152 + blue * 0.0722);

                        if (luminance < 128) {
                            b |= (1 << (7 - i));
                        }
                    }
                }
                baos.write(b);
            }
        }

        return baos.toByteArray();
    }
}