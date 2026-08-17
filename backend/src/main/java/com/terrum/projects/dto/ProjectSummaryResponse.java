package com.terrum.projects.dto;

import com.terrum.projects.entity.ProjectStatus;
import java.math.BigDecimal;
import java.util.List;

public record ProjectSummaryResponse(
        Long id,
        String name,
        String location,
        String description,
        ProjectStatus status,
        BigDecimal startingPrice,
        String areaRange,
        long availableLots,
        List<LotSummaryResponse> lots
) {
}
