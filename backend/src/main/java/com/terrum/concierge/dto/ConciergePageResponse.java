package com.terrum.concierge.dto;

public record ConciergePageResponse(
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
