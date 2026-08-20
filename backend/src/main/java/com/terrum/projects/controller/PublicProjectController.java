package com.terrum.projects.controller;

import com.terrum.projects.dto.PublicProjectCardResponse;
import com.terrum.projects.dto.PublicProjectDetailResponse;
import com.terrum.projects.dto.PublicProjectLotsResponse;
import com.terrum.projects.dto.ProjectMediaCollectionResponse;
import com.terrum.projects.entity.LotStatus;
import com.terrum.projects.entity.ProjectStatus;
import com.terrum.projects.service.ProjectMediaService;
import com.terrum.projects.service.PublicProjectService;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.terrum.shared.pagination.PageResponse;

@RestController
@RequestMapping("/api/v1/public/projects")
public class PublicProjectController {

    private final PublicProjectService publicProjectService;
    private final ProjectMediaService projectMediaService;

    public PublicProjectController(PublicProjectService publicProjectService, ProjectMediaService projectMediaService) {
        this.publicProjectService = publicProjectService;
        this.projectMediaService = projectMediaService;
    }

    @GetMapping
    PageResponse<PublicProjectCardResponse> findPublicProjects(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) ProjectStatus status,
            @RequestParam(required = false) Boolean featured,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return publicProjectService.findPublicProjects(search, location, status, featured, page, size);
    }

    @GetMapping("/{slug}")
    PublicProjectDetailResponse findPublicProjectBySlug(@PathVariable String slug) {
        return publicProjectService.findPublicProjectBySlug(slug);
    }

    @GetMapping("/{slug}/media")
    ProjectMediaCollectionResponse findPublicProjectMedia(@PathVariable String slug) {
        return projectMediaService.getPublicProjectMedia(slug);
    }

    @GetMapping("/{slug}/lots")
    PublicProjectLotsResponse findPublicLotsByProjectSlug(
            @PathVariable String slug,
            @RequestParam(required = false) LotStatus status,
            @RequestParam(required = false) BigDecimal areaMin,
            @RequestParam(required = false) BigDecimal areaMax,
            @RequestParam(required = false) BigDecimal priceMin,
            @RequestParam(required = false) BigDecimal priceMax,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return publicProjectService.findPublicLotsByProjectSlug(slug, status, areaMin, areaMax, priceMin, priceMax, search, page, size);
    }
}
