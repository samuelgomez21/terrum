package com.terrum.projects.controller;

import com.terrum.projects.dto.ProjectMediaCollectionResponse;
import com.terrum.projects.dto.ProjectMediaResponse;
import com.terrum.projects.entity.ProjectDocumentType;
import com.terrum.projects.service.ProjectMediaService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/admin/projects/{projectId}/media")
public class AdminProjectMediaController {
    private final ProjectMediaService projectMediaService;

    public AdminProjectMediaController(ProjectMediaService projectMediaService) {
        this.projectMediaService = projectMediaService;
    }

    @GetMapping
    ProjectMediaCollectionResponse getMedia(@PathVariable Long projectId) {
        return projectMediaService.getProjectMedia(projectId);
    }

    @PostMapping("/cover")
    ProjectMediaResponse uploadCover(@PathVariable Long projectId, @RequestParam("file") MultipartFile file) {
        return projectMediaService.uploadCover(projectId, file);
    }

    @PostMapping("/gallery")
    ProjectMediaResponse uploadGalleryImage(@PathVariable Long projectId, @RequestParam("file") MultipartFile file) {
        return projectMediaService.uploadGalleryImage(projectId, file);
    }

    @PostMapping("/plan")
    ProjectMediaResponse uploadPlan(@PathVariable Long projectId, @RequestParam("file") MultipartFile file) {
        return projectMediaService.uploadPlan(projectId, file);
    }

    @DeleteMapping("/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteDocument(@PathVariable Long projectId, @PathVariable Long documentId) {
        projectMediaService.deleteDocument(projectId, documentId);
    }

    @DeleteMapping("/cover")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteCover(@PathVariable Long projectId) {
        projectMediaService.deleteCurrent(projectId, ProjectDocumentType.COVER);
    }

    @DeleteMapping("/plan")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deletePlan(@PathVariable Long projectId) {
        projectMediaService.deleteCurrent(projectId, ProjectDocumentType.PLAN);
    }
}
