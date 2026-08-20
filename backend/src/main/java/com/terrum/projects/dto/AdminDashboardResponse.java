package com.terrum.projects.dto;

public record AdminDashboardResponse(
        long totalProjects,
        long availableLots,
        long reservedLots,
        long soldLots,
        long newLeads
) {
}
