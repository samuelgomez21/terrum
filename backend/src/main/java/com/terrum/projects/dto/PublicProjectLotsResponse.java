package com.terrum.projects.dto;

import com.terrum.shared.pagination.PageResponse;

public record PublicProjectLotsResponse(
        Long projectId,
        String projectSlug,
        String projectName,
        long availableLots,
        long reservedLots,
        long soldLots,
        PageResponse<PublicLotResponse> lots
) {
}
