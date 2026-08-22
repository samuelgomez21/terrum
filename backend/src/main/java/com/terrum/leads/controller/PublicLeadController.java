package com.terrum.leads.controller;

import com.terrum.leads.dto.CreateLeadRequest;
import com.terrum.leads.dto.PublicLeadResponse;
import com.terrum.auth.rate.ClientIpResolver;
import com.terrum.leads.service.LeadService;
import com.terrum.leads.service.PublicLeadRateLimitService;
import jakarta.servlet.http.HttpServletRequest;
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
    private final PublicLeadRateLimitService rateLimitService;
    private final ClientIpResolver clientIpResolver;

    public PublicLeadController(LeadService leadService, PublicLeadRateLimitService rateLimitService, ClientIpResolver clientIpResolver) {
        this.leadService = leadService;
        this.rateLimitService = rateLimitService;
        this.clientIpResolver = clientIpResolver;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PublicLeadResponse createLead(@Valid @RequestBody CreateLeadRequest request, HttpServletRequest httpRequest) {
        rateLimitService.consume(request, clientIpResolver.resolve(httpRequest));
        return leadService.createPublicLead(request);
    }
}
