package com.terrum.projects.dto;

import java.util.List;

public record ProjectMediaCollectionResponse(
        ProjectMediaResponse cover,
        List<ProjectMediaResponse> gallery,
        ProjectMediaResponse plan
) {
}
