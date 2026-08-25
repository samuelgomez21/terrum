package com.terrum.projects.service;

import com.terrum.projects.dto.ProjectMediaCollectionResponse;
import com.terrum.projects.dto.ProjectMediaResponse;
import com.terrum.projects.entity.Project;
import com.terrum.projects.entity.ProjectDocument;
import com.terrum.projects.entity.ProjectDocumentType;
import com.terrum.projects.repository.ProjectDocumentRepository;
import com.terrum.projects.repository.ProjectRepository;
import com.terrum.storage.LocalStorageProperties;
import com.terrum.storage.StorageService;
import com.terrum.storage.StoredFile;
import com.terrum.storage.StoredResource;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProjectMediaService {
    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final Set<String> PLAN_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "application/pdf");
    private static final Map<String, String> EXTENSIONS_BY_TYPE = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "application/pdf", "pdf"
    );

    private final ProjectRepository projectRepository;
    private final ProjectDocumentRepository documentRepository;
    private final StorageService storageService;
    private final LocalStorageProperties properties;
    private final MediaContentValidator contentValidator;

    public ProjectMediaService(ProjectRepository projectRepository, ProjectDocumentRepository documentRepository, StorageService storageService, LocalStorageProperties properties, MediaContentValidator contentValidator) {
        this.projectRepository = projectRepository;
        this.documentRepository = documentRepository;
        this.storageService = storageService;
        this.properties = properties;
        this.contentValidator = contentValidator;
    }

    @Transactional(readOnly = true)
    public ProjectMediaCollectionResponse getProjectMedia(Long projectId) {
        ensureProjectExists(projectId);
        return toCollection(documentRepository.findByProjectIdAndActiveTrueOrderBySortOrderAscIdAsc(projectId));
    }

    @Transactional(readOnly = true)
    public ProjectMediaCollectionResponse getPublicProjectMedia(String slug) {
        Project project = projectRepository.findBySlugAndPublishedTrue(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado"));
        return toCollection(documentRepository.findByProjectIdAndActiveTrueOrderBySortOrderAscIdAsc(project.getId()));
    }

    @Transactional
    public ProjectMediaResponse uploadCover(Long projectId, MultipartFile file) {
        Project project = findProject(projectId);
        deactivateCurrent(projectId, ProjectDocumentType.COVER);
        ProjectDocument document = store(project, ProjectDocumentType.COVER, file, 0, IMAGE_TYPES, properties.maxImageSizeBytes());
        project.setMainImageUrl(document.getPublicUrl());
        return toResponse(document);
    }

    @Transactional
    public ProjectMediaResponse uploadGalleryImage(Long projectId, MultipartFile file) {
        Project project = findProject(projectId);
        int sortOrder = documentRepository.findByProjectIdAndActiveTrueOrderBySortOrderAscIdAsc(projectId).stream()
                .filter(document -> document.getType() == ProjectDocumentType.GALLERY_IMAGE)
                .mapToInt(ProjectDocument::getSortOrder)
                .max()
                .orElse(-1) + 1;
        return toResponse(store(project, ProjectDocumentType.GALLERY_IMAGE, file, sortOrder, IMAGE_TYPES, properties.maxImageSizeBytes()));
    }

    @Transactional
    public ProjectMediaResponse uploadPlan(Long projectId, MultipartFile file) {
        Project project = findProject(projectId);
        deactivateCurrent(projectId, ProjectDocumentType.PLAN);
        return toResponse(store(project, ProjectDocumentType.PLAN, file, 0, PLAN_TYPES, properties.maxPlanSizeBytes()));
    }

    @Transactional
    public void deleteDocument(Long projectId, Long documentId) {
        ProjectDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Archivo no encontrado"));
        if (!document.getProject().getId().equals(projectId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Archivo no encontrado");
        }
        document.setActive(false);
        if (document.getType() == ProjectDocumentType.COVER) {
            document.getProject().setMainImageUrl(null);
        }
        deletePhysicalFile(document);
    }

    @Transactional
    public void deleteCurrent(Long projectId, ProjectDocumentType type) {
        ensureProjectExists(projectId);
        deactivateCurrent(projectId, type);
        if (type == ProjectDocumentType.COVER) {
            projectRepository.findById(projectId).ifPresent(project -> project.setMainImageUrl(null));
        }
    }

    @Transactional(readOnly = true)
    public StoredResource loadPublicMedia(String storageKey) {
        ProjectDocument document = documentRepository.findFirstByStorageKeyAndActiveTrue(storageKey)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Archivo no encontrado"));
        if (!document.getProject().isPublished()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Archivo no encontrado");
        }
        try {
            return storageService.load(document.getStorageKey(), document.getContentType());
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Archivo no encontrado");
        }
    }

    private ProjectDocument store(Project project, ProjectDocumentType type, MultipartFile file, int sortOrder, Set<String> allowedTypes, long maxSize) {
        validate(file, allowedTypes, maxSize);
        String contentType = file.getContentType().toLowerCase(Locale.ROOT);
        try {
            StoredFile storedFile = storageService.storeProjectFile(project.getId(), type.name().toLowerCase(Locale.ROOT), file, EXTENSIONS_BY_TYPE.get(contentType));
            ProjectDocument document = new ProjectDocument();
            document.setProject(project);
            document.setType(type);
            document.setStorageKey(storedFile.storageKey());
            document.setPublicUrl(storedFile.publicUrl());
            document.setOriginalFilename(cleanFilename(file.getOriginalFilename()));
            document.setContentType(contentType);
            document.setSizeBytes(file.getSize());
            document.setSortOrder(sortOrder);
            return documentRepository.save(document);
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No fue posible guardar el archivo");
        }
    }

    private void validate(MultipartFile file, Set<String> allowedTypes, long maxSize) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Debes seleccionar un archivo valido");
        if (file.getSize() > maxSize) throw new IllegalArgumentException("El archivo supera el tamano maximo permitido");
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!allowedTypes.contains(contentType)) throw new IllegalArgumentException("Tipo de archivo no permitido");
        String originalFilename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        if (!hasSafeFilename(originalFilename)) throw new IllegalArgumentException("Nombre de archivo no permitido");
        String filename = originalFilename.toLowerCase(Locale.ROOT);
        String expectedExtension = EXTENSIONS_BY_TYPE.get(contentType);
        boolean validExtension = contentType.equals("image/jpeg")
                ? filename.endsWith(".jpg") || filename.endsWith(".jpeg")
                : filename.endsWith("." + expectedExtension);
        if (!validExtension) throw new IllegalArgumentException("Extension de archivo no permitida");

        String detectedMime = contentValidator.detectMimeType(file);
        if (!detectedMime.equals(contentType)) {
            throw new IllegalArgumentException("El contenido del archivo no coincide con un formato permitido o declarado");
        }
    }

    private void deactivateCurrent(Long projectId, ProjectDocumentType type) {
        documentRepository.findFirstByProjectIdAndTypeAndActiveTrueOrderByIdDesc(projectId, type).ifPresent(document -> {
            document.setActive(false);
            deletePhysicalFile(document);
        });
    }

    private void deletePhysicalFile(ProjectDocument document) {
        try {
            storageService.delete(document.getStorageKey());
        } catch (IOException ignored) {
            // Si falla borrar el archivo físico, se desactiva en base de datos y queda para limpieza operativa.
        }
    }

    private Project findProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado"));
    }

    private void ensureProjectExists(Long projectId) {
        if (!projectRepository.existsById(projectId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado");
    }

    private ProjectMediaCollectionResponse toCollection(List<ProjectDocument> documents) {
        ProjectMediaResponse cover = documents.stream().filter(document -> document.getType() == ProjectDocumentType.COVER).findFirst().map(this::toResponse).orElse(null);
        ProjectMediaResponse plan = documents.stream().filter(document -> document.getType() == ProjectDocumentType.PLAN).findFirst().map(this::toResponse).orElse(null);
        List<ProjectMediaResponse> gallery = documents.stream().filter(document -> document.getType() == ProjectDocumentType.GALLERY_IMAGE).map(this::toResponse).toList();
        return new ProjectMediaCollectionResponse(cover, gallery, plan);
    }

    private ProjectMediaResponse toResponse(ProjectDocument document) {
        return new ProjectMediaResponse(document.getId(), document.getType(), document.getPublicUrl(), document.getOriginalFilename(), document.getContentType(), fileKind(document.getContentType()), document.getSizeBytes(), document.getSortOrder());
    }

    private String fileKind(String contentType) {
        return "application/pdf".equals(contentType) ? "PDF" : "IMAGE";
    }

    private boolean hasSafeFilename(String filename) {
        return filename != null
                && !filename.isBlank()
                && !filename.contains("/")
                && !filename.contains("\\")
                && !filename.contains("..")
                && filename.chars().noneMatch(Character::isISOControl);
    }

    private String cleanFilename(String filename) {
        if (filename == null || filename.isBlank()) return "archivo";
        return filename.replaceAll("[\\r\\n\\/\\\\]", "_");
    }
}
