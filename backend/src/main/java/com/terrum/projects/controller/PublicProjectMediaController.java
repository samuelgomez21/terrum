package com.terrum.projects.controller;

import com.terrum.projects.service.ProjectMediaService;
import com.terrum.storage.StoredResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/media")
public class PublicProjectMediaController {
    private final ProjectMediaService projectMediaService;

    public PublicProjectMediaController(ProjectMediaService projectMediaService) {
        this.projectMediaService = projectMediaService;
    }

    @GetMapping("/{*storageKey}")
    ResponseEntity<?> getMediaFile(@PathVariable String storageKey) {
        StoredResource storedResource = projectMediaService.loadPublicMedia(cleanStorageKey(storageKey));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(storedResource.contentType()))
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600")
                .body(storedResource.resource());
    }

    private String cleanStorageKey(String storageKey) {
        return storageKey != null && storageKey.startsWith("/") ? storageKey.substring(1) : storageKey;
    }
}
