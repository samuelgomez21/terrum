package com.terrum.concierge.service;

import com.terrum.concierge.dto.ConciergeMessageRequest;
import com.terrum.concierge.dto.ConciergePageResponse;
import com.terrum.concierge.dto.ConciergeResponse;
import com.terrum.concierge.dto.ConciergeResultResponse;
import com.terrum.concierge.interpreter.SearchIntentInterpreter;
import com.terrum.concierge.model.ConciergeSort;
import com.terrum.concierge.model.PropertyType;
import com.terrum.concierge.model.SearchIntent;
import com.terrum.projects.entity.LotStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

@Service
public class ConciergeService {

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 6;

    private final SearchIntentInterpreter interpreter;
    private final SearchIntentMerger merger;
    private final InventorySearchService inventorySearchService;

    public ConciergeService(SearchIntentInterpreter interpreter, SearchIntentMerger merger, InventorySearchService inventorySearchService) {
        this.interpreter = interpreter;
        this.merger = merger;
        this.inventorySearchService = inventorySearchService;
    }

    public ConciergeResponse handleMessage(ConciergeMessageRequest request) {
        String sessionId = clean(request.sessionId()) == null ? UUID.randomUUID().toString() : request.sessionId().trim();
        SearchIntent interpreted = interpreter.interpret(request.message());
        SearchIntent merged = applyDefaults(merger.merge(request.currentIntent(), interpreted));
        int page = request.page() == null ? DEFAULT_PAGE : request.page();
        int size = request.size() == null ? DEFAULT_SIZE : request.size();

        Page<ConciergeResultResponse> resultPage = inventorySearchService.search(merged, page, size);
        return new ConciergeResponse(
                sessionId,
                buildMessage(merged, resultPage),
                merged,
                resultPage.getContent(),
                false,
                suggestionsFor(merged, resultPage),
                new ConciergePageResponse(resultPage.getNumber(), resultPage.getSize(), resultPage.getTotalElements(), resultPage.getTotalPages())
        );
    }

    private SearchIntent applyDefaults(SearchIntent intent) {
        PropertyType propertyType = intent.propertyType() == null ? PropertyType.LOT : intent.propertyType();
        LotStatus status = intent.status() == null ? LotStatus.AVAILABLE : intent.status();
        ConciergeSort sort = intent.sort() == null ? ConciergeSort.RELEVANCE : intent.sort();
        return new SearchIntent(
                intent.searchText(),
                intent.location(),
                intent.priceMin(),
                intent.priceMax(),
                intent.areaMin(),
                intent.areaMax(),
                intent.topography(),
                status,
                intent.project(),
                intent.featured(),
                sort,
                propertyType
        );
    }

    private String buildMessage(SearchIntent intent, Page<ConciergeResultResponse> results) {
        if (intent.propertyType() != PropertyType.LOT) {
            return "Por ahora Concierge consulta inventario real de proyectos y lotes disponibles.";
        }
        long total = results.getTotalElements();
        if (total == 0) {
            return "No encontre lotes reales que coincidan con esos filtros.";
        }
        if (intent.location() != null) {
            return "Encontre " + total + " lotes disponibles en " + intent.location() + " que se ajustan a tu busqueda.";
        }
        return "Encontre " + total + " lotes disponibles que se ajustan a tu busqueda.";
    }

    private List<String> suggestionsFor(SearchIntent intent, Page<ConciergeResultResponse> results) {
        List<String> suggestions = new ArrayList<>();
        if (intent.propertyType() != PropertyType.LOT) {
            suggestions.add("Ver lotes disponibles");
            return suggestions;
        }
        if (results.getTotalElements() > 1 && intent.sort() != ConciergeSort.LARGEST) {
            suggestions.add("Muestrame el mas grande");
        }
        if (intent.topography() == null) {
            suggestions.add("Solo los planos");
        }
        if (intent.priceMax() == null) {
            suggestions.add("Hasta 150 millones");
        }
        if (intent.sort() != ConciergeSort.PRICE_ASC) {
            suggestions.add("Ver mas economicos");
        }
        return suggestions.stream().limit(4).toList();
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
