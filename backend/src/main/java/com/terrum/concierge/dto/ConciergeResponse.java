package com.terrum.concierge.dto;

import com.terrum.concierge.model.SearchIntent;
import java.util.List;

public record ConciergeResponse(
        String sessionId,
        String message,
        SearchIntent intent,
        List<ConciergeResultResponse> results,
        boolean fallbackUsed,
        List<String> suggestions,
        ConciergePageResponse page
) {
}
