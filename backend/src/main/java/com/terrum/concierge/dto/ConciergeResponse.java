package com.terrum.concierge.dto;

import com.terrum.concierge.model.SearchIntent;
import com.terrum.concierge.model.ConciergeDecision;
import java.util.List;

public record ConciergeResponse(
        String sessionId,
        String message,
        ConciergeDecision decision,
        SearchIntent intent,
        List<ConciergeFilterResponse> filters,
        String nextQuestion,
        List<ConciergeQuickReplyResponse> quickReplies,
        List<ConciergeResultResponse> results,
        boolean exactMatch,
        boolean zeroResults,
        boolean fallbackUsed,
        List<String> suggestions,
        ConciergePageResponse page
) {
}
