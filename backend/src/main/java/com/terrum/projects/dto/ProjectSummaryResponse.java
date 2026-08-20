package com.terrum.projects.dto;

import com.terrum.projects.entity.ProjectStatus;
import java.math.BigDecimal;
import java.util.List;

public record ProjectSummaryResponse(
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
        boolean published,
        int sortOrder,
        String metaTitle,
        String metaDescription,
        ProjectMediaCollectionResponse media,
        List<LotSummaryResponse> lots
) {
}
