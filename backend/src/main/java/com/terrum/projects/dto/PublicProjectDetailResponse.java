package com.terrum.projects.dto;

import com.terrum.projects.entity.ProjectStatus;
import java.math.BigDecimal;

public record PublicProjectDetailResponse(
        Long id,
        String slug,
        String name,
        String location,
        String shortDescription,
        String description,
        ProjectStatus status,
        BigDecimal startingPrice,
        String areaRange,
        long availableLots,
        String mainImageUrl,
        boolean featured,
        String metaTitle,
        String metaDescription,
        ProjectMediaCollectionResponse media
) {
}
