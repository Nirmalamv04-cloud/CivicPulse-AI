package com.civicpulse.common.storage;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/** Storage abstraction. The local-disk implementation can be replaced by S3 etc. without touching callers. */
public interface FileStorageService {

    /** Validates and stores the file below the given logical directory (e.g. "complaints/12"). */
    StoredFile store(MultipartFile file, String directory);

    /** Loads a previously stored file by its storage key. */
    Resource load(String storageKey);

    /** Deletes a stored file; missing files are ignored. */
    void delete(String storageKey);
}
