package com.terrum.concierge.dto;

import com.terrum.projects.entity.LotStatus;
import java.math.BigDecimal;

public record ConciergeResultResponse(
        String type,
        Long projectId,
        String projectName,
        String projectSlug,
        String location,
        String imageUrl,
        Long lotId,
        String lotCode,
        BigDecimal areaSquareMeters,
        BigDecimal price,
        BigDecimal pricePerSquareMeter,
        LotStatus status,
        String topography,
        String commercialNote,
        boolean available,
        ConciergeCtaResponse cta
) {
}
