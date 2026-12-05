package com.clothshop;

import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.Metadata;
import com.drew.metadata.exif.ExifIFD0Directory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Saves uploaded photos as resized JPEG files in the upload folder. */
@Service
public class ImageStorageService {
    private static final String PREFIX = "/uploads/";
    private static final int MAX_SIDE = 1200;
    private final Path dir;

    public ImageStorageService(@Value("${shop.upload-dir}") String uploadDir) throws IOException {
        this.dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(dir);
    }

    public Path getDir() { return dir; }

    public boolean isUploadUrl(String url) {
        return url != null && url.startsWith(PREFIX) && url.substring(PREFIX.length()).matches("[A-Za-z0-9._-]+");
    }

    public List<String> saveAll(List<MultipartFile> files) throws IOException {
        List<String> saved = new ArrayList<>();
        try {
            for (MultipartFile f : files) saved.add(save(f));
        } catch (IOException | RuntimeException e) {
            saved.forEach(this::delete);
            throw e;
        }
        return saved;
    }

    public String save(MultipartFile file) throws IOException {
        byte[] bytes = file.getBytes();
        BufferedImage src = ImageIO.read(new ByteArrayInputStream(bytes));
        if (src == null) {
            throw new IllegalArgumentException("\"" + file.getOriginalFilename() + "\" is not a JPG or PNG photo.");
        }
        BufferedImage img = rotate(toRgb(src), turnsFor(orientation(bytes)));
        double scale = Math.min(1.0, (double) MAX_SIDE / Math.max(img.getWidth(), img.getHeight()));
        int w = Math.max(1, (int) Math.round(img.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(img.getHeight() * scale));
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(img, 0, 0, w, h, null);
        g.dispose();

        String name = UUID.randomUUID() + ".jpg";
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(0.85f);
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(dir.resolve(name).toFile())) {
            writer.setOutput(ios);
            writer.write(null, new IIOImage(out, null, null), param);
        } finally {
            writer.dispose();
        }
        return PREFIX + name;
    }

    public byte[] read(String url) throws IOException {
        if (!isUploadUrl(url)) throw new IOException("Not an uploaded photo");
        return Files.readAllBytes(dir.resolve(url.substring(PREFIX.length())).normalize());
    }

    public void delete(String url) {
        if (!isUploadUrl(url)) return;
        try {
            Path p = dir.resolve(url.substring(PREFIX.length())).normalize();
            if (p.startsWith(dir)) Files.deleteIfExists(p);
        } catch (IOException ignored) { }
    }

    private BufferedImage toRgb(BufferedImage s) {
        BufferedImage r = new BufferedImage(s.getWidth(), s.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = r.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, r.getWidth(), r.getHeight());
        g.drawImage(s, 0, 0, null);
        g.dispose();
        return r;
    }

    private int orientation(byte[] bytes) {
        try {
            Metadata md = ImageMetadataReader.readMetadata(new ByteArrayInputStream(bytes));
            ExifIFD0Directory d = md.getFirstDirectoryOfType(ExifIFD0Directory.class);
            if (d != null && d.containsTag(ExifIFD0Directory.TAG_ORIENTATION)) {
                return d.getInt(ExifIFD0Directory.TAG_ORIENTATION);
            }
        } catch (Exception ignored) { }
        return 1;
    }

    private int turnsFor(int orientation) {
        return switch (orientation) { case 6 -> 1; case 3 -> 2; case 8 -> 3; default -> 0; };
    }

    private BufferedImage rotate(BufferedImage s, int turns) {
        if (turns == 0) return s;
        int w = s.getWidth(), h = s.getHeight();
        boolean swap = turns % 2 == 1;
        BufferedImage r = new BufferedImage(swap ? h : w, swap ? w : h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = r.createGraphics();
        AffineTransform t = new AffineTransform();
        t.translate(r.getWidth() / 2.0, r.getHeight() / 2.0);
        t.rotate(Math.PI / 2 * turns);
        t.translate(-w / 2.0, -h / 2.0);
        g.drawImage(s, t, null);
        g.dispose();
        return r;
    }
}
