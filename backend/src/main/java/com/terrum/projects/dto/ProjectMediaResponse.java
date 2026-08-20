package com.terrum.projects.dto;

import com.terrum.projects.entity.ProjectDocumentType;

public record ProjectMediaResponse(
        Long id,
        ProjectDocumentType type,
        String url,
        String originalFilename,
        String contentType,
        String fileKind,
        Long sizeBytes,
        int sortOrder
) {
}
