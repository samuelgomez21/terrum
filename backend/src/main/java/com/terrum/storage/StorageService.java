package com.terrum.storage;

import java.io.IOException;
import org.springframework.web.multipart.MultipartFile;

public interface StorageService {
    StoredFile storeProjectFile(Long projectId, String category, MultipartFile file, String extension) throws IOException;

    void delete(String storageKey) throws IOException;

    StoredResource load(String storageKey, String contentType) throws IOException;
}
