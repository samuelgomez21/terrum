package com.terrum.projects.dto;

import com.terrum.projects.entity.ProjectStatus;
import java.math.BigDecimal;

public record PublicProjectCardResponse(
        Long id,
        String slug,
        String name,
        String location,
        String shortDescription,
        ProjectStatus status,
        BigDecimal startingPrice,
        String areaRange,
        long availableLots,
        String mainImageUrl,
        boolean featured,
        ProjectMediaResponse cover
) {
}
