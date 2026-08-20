package com.terrum.projects.dto;

import com.terrum.projects.entity.LotStatus;
import java.math.BigDecimal;

public record LotSummaryResponse(
        Long id,
        String code,
        BigDecimal areaSquareMeters,
        BigDecimal price,
        LotStatus status,
        String topography,
        String commercialNote
) {
}
