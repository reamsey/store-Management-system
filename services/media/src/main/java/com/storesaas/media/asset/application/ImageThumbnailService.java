package com.storesaas.media.asset.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Optional;

/**
 * Generates resized PNG thumbnails for uploaded image files using JDK ImageIO.
 */
@Component
public class ImageThumbnailService {

    private final int maxDimension;

    public ImageThumbnailService(@Value("${media.thumbnail-max-dimension:256}") int maxDimension) {
        this.maxDimension = Math.max(32, maxDimension);
    }

    public Optional<byte[]> createPngThumbnail(byte[] originalBytes, String contentType) {
        if (contentType == null || !contentType.toLowerCase().startsWith("image/") || originalBytes == null || originalBytes.length == 0) {
            return Optional.empty();
        }
        try {
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(originalBytes));
            if (source == null || source.getWidth() <= 0 || source.getHeight() <= 0) {
                return Optional.empty();
            }
            double scale = Math.min(1.0, (double) maxDimension / Math.max(source.getWidth(), source.getHeight()));
            int targetWidth = Math.max(1, (int) Math.round(source.getWidth() * scale));
            int targetHeight = Math.max(1, (int) Math.round(source.getHeight() * scale));

            BufferedImage resized = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = resized.createGraphics();
            try {
                graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                graphics.drawImage(source, 0, 0, targetWidth, targetHeight, null);
            } finally {
                graphics.dispose();
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            if (!ImageIO.write(resized, "png", out)) {
                return Optional.empty();
            }
            return Optional.of(out.toByteArray());
        } catch (IOException ex) {
            return Optional.empty();
        }
    }
}
