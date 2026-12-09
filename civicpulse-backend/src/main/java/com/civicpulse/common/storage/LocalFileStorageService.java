package com.civicpulse.common.storage;

import com.civicpulse.common.exception.FileStorageException;
import com.civicpulse.common.exception.ResourceNotFoundException;
import com.civicpulse.config.CivicPulseProperties;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Stores files on local disk below a configurable root. Files get random names; the root can never be escaped. */
@Service
@ConditionalOnProperty(name = "civicpulse.storage.type", havingValue = "local")
public class LocalFileStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalFileStorageService.class);

    private final Path root;
    private final FileValidator validator;
    private final Clock clock;

    public LocalFileStorageService(CivicPulseProperties properties, FileValidator validator, Clock clock) {
        this.root = Path.of(properties.storage().localRoot()).toAbsolutePath().normalize();
        this.validator = validator;
        this.clock = clock;
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create storage root " + root, e);
        }
    }

    @Override
    public StoredFile store(MultipartFile file, String directory) {
        FileValidator.ValidatedFile validated = validator.validate(file);

        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        String key = "%s/%d/%02d/%s.%s".formatted(directory, today.getYear(), today.getMonthValue(),
                UUID.randomUUID(), validated.extension());

        Path target = resolveSafely(key);
        try {
            Files.createDirectories(target.getParent());
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new FileStorageException("Failed to store the uploaded file", e);
        }
        return new StoredFile(key, validated.safeName(), validated.contentType(), validated.size());
    }

    @Override
    public Resource load(String storageKey) {
        Path path = resolveSafely(storageKey);
        if (!Files.isRegularFile(path)) {
            throw new ResourceNotFoundException("Stored file was not found");
        }
        return new FileSystemResource(path);
    }

    @Override
    public void delete(String storageKey) {
        try {
            Files.deleteIfExists(resolveSafely(storageKey));
        } catch (IOException e) {
            log.warn("Could not delete stored file {}", storageKey, e);
        }
    }

    private Path resolveSafely(String key) {
        Path resolved = root.resolve(key).normalize();
        if (!resolved.startsWith(root)) {
            throw new FileStorageException("Invalid storage key", null);
        }
        return resolved;
    }
}
