package com.terrum.projects.controller;

import com.terrum.projects.dto.CreateProjectRequest;
import com.terrum.projects.dto.ProjectSummaryResponse;
import com.terrum.projects.entity.ProjectStatus;
import com.terrum.projects.service.AdminProjectService;
import com.terrum.shared.pagination.PageResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/projects")
public class AdminProjectController {

    private final AdminProjectService adminProjectService;

    public AdminProjectController(AdminProjectService adminProjectService) {
        this.adminProjectService = adminProjectService;
    }

    @GetMapping
    PageResponse<ProjectSummaryResponse> findProjects(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) ProjectStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return adminProjectService.findProjects(search, status, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ProjectSummaryResponse createProject(@Valid @RequestBody CreateProjectRequest request) {
        return adminProjectService.createProject(request);
    }
}
