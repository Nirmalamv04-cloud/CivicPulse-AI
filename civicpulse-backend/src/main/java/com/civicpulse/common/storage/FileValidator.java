package com.civicpulse.common.storage;

import com.civicpulse.common.exception.FileStorageException;
import com.civicpulse.common.exception.InvalidFileException;
import com.civicpulse.config.CivicPulseProperties;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/**
 * Secure upload validation: size limit, whitelist of types, and content sniffing by magic bytes
 * (the client-supplied file name and Content-Type are never trusted on their own).
 */
@Component
public class FileValidator {

    public record ValidatedFile(String contentType, String extension, String safeName, long size) {
    }

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp");

    private final Set<String> allowedTypes = new HashSet<>();
    private final long maxBytes;

    public FileValidator(CivicPulseProperties properties) {
        properties.storage().allowedContentTypes()
                .forEach(t -> allowedTypes.add(t.trim().toLowerCase(Locale.ROOT)));
        this.maxBytes = properties.storage().maxFileSize().toBytes();
    }

    public ValidatedFile validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Uploaded file is empty");
        }
        if (file.getSize() > maxBytes) {
            throw new InvalidFileException("File exceeds the maximum allowed size of " + (maxBytes / (1024 * 1024)) + " MB");
        }

        String detected = detectContentType(file);
        if (detected == null || !allowedTypes.contains(detected) || !EXTENSIONS.containsKey(detected)) {
            throw new InvalidFileException("Unsupported file type. Allowed types: " + allowedTypes);
        }

        String declared = file.getContentType();
        if (declared != null && !declared.isBlank()) {
            String normalized = declared.toLowerCase(Locale.ROOT).split(";")[0].trim();
            if ("image/jpg".equals(normalized)) {
                normalized = "image/jpeg";
            }
            if (!normalized.equals(detected)) {
                throw new InvalidFileException("File content does not match its declared type");
            }
        }

        String ext = EXTENSIONS.get(detected);
        return new ValidatedFile(detected, ext, sanitizeName(file.getOriginalFilename(), ext), file.getSize());
    }

    private String detectContentType(MultipartFile file) {
        byte[] h;
        try (InputStream in = file.getInputStream()) {
            h = in.readNBytes(12);
        } catch (IOException e) {
            throw new FileStorageException("Could not read the uploaded file", e);
        }
        if (h.length >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (h.length >= 8 && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G'
                && h[4] == 0x0D && h[5] == 0x0A && h[6] == 0x1A && h[7] == 0x0A) {
            return "image/png";
        }
        if (h.length >= 12 && "RIFF".equals(new String(h, 0, 4, StandardCharsets.US_ASCII))
                && "WEBP".equals(new String(h, 8, 4, StandardCharsets.US_ASCII))) {
            return "image/webp";
        }
        return null;
    }

    private String sanitizeName(String original, String ext) {
        String name = StringUtils.getFilename(original);
        if (name == null || name.isBlank()) {
            return "file." + ext;
        }
        name = name.replaceAll("[\\p{Cntrl}\"\\\\/]", "_").trim();
        if (name.length() > 150) {
            name = name.substring(name.length() - 150);
        }
        return name.isBlank() ? "file." + ext : name;
    }
}
