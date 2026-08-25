package com.terrum.projects.service;

import com.terrum.leads.entity.LeadStatus;
import com.terrum.leads.repository.LeadRepository;
import com.terrum.projects.dto.AdminDashboardResponse;
import com.terrum.projects.dto.CreateLotRequest;
import com.terrum.projects.dto.CreateProjectRequest;
import com.terrum.projects.dto.LotSummaryResponse;
import com.terrum.projects.dto.ProjectSummaryResponse;
import com.terrum.projects.dto.UpdateProjectRequest;
import com.terrum.projects.entity.Lot;
import com.terrum.projects.entity.LotStatus;
import com.terrum.projects.entity.Project;
import com.terrum.projects.entity.ProjectStatus;
import com.terrum.projects.repository.ProjectRepository;
import com.terrum.projects.repository.ProjectDocumentRepository;
import com.terrum.projects.repository.LotRepository;
import com.terrum.shared.pagination.PageResponse;
import com.terrum.shared.pagination.PaginationGuard;
import com.terrum.shared.persistence.LikePattern;
import com.terrum.storage.StorageService;
import java.io.IOException;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class AdminProjectService {

    private static final Logger log = LoggerFactory.getLogger(AdminProjectService.class);

    private final ProjectRepository projectRepository;
    private final LotRepository lotRepository;
    private final LeadRepository leadRepository;
    private final ProjectSlugService projectSlugService;
    private final ProjectDocumentRepository projectDocumentRepository;
    private final StorageService storageService;

    public AdminProjectService(
            ProjectRepository projectRepository,
            LotRepository lotRepository,
            LeadRepository leadRepository,
            ProjectSlugService projectSlugService,
            ProjectDocumentRepository projectDocumentRepository,
            StorageService storageService
    ) {
        this.projectRepository = projectRepository;
        this.lotRepository = lotRepository;
        this.leadRepository = leadRepository;
        this.projectSlugService = projectSlugService;
        this.projectDocumentRepository = projectDocumentRepository;
        this.storageService = storageService;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProjectSummaryResponse> findProjects(String search, ProjectStatus status, int page, int size) {
        int safePage = PaginationGuard.requirePageInRange(page, PaginationGuard.MAX_ADMIN_PAGE);
        int safeSize = Math.clamp(size, 1, 50);
        String searchPattern = LikePattern.containsLowercase(search);

        Page<Long> projectIds = projectRepository.searchProjectIds(
                searchPattern,
                status,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );

        Map<Long, Project> projectsById = projectRepository.findByIdIn(projectIds.getContent()).stream()
                .collect(Collectors.toMap(Project::getId, Function.identity()));

        return PageResponse.from(projectIds.map(id -> toResponse(projectsById.get(id))));
    }

    @Transactional
    public ProjectSummaryResponse createProject(CreateProjectRequest request) {
        validateUniqueLotCodes(request);

        Project project = new Project();
        project.setName(request.name().trim());
        project.setSlug(projectSlugService.generateUniqueSlug(request.name()));
        project.setLocation(request.location().trim());
        project.setDescription(request.description().trim());
        project.setShortDescription(cleanNullable(request.shortDescription()));
        project.setStatus(request.status());
        project.setStartingPrice(request.startingPrice());
        project.setAreaRange(request.areaRange().trim());
        project.setFeatured(Boolean.TRUE.equals(request.featured()));
        project.setPublished(request.published() == null || request.published());
        project.setSortOrder(request.sortOrder() == null ? 0 : Math.max(request.sortOrder(), 0));
        project.setMainImageUrl(cleanNullable(request.mainImageUrl()));
        project.setMetaTitle(cleanNullable(request.metaTitle()));
        project.setMetaDescription(cleanNullable(request.metaDescription()));

        request.lots().forEach(lotRequest -> project.addLot(toLot(lotRequest)));

        Project savedProject = projectRepository.save(project);
        return toResponse(savedProject);
    }

    @Transactional(readOnly = true)
    public ProjectSummaryResponse findProjectById(Long id) {
        Project project = projectRepository.findWithLotsById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado"));
        return toResponse(project);
    }

    @Transactional
    public ProjectSummaryResponse updateProject(Long id, UpdateProjectRequest request) {
        Project project = projectRepository.findWithLotsById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado"));

        project.setName(request.name().trim());
        project.setLocation(request.location().trim());
        project.setDescription(request.description().trim());
        project.setShortDescription(cleanNullable(request.shortDescription()));
        project.setStatus(request.status());
        project.setStartingPrice(request.startingPrice());
        project.setAreaRange(request.areaRange().trim());
        project.setFeatured(Boolean.TRUE.equals(request.featured()));
        project.setPublished(Boolean.TRUE.equals(request.published()));
        project.setSortOrder(request.sortOrder() == null ? 0 : Math.max(request.sortOrder(), 0));
        project.setMainImageUrl(cleanNullable(request.mainImageUrl()));
        project.setMetaTitle(cleanNullable(request.metaTitle()));
        project.setMetaDescription(cleanNullable(request.metaDescription()));

        return toResponse(project);
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboard() {
        return new AdminDashboardResponse(
                projectRepository.count(),
                lotRepository.countByStatus(LotStatus.AVAILABLE),
                lotRepository.countByStatus(LotStatus.RESERVED),
                lotRepository.countByStatus(LotStatus.SOLD),
                leadRepository.countByStatus(LeadStatus.NEW)
        );
    }

    @Transactional
    public void deleteProject(Long id) {
        Project project = projectRepository.findWithLotsById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado"));

        if (leadRepository.existsByProjectId(id) || leadRepository.existsByLotProjectId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este proyecto no puede eliminarse porque tiene contactos asociados.");
        }

        List<String> storageKeys = projectDocumentRepository.findByProjectIdOrderByIdAsc(id).stream()
                .map(com.terrum.projects.entity.ProjectDocument::getStorageKey)
                .filter(storageKey -> storageKey != null && !storageKey.isBlank())
                .toList();

        projectDocumentRepository.deleteAll(projectDocumentRepository.findByProjectIdOrderByIdAsc(id));
        projectRepository.delete(project);

        deleteStorageAfterCommit(id, storageKeys);
    }

    private void deleteStorageAfterCommit(Long projectId, List<String> storageKeys) {
        if (storageKeys.isEmpty()) {
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                for (String storageKey : storageKeys) {
                    try {
                        storageService.delete(storageKey);
                    } catch (IOException exception) {
                        log.warn("No se pudo eliminar archivo de proyecto {} en storage: {}", projectId, storageKey, exception);
                    }
                }
            }
        });
    }

    private ProjectSummaryResponse toResponse(Project project) {
        List<LotSummaryResponse> lots = project.getLots().stream()
                .sorted(Comparator.comparing(Lot::getCode))
                .map(lot -> new LotSummaryResponse(
                        lot.getId(),
                        lot.getCode(),
                        lot.getAreaSquareMeters(),
                        lot.getPrice(),
                        lot.getStatus(),
                        lot.getTopography(),
                        lot.getCommercialNote()
                ))
                .toList();

        long availableLots = lots.stream()
                .filter(lot -> lot.status() == LotStatus.AVAILABLE)
                .count();

        return new ProjectSummaryResponse(
                project.getId(),
                project.getSlug(),
                project.getName(),
                project.getLocation(),
                project.getShortDescription(),
                project.getDescription(),
                project.getStatus(),
                project.getStartingPrice(),
                project.getAreaRange(),
                availableLots,
                project.getMainImageUrl(),
                project.isFeatured(),
                project.isPublished(),
                project.getSortOrder(),
                project.getMetaTitle(),
                project.getMetaDescription(),
                toMediaCollection(project.getId()),
                lots
        );
    }

    private com.terrum.projects.dto.ProjectMediaCollectionResponse toMediaCollection(Long projectId) {
        List<com.terrum.projects.entity.ProjectDocument> documents = projectDocumentRepository.findByProjectIdAndActiveTrueOrderBySortOrderAscIdAsc(projectId);
        com.terrum.projects.dto.ProjectMediaResponse cover = documents.stream().filter(document -> document.getType() == com.terrum.projects.entity.ProjectDocumentType.COVER).findFirst().map(this::toMediaResponse).orElse(null);
        com.terrum.projects.dto.ProjectMediaResponse plan = documents.stream().filter(document -> document.getType() == com.terrum.projects.entity.ProjectDocumentType.PLAN).findFirst().map(this::toMediaResponse).orElse(null);
        List<com.terrum.projects.dto.ProjectMediaResponse> gallery = documents.stream().filter(document -> document.getType() == com.terrum.projects.entity.ProjectDocumentType.GALLERY_IMAGE).map(this::toMediaResponse).toList();
        return new com.terrum.projects.dto.ProjectMediaCollectionResponse(cover, gallery, plan);
    }

    private com.terrum.projects.dto.ProjectMediaResponse toMediaResponse(com.terrum.projects.entity.ProjectDocument document) {
        return new com.terrum.projects.dto.ProjectMediaResponse(document.getId(), document.getType(), document.getPublicUrl(), document.getOriginalFilename(), document.getContentType(), "application/pdf".equals(document.getContentType()) ? "PDF" : "IMAGE", document.getSizeBytes(), document.getSortOrder());
    }

    private void validateUniqueLotCodes(CreateProjectRequest request) {
        Set<String> lotCodes = new HashSet<>();

        for (CreateLotRequest lot : request.lots()) {
            String cleanCode = lot.code().trim().toLowerCase();
            if (!lotCodes.add(cleanCode)) {
                throw new IllegalArgumentException("No se pueden repetir codigos de lote dentro del mismo proyecto");
            }
        }
    }

    private Lot toLot(CreateLotRequest request) {
        Lot lot = new Lot();
        lot.setCode(request.code().trim());
        lot.setAreaSquareMeters(request.areaSquareMeters());
        lot.setPrice(request.price());
        lot.setStatus(request.status());
        lot.setTopography(cleanNullable(request.topography()));
        lot.setCommercialNote(cleanNullable(request.commercialNote()));
        return lot;
    }

    private String cleanNullable(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
