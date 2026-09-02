package com.terrum.projects.service;

import com.terrum.projects.dto.PublicProjectCardResponse;
import com.terrum.projects.dto.PublicProjectDetailResponse;
import com.terrum.projects.dto.PublicProjectLotsResponse;
import com.terrum.projects.dto.PublicLotResponse;
import com.terrum.projects.entity.Lot;
import com.terrum.projects.entity.LotStatus;
import com.terrum.projects.entity.Project;
import com.terrum.projects.entity.ProjectStatus;
import com.terrum.projects.repository.LotRepository;
import com.terrum.projects.repository.ProjectDocumentRepository;
import com.terrum.projects.repository.ProjectRepository;
import com.terrum.shared.pagination.PageResponse;
import com.terrum.shared.pagination.PaginationGuard;
import com.terrum.shared.persistence.LikePattern;
import java.math.BigDecimal;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublicProjectService {

    private final ProjectRepository projectRepository;
    private final LotRepository lotRepository;
    private final ProjectDocumentRepository projectDocumentRepository;

    public PublicProjectService(ProjectRepository projectRepository, LotRepository lotRepository, ProjectDocumentRepository projectDocumentRepository) {
        this.projectRepository = projectRepository;
        this.lotRepository = lotRepository;
        this.projectDocumentRepository = projectDocumentRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<PublicProjectCardResponse> findPublicProjects(
            String search,
            String location,
            ProjectStatus status,
            Boolean featured,
            int page,
            int size
    ) {
        int safePage = PaginationGuard.requirePageInRange(page, PaginationGuard.MAX_PUBLIC_PAGE);
        int safeSize = Math.clamp(size, 1, 48);
        String searchPattern = LikePattern.containsLowercase(search);
        String locationPattern = LikePattern.containsLowercase(location);

        return PageResponse.from(projectRepository.searchPublicProjects(
                searchPattern,
                locationPattern,
                status,
                featured,
                LotStatus.AVAILABLE,
                PageRequest.of(safePage, safeSize, Sort.by(
                        Sort.Order.desc("featured"),
                        Sort.Order.asc("sortOrder"),
                        Sort.Order.asc("name"),
                        Sort.Order.asc("id")
                ))
        ));
    }

    @Transactional(readOnly = true)
    public PublicProjectDetailResponse findPublicProjectBySlug(String slug) {
        PublicProjectDetailResponse detail = projectRepository.findPublicDetailBySlug(slug, LotStatus.AVAILABLE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado"));
        return new PublicProjectDetailResponse(detail.id(), detail.slug(), detail.name(), detail.location(), detail.shortDescription(), detail.description(), detail.status(), detail.startingPrice(), detail.areaRange(), detail.availableLots(), detail.mainImageUrl(), detail.featured(), detail.metaTitle(), detail.metaDescription(), toMediaCollection(detail.id()));
    }

    @Transactional(readOnly = true)
    public PublicProjectLotsResponse findPublicLotsByProjectSlug(
            String slug,
            LotStatus status,
            BigDecimal areaMin,
            BigDecimal areaMax,
            BigDecimal priceMin,
            BigDecimal priceMax,
            String search,
            int page,
            int size
    ) {
        int safePage = PaginationGuard.requirePageInRange(page, PaginationGuard.MAX_PUBLIC_PAGE);
        int safeSize = Math.clamp(size, 1, 24);
        String searchPattern = LikePattern.containsLowercase(search);

        Page<Lot> lots = lotRepository.searchPublicLots(
                slug,
                status,
                areaMin,
                areaMax,
                priceMin,
                priceMax,
                searchPattern,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Order.asc("code"), Sort.Order.asc("id")))
        );

        if (lots.isEmpty() && safePage == 0) {
            projectRepository.findPublicDetailBySlug(slug, LotStatus.AVAILABLE)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado"));
        }

        Project project = lots.stream()
                .findFirst()
                .map(Lot::getProject)
                .orElseGet(() -> projectRepository.findBySlugAndPublishedTrue(slug)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado")));

        Map<LotStatus, Long> counts = project.getLots().stream()
                .collect(Collectors.groupingBy(Lot::getStatus, Collectors.counting()));

        PageResponse<PublicLotResponse> lotPage = PageResponse.from(lots.map(this::toPublicLotResponse));
        return new PublicProjectLotsResponse(
                project.getId(),
                project.getSlug(),
                project.getName(),
                counts.getOrDefault(LotStatus.AVAILABLE, 0L),
                counts.getOrDefault(LotStatus.RESERVED, 0L),
                counts.getOrDefault(LotStatus.SOLD, 0L),
                lotPage
        );
    }

    private PublicLotResponse toPublicLotResponse(Lot lot) {
        return new PublicLotResponse(lot.getId(), lot.getCode(), lot.getAreaSquareMeters(), lot.getPrice(), lot.getStatus(), lot.getTopography(), lot.getCommercialNote());
    }

    private com.terrum.projects.dto.ProjectMediaCollectionResponse toMediaCollection(Long projectId) {
        var documents = projectDocumentRepository.findByProjectIdAndActiveTrueOrderBySortOrderAscIdAsc(projectId);
        var cover = documents.stream().filter(document -> document.getType() == com.terrum.projects.entity.ProjectDocumentType.COVER).findFirst().map(this::toMediaResponse).orElse(null);
        var plan = documents.stream().filter(document -> document.getType() == com.terrum.projects.entity.ProjectDocumentType.PLAN).findFirst().map(this::toMediaResponse).orElse(null);
        var gallery = documents.stream().filter(document -> document.getType() == com.terrum.projects.entity.ProjectDocumentType.GALLERY_IMAGE).map(this::toMediaResponse).toList();
        return new com.terrum.projects.dto.ProjectMediaCollectionResponse(cover, gallery, plan);
    }

    private com.terrum.projects.dto.ProjectMediaResponse toMediaResponse(com.terrum.projects.entity.ProjectDocument document) {
        return new com.terrum.projects.dto.ProjectMediaResponse(document.getId(), document.getType(), document.getPublicUrl(), document.getOriginalFilename(), document.getContentType(), "application/pdf".equals(document.getContentType()) ? "PDF" : "IMAGE", document.getSizeBytes(), document.getSortOrder());
    }

}
