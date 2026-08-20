package com.terrum.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
class LocalStorageService implements StorageService {
    private static final Set<String> SAFE_CATEGORIES = Set.of("cover", "gallery_image", "plan");

    private final Path root;
    private final String publicBaseUrl;

    LocalStorageService(LocalStorageProperties properties) {
        this.root = Path.of(properties.localRoot()).toAbsolutePath().normalize();
        this.publicBaseUrl = removeTrailingSlash(properties.publicBaseUrl());
    }

    @Override
    public StoredFile storeProjectFile(Long projectId, String category, MultipartFile file, String extension) throws IOException {
        String safeCategory = normalizeCategory(category);
        String safeExtension = normalizeExtension(extension);
        Path projectDirectory = root.resolve("projects").resolve(String.valueOf(projectId)).resolve(safeCategory).normalize();
        ensureInsideRoot(projectDirectory);
        Files.createDirectories(projectDirectory);

        String filename = UUID.randomUUID() + "." + safeExtension;
        Path destination = projectDirectory.resolve(filename).normalize();
        ensureInsideRoot(destination);

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);
        }

        String storageKey = root.relativize(destination).toString().replace('\\', '/');
        return new StoredFile(storageKey, publicBaseUrl + "/" + storageKey);
    }

    @Override
    public void delete(String storageKey) throws IOException {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        Path target = root.resolve(storageKey).normalize();
        ensureInsideRoot(target);
        Files.deleteIfExists(target);
    }

    @Override
    public StoredResource load(String storageKey, String contentType) throws IOException {
        Path target = root.resolve(storageKey).normalize();
        ensureInsideRoot(target);
        Resource resource = new UrlResource(target.toUri());
        if (!resource.exists() || !resource.isReadable()) {
            throw new IOException("Archivo no disponible");
        }
        return new StoredResource(resource, contentType);
    }

    Path root() {
        return root;
    }

    private String normalizeCategory(String category) {
        String normalized = category == null ? "" : category.toLowerCase(Locale.ROOT);
        if (!SAFE_CATEGORIES.contains(normalized)) {
            throw new IllegalArgumentException("Categoria de almacenamiento no permitida");
        }
        return normalized;
    }

    private String normalizeExtension(String extension) {
        String normalized = extension == null ? "" : extension.toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9]{2,5}")) {
            throw new IllegalArgumentException("Extension de archivo no permitida");
        }
        return normalized;
    }

    private void ensureInsideRoot(Path path) {
        if (!path.toAbsolutePath().normalize().startsWith(root)) {
            throw new IllegalArgumentException("Ruta de almacenamiento no permitida");
        }
    }

    private String removeTrailingSlash(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}
