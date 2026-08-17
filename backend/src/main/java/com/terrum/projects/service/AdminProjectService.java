package com.terrum.projects.service;

import com.terrum.projects.dto.CreateLotRequest;
import com.terrum.projects.dto.CreateProjectRequest;
import com.terrum.projects.dto.ProjectSummaryResponse;
import com.terrum.projects.entity.Lot;
import com.terrum.projects.entity.Project;
import com.terrum.projects.entity.ProjectStatus;
import com.terrum.projects.repository.ProjectRepository;
import com.terrum.shared.pagination.PageResponse;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminProjectService {

    private final ProjectRepository projectRepository;
    private final PublicProjectService publicProjectService;

    public AdminProjectService(ProjectRepository projectRepository, PublicProjectService publicProjectService) {
        this.projectRepository = projectRepository;
        this.publicProjectService = publicProjectService;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProjectSummaryResponse> findProjects(String search, ProjectStatus status, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.clamp(size, 1, 50);
        String cleanSearch = search == null || search.isBlank() ? null : search.trim();

        Page<Long> projectIds = projectRepository.searchProjectIds(
                cleanSearch,
                status,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );

        Map<Long, Project> projectsById = projectRepository.findByIdIn(projectIds.getContent()).stream()
                .collect(Collectors.toMap(Project::getId, Function.identity()));

        return PageResponse.from(projectIds.map(id -> publicProjectService.toResponse(projectsById.get(id))));
    }

    @Transactional
    public ProjectSummaryResponse createProject(CreateProjectRequest request) {
        validateUniqueLotCodes(request);

        Project project = new Project();
        project.setName(request.name().trim());
        project.setLocation(request.location().trim());
        project.setDescription(request.description().trim());
        project.setStatus(request.status());
        project.setStartingPrice(request.startingPrice());
        project.setAreaRange(request.areaRange().trim());

        request.lots().forEach(lotRequest -> project.addLot(toLot(lotRequest)));

        Project savedProject = projectRepository.save(project);
        return publicProjectService.toResponse(savedProject);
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
        return lot;
    }
}
