package com.terrum.leads.controller;

import com.terrum.leads.dto.CreateLeadRequest;
import com.terrum.leads.dto.PublicLeadResponse;
import com.terrum.leads.service.LeadService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/leads")
public class PublicLeadController {

    private final LeadService leadService;

    public PublicLeadController(LeadService leadService) {
        this.leadService = leadService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PublicLeadResponse createLead(@Valid @RequestBody CreateLeadRequest request) {
        return leadService.createPublicLead(request);
    }
}
