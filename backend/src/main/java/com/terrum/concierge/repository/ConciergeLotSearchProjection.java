package com.terrum.concierge.repository;

import com.terrum.projects.entity.LotStatus;
import java.math.BigDecimal;

public record ConciergeLotSearchProjection(
        Long projectId,
        String projectName,
        String projectSlug,
        String location,
        String imageUrl,
        Long lotId,
        String lotCode,
        BigDecimal areaSquareMeters,
        BigDecimal price,
        LotStatus status,
        String topography,
        String commercialNote
) {
}
