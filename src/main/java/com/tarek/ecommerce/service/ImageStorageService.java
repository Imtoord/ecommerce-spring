package com.tarek.ecommerce.service;

import com.tarek.ecommerce.config.AppProperties;
import com.tarek.ecommerce.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Replaces the Node multer + sharp pipeline: validate the mime type, resize to the
 * per-resource box, write a JPEG into uploads/{folder} and return the public URL.
 */
@Service
public class ImageStorageService {

    private static final Set<String> ALLOWED = Set.of("image/png", "image/jpg", "image/jpeg");

    private final AppProperties properties;

    public ImageStorageService(AppProperties properties) {
        this.properties = properties;
    }

    /**
     * @param folder  uploads subfolder, e.g. "products"
     * @param prefix  filename prefix, e.g. "products-cover"
     * @param width   target width in px
     * @param height  target height in px
     */
    public String store(MultipartFile file, String folder, String prefix, int width, int height) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!ALLOWED.contains(contentType)) {
            throw new ApiException("Only Image is allowed", HttpStatus.UNAUTHORIZED);
        }

        String filename = "%s-%s-%d.jpeg".formatted(prefix, UUID.randomUUID(), System.currentTimeMillis());
        Path directory = Paths.get(properties.uploadsDir(), folder).toAbsolutePath().normalize();
        Path target = directory.resolve(filename);

        try {
            Files.createDirectories(directory);
            BufferedImage source = ImageIO.read(file.getInputStream());
            if (source == null) {
                throw new ApiException("Only Image is allowed", HttpStatus.UNAUTHORIZED);
            }
            BufferedImage scaled = scale(source, width, height);
            writeJpeg(scaled, target, 0.9f);
        } catch (IOException ex) {
            throw new ApiException("Could not store the image: " + ex.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }

        return "%s/uploads/%s/%s".formatted(trimTrailingSlash(properties.host()), folder, filename);
    }

    private BufferedImage scale(BufferedImage source, int maxWidth, int maxHeight) {
        int width = source.getWidth();
        int height = source.getHeight();
        double ratio = Math.min((double) maxWidth / width, (double) maxHeight / height);
        int targetWidth = Math.max(1, (int) Math.round(width * ratio));
        int targetHeight = Math.max(1, (int) Math.round(height * ratio));

        BufferedImage rgb = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = rgb.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(java.awt.Color.WHITE);
            graphics.fillRect(0, 0, targetWidth, targetHeight);
            graphics.drawImage(source, 0, 0, targetWidth, targetHeight, null);
        } finally {
            graphics.dispose();
        }
        return rgb;
    }

    private void writeJpeg(BufferedImage image, Path target, float quality) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) {
            ImageIO.write(image, "jpeg", target.toFile());
            return;
        }
        ImageWriter writer = writers.next();
        try (OutputStream out = Files.newOutputStream(target);
             ImageOutputStream imageOut = ImageIO.createImageOutputStream(out)) {
            writer.setOutput(imageOut);
            ImageWriteParam params = writer.getDefaultWriteParam();
            params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            params.setCompressionQuality(quality);
            writer.write(null, new IIOImage(image, null, null), params);
        } finally {
            writer.dispose();
        }
    }

    private String trimTrailingSlash(String value) {
        return value != null && value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}
