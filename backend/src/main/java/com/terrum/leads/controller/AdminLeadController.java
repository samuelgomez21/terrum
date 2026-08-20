package com.terrum.leads.controller;

import com.terrum.leads.dto.AdminLeadResponse;
import com.terrum.leads.dto.UpdateLeadStatusRequest;
import com.terrum.leads.entity.LeadStatus;
import com.terrum.leads.service.LeadService;
import com.terrum.shared.pagination.PageResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/leads")
public class AdminLeadController {

    private final LeadService leadService;

    public AdminLeadController(LeadService leadService) {
        this.leadService = leadService;
    }

    @GetMapping
    PageResponse<AdminLeadResponse> findLeads(
            @RequestParam(required = false) LeadStatus status,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return leadService.findAdminLeads(status, projectId, search, page, size);
    }

    @PatchMapping("/{id}/status")
    AdminLeadResponse updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateLeadStatusRequest request) {
        return leadService.updateStatus(id, request);
    }
}
