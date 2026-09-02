package com.terrum.concierge.dto;

import com.terrum.concierge.model.ConciergeCtaAction;

public record ConciergeCtaResponse(
        String label,
        ConciergeCtaAction action
) {
}
