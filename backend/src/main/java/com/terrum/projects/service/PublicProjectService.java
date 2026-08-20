package com.terrum.projects.service;

import com.terrum.projects.dto.PublicProjectCardResponse;
import com.terrum.projects.dto.PublicProjectDetailResponse;
import com.terrum.projects.entity.LotStatus;
import com.terrum.projects.entity.ProjectStatus;
import com.terrum.projects.repository.ProjectRepository;
import com.terrum.shared.pagination.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublicProjectService {

    private final ProjectRepository projectRepository;

    public PublicProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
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
        int safePage = Math.max(page, 0);
        int safeSize = Math.clamp(size, 1, 48);
        String cleanSearch = clean(search);
        String cleanLocation = clean(location);

        return PageResponse.from(projectRepository.searchPublicProjects(
                cleanSearch,
                cleanLocation,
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
        return projectRepository.findPublicDetailBySlug(slug, LotStatus.AVAILABLE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado"));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
