package com.terrum.concierge.controller;

import com.terrum.concierge.dto.ConciergeMessageRequest;
import com.terrum.concierge.dto.ConciergeResponse;
import com.terrum.auth.rate.ClientIpResolver;
import com.terrum.concierge.service.ConciergeRateLimitService;
import com.terrum.concierge.service.ConciergeService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/concierge")
public class ConciergeController {

    private final ConciergeService conciergeService;
    private final ConciergeRateLimitService rateLimitService;
    private final ClientIpResolver clientIpResolver;

    public ConciergeController(ConciergeService conciergeService, ConciergeRateLimitService rateLimitService, ClientIpResolver clientIpResolver) {
        this.conciergeService = conciergeService;
        this.rateLimitService = rateLimitService;
        this.clientIpResolver = clientIpResolver;
    }

    @PostMapping("/messages")
    ConciergeResponse message(@Valid @RequestBody ConciergeMessageRequest request, HttpServletRequest httpRequest) {
        rateLimitService.consume(clientIpResolver.resolve(httpRequest), request.sessionId());
        return conciergeService.handleMessage(request);
    }
}
