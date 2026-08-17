package com.terrum.projects.controller;

import com.terrum.projects.dto.ProjectSummaryResponse;
import com.terrum.projects.service.PublicProjectService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/projects")
public class PublicProjectController {

    private final PublicProjectService publicProjectService;

    public PublicProjectController(PublicProjectService publicProjectService) {
        this.publicProjectService = publicProjectService;
    }

    @GetMapping
    List<ProjectSummaryResponse> findPublicProjects() {
        return publicProjectService.findPublicProjects();
    }
}
