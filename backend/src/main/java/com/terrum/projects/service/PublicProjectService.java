package com.terrum.projects.service;

import com.terrum.projects.dto.LotSummaryResponse;
import com.terrum.projects.dto.ProjectSummaryResponse;
import com.terrum.projects.entity.Lot;
import com.terrum.projects.entity.LotStatus;
import com.terrum.projects.entity.Project;
import com.terrum.projects.repository.ProjectRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublicProjectService {

    private final ProjectRepository projectRepository;

    public PublicProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    @Transactional(readOnly = true)
    public List<ProjectSummaryResponse> findPublicProjects() {
        return projectRepository.findAllByOrderByNameAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    public ProjectSummaryResponse toResponse(Project project) {
        List<LotSummaryResponse> lots = project.getLots().stream()
                .sorted(Comparator.comparing(Lot::getCode))
                .map(lot -> new LotSummaryResponse(
                        lot.getId(),
                        lot.getCode(),
                        lot.getAreaSquareMeters(),
                        lot.getPrice(),
                        lot.getStatus()
                ))
                .toList();

        long availableLots = lots.stream()
                .filter(lot -> lot.status() == LotStatus.AVAILABLE)
                .count();

        return new ProjectSummaryResponse(
                project.getId(),
                project.getName(),
                project.getLocation(),
                project.getDescription(),
                project.getStatus(),
                project.getStartingPrice(),
                project.getAreaRange(),
                availableLots,
                lots
        );
    }
}
