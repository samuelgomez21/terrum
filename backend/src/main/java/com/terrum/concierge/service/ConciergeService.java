package com.terrum.concierge.service;

import com.terrum.concierge.dto.ConciergeMessageRequest;
import com.terrum.concierge.dto.ConciergeFilterResponse;
import com.terrum.concierge.dto.ConciergePageResponse;
import com.terrum.concierge.dto.ConciergeQuickReplyResponse;
import com.terrum.concierge.dto.ConciergeResponse;
import com.terrum.concierge.dto.ConciergeResultResponse;
import com.terrum.concierge.interpreter.SearchIntentInterpreter;
import com.terrum.concierge.model.ConciergeDecision;
import com.terrum.concierge.model.ConciergeSort;
import com.terrum.concierge.model.PropertyType;
import com.terrum.concierge.model.SearchIntent;
import com.terrum.projects.entity.LotStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.math.BigDecimal;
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
        if (isNewSearch(request.message())) {
            SearchIntent cleanIntent = applyDefaults(SearchIntent.empty());
            List<ConciergeQuickReplyResponse> quickReplies = quickRepliesForQuestion(nextQuestionFor(cleanIntent));
            return new ConciergeResponse(
                    UUID.randomUUID().toString(),
                    "Listo. Empecemos una nueva búsqueda.",
                    ConciergeDecision.ASK_NEXT,
                    cleanIntent,
                    List.of(),
                    nextQuestionFor(cleanIntent),
                    quickReplies,
                    List.of(),
                    false,
                    false,
                    false,
                    quickReplies.stream().map(ConciergeQuickReplyResponse::message).toList(),
                    new ConciergePageResponse(DEFAULT_PAGE, DEFAULT_SIZE, 0, 0)
            );
        }
        SearchIntent merged = applyDefaults(merger.merge(request.currentIntent(), interpreted));
        if (isChangeLocation(request.message())) {
            merged = clearLocation(merged);
        }
        int page = request.page() == null ? DEFAULT_PAGE : request.page();
        int size = request.size() == null ? DEFAULT_SIZE : request.size();

        ConciergeDecision decision = decide(request.message(), request.currentIntent(), interpreted, merged);
        if (decision == ConciergeDecision.ASK_NEXT) {
            String nextQuestion = nextQuestionFor(merged);
            List<ConciergeQuickReplyResponse> quickReplies = quickRepliesForQuestion(nextQuestion);
            if (hasUsefulContext(merged)) {
                quickReplies.add(new ConciergeQuickReplyResponse("Buscar con estos criterios", "Buscar con estos criterios"));
            }
            return new ConciergeResponse(
                    sessionId,
                    buildAskMessage(merged),
                    decision,
                    merged,
                    filtersFor(merged),
                    nextQuestion,
                    quickReplies,
                    List.of(),
                    false,
                    false,
                    false,
                    quickReplies.stream().map(ConciergeQuickReplyResponse::message).toList(),
                    new ConciergePageResponse(page, size, 0, 0)
            );
        }

        Page<ConciergeResultResponse> resultPage = inventorySearchService.search(merged, page, size);
        List<ConciergeQuickReplyResponse> quickReplies = quickRepliesFor(merged, resultPage);
        ConciergeDecision responseDecision = resultPage.getTotalElements() > 0 ? ConciergeDecision.SHOW_RESULTS : decision;
        return new ConciergeResponse(
                sessionId,
                buildMessage(merged, resultPage),
                responseDecision,
                merged,
                filtersFor(merged),
                resultPage.getTotalElements() > 0 ? nextQuestionFor(merged) : null,
                quickReplies,
                resultPage.getContent(),
                resultPage.getTotalElements() > 0,
                resultPage.getTotalElements() == 0,
                false,
                quickReplies.stream().map(ConciergeQuickReplyResponse::message).toList(),
                new ConciergePageResponse(resultPage.getNumber(), resultPage.getSize(), resultPage.getTotalElements(), resultPage.getTotalPages())
        );
    }

    private ConciergeDecision decide(String message, SearchIntent currentIntent, SearchIntent interpreted, SearchIntent merged) {
        String normalized = normalize(message);
        if (isDirectSearch(normalized)) return ConciergeDecision.SEARCH;
        if (isRefinement(normalized, interpreted) && hasUsefulContext(currentIntent)) return ConciergeDecision.REFINE;
        if (readyForGuidedSearch(merged)) return ConciergeDecision.SEARCH;
        return ConciergeDecision.ASK_NEXT;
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
                intent.budgetFlexible(),
                intent.topographyFlexible(),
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
            if (!inventorySearchService.hasPublishedAvailableLots()) {
                return summaryFor(intent) + "En este momento no hay lotes publicados en el inventario de Terrum.";
            }
            return summaryFor(intent) + "No encontré una opción que cumpla exactamente esos criterios en el inventario actual de Terrum.";
        }
        if (intent.location() != null) {
            return summaryFor(intent) + "Encontré " + total + " opción" + (total == 1 ? "" : "es") + " en el inventario actual de Terrum para " + intent.location() + ".";
        }
        return summaryFor(intent) + "Encontré " + total + " opción" + (total == 1 ? "" : "es") + " en el inventario actual de Terrum.";
    }

    private String buildAskMessage(SearchIntent intent) {
        return hasUsefulContext(intent) ? "Perfecto, lo tengo presente. " : "Perfecto. ";
    }

    private List<ConciergeQuickReplyResponse> quickRepliesFor(SearchIntent intent, Page<ConciergeResultResponse> results) {
        List<ConciergeQuickReplyResponse> suggestions = new ArrayList<>();
        if (intent.propertyType() != PropertyType.LOT) {
            suggestions.add(new ConciergeQuickReplyResponse("Ver lotes", "Ver lotes disponibles"));
            return suggestions;
        }
        if (results.getTotalElements() == 0) {
            if (intent.location() != null) suggestions.add(new ConciergeQuickReplyResponse("Cambiar zona", "Cambiar zona"));
            if (intent.priceMax() != null) suggestions.add(new ConciergeQuickReplyResponse("Aumentar presupuesto", "Aumentar presupuesto"));
            if (intent.areaMin() != null || intent.areaMax() != null) {
                suggestions.add(new ConciergeQuickReplyResponse("Buscar más área", "algo más grande"));
                suggestions.add(new ConciergeQuickReplyResponse("Buscar menos área", "algo más pequeño"));
            }
            if (intent.topography() != null) suggestions.add(new ConciergeQuickReplyResponse("Quitar topografía", "Sin importar topografía"));
            suggestions.add(new ConciergeQuickReplyResponse("Nueva búsqueda", "Nueva búsqueda"));
            return suggestions.stream().limit(6).toList();
        }
        if (results.getTotalElements() > 1 && intent.sort() != ConciergeSort.LARGEST) {
            suggestions.add(new ConciergeQuickReplyResponse("Más grande", "Muéstrame algo más grande"));
        }
        if (intent.topography() == null) {
            suggestions.add(new ConciergeQuickReplyResponse("Plano", "Solo los planos"));
            suggestions.add(new ConciergeQuickReplyResponse("Ondulado", "Prefiero ondulado"));
        }
        if (intent.priceMax() == null) {
            suggestions.add(new ConciergeQuickReplyResponse("Hasta 150 millones", "Hasta 150 millones"));
        }
        if (intent.sort() != ConciergeSort.PRICE_ASC) {
            suggestions.add(new ConciergeQuickReplyResponse("Más económicos", "Ver más económicos"));
        }
        suggestions.add(new ConciergeQuickReplyResponse("Nueva búsqueda", "Nueva búsqueda"));
        return suggestions.stream().limit(6).toList();
    }

    private String nextQuestionFor(SearchIntent intent) {
        if (intent.location() == null) return "¿En qué zona te gustaría invertir?";
        if (intent.areaMin() == null && intent.areaMax() == null) return "¿Qué área tienes en mente?";
        if (intent.priceMax() == null && !Boolean.TRUE.equals(intent.budgetFlexible())) return "¿Hasta qué presupuesto te gustaría llegar?";
        if (intent.topography() == null && !Boolean.TRUE.equals(intent.topographyFlexible())) return "¿Tienes alguna preferencia por la topografía?";
        return null;
    }

    private List<ConciergeQuickReplyResponse> quickRepliesForQuestion(String question) {
        List<ConciergeQuickReplyResponse> replies = new ArrayList<>();
        if (question == null) return replies;
        if (question.contains("zona")) {
            replies.add(new ConciergeQuickReplyResponse("Quimbaya", "Busco un lote en Quimbaya"));
            replies.add(new ConciergeQuickReplyResponse("Montenegro", "Busco un lote en Montenegro"));
        } else if (question.contains("área")) {
            replies.add(new ConciergeQuickReplyResponse("2.000 m²", "unos 2000 metros"));
            replies.add(new ConciergeQuickReplyResponse("3.000 m²", "unos 3000 metros"));
        } else if (question.contains("presupuesto")) {
            replies.add(new ConciergeQuickReplyResponse("Hasta 160 millones", "hasta 160 millones"));
            replies.add(new ConciergeQuickReplyResponse("Me da igual", "Me da igual el presupuesto"));
        } else if (question.contains("topografía")) {
            replies.add(new ConciergeQuickReplyResponse("Plano", "Plano"));
            replies.add(new ConciergeQuickReplyResponse("Ondulado", "Ondulado"));
            replies.add(new ConciergeQuickReplyResponse("Me es indiferente", "Sin importar topografía"));
        }
        return replies;
    }

    private List<ConciergeFilterResponse> filtersFor(SearchIntent intent) {
        List<ConciergeFilterResponse> filters = new ArrayList<>();
        add(filters, "location", "Zona", intent.location());
        add(filters, "project", "Proyecto", intent.project());
        add(filters, "priceMin", "Precio mínimo", money(intent.priceMin()));
        add(filters, "priceMax", "Precio máximo", money(intent.priceMax()));
        add(filters, "areaMin", "Área mínima", area(intent.areaMin()));
        add(filters, "areaMax", "Área máxima", area(intent.areaMax()));
        add(filters, "topography", "Topografía", intent.topography());
        add(filters, "budgetFlexible", "Presupuesto", Boolean.TRUE.equals(intent.budgetFlexible()) ? "Me es indiferente" : null);
        add(filters, "topographyFlexible", "Topografía", Boolean.TRUE.equals(intent.topographyFlexible()) ? "Sin preferencia" : null);
        return filters;
    }

    private boolean readyForGuidedSearch(SearchIntent intent) {
        return intent.location() != null
                && (intent.areaMin() != null || intent.areaMax() != null)
                && (intent.priceMax() != null || Boolean.TRUE.equals(intent.budgetFlexible()))
                && (intent.topography() != null || Boolean.TRUE.equals(intent.topographyFlexible()));
    }

    private boolean hasUsefulContext(SearchIntent intent) {
        if (intent == null) return false;
        return intent.location() != null
                || intent.priceMax() != null
                || intent.areaMin() != null
                || intent.areaMax() != null
                || intent.topography() != null
                || Boolean.TRUE.equals(intent.budgetFlexible())
                || Boolean.TRUE.equals(intent.topographyFlexible());
    }

    private boolean isDirectSearch(String normalized) {
        return normalized.matches(".*\\b(muestrame|mostrar|ver opciones|que lotes tienen|disponibles|buscar ahora|busca ahora|buscar con estos criterios)\\b.*");
    }

    private boolean isRefinement(String normalized, SearchIntent interpreted) {
        return normalized.matches(".*\\b(algo mas barato|algo mas economico|mas barato|mas economico|algo mas grande|mas grande|algo mas pequeno|mas pequeno|sin importar topografia|sin preferencia de topografia|me es indiferente|aumentar presupuesto)\\b.*")
                || interpreted.sort() != null
                || Boolean.TRUE.equals(interpreted.topographyFlexible());
    }

    private boolean isNewSearch(String message) {
        return normalize(message).matches(".*\\b(nueva busqueda|empezar de nuevo|reiniciar busqueda)\\b.*");
    }

    private boolean isChangeLocation(String message) {
        return normalize(message).matches(".*\\b(cambiar zona|otra zona|cambiar ubicacion)\\b.*");
    }

    private SearchIntent clearLocation(SearchIntent intent) {
        return new SearchIntent(
                intent.searchText(),
                null,
                intent.priceMin(),
                intent.priceMax(),
                intent.areaMin(),
                intent.areaMax(),
                intent.topography(),
                intent.budgetFlexible(),
                intent.topographyFlexible(),
                intent.status(),
                intent.project(),
                intent.featured(),
                intent.sort(),
                intent.propertyType()
        );
    }

    private String summaryFor(SearchIntent intent) {
        List<String> parts = new ArrayList<>();
        if (intent.location() != null) parts.add(capitalize(intent.location()));
        if (intent.areaMin() != null && intent.areaMax() != null) {
            BigDecimal averageArea = intent.areaMin().add(intent.areaMax()).divide(new BigDecimal("2"));
            parts.add("≈ " + area(averageArea));
        } else if (intent.areaMin() != null) {
            parts.add("Desde " + area(intent.areaMin()));
        } else if (intent.areaMax() != null) {
            parts.add("Hasta " + area(intent.areaMax()));
        }
        if (intent.priceMax() != null) parts.add("Hasta " + moneyCompact(intent.priceMax()));
        if (Boolean.TRUE.equals(intent.budgetFlexible())) parts.add("Presupuesto flexible");
        if (intent.topography() != null) parts.add(capitalize(intent.topography()));
        if (Boolean.TRUE.equals(intent.topographyFlexible())) parts.add("Sin preferencia de topografía");
        return parts.isEmpty() ? "" : String.join(" · ", parts) + ". ";
    }

    private String moneyCompact(BigDecimal value) {
        BigDecimal millions = value.divide(new BigDecimal("1000000"));
        return "$" + millions.stripTrailingZeros().toPlainString() + " M";
    }

    private String capitalize(String value) {
        if (value == null || value.isBlank()) return value;
        return value.substring(0, 1).toUpperCase() + value.substring(1);
    }

    private String normalize(String value) {
        return value == null ? "" : java.text.Normalizer.normalize(value.toLowerCase(), java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    private void add(List<ConciergeFilterResponse> filters, String key, String label, String value) {
        if (value != null && !value.isBlank()) filters.add(new ConciergeFilterResponse(key, label, value));
    }

    private String money(BigDecimal value) {
        if (value == null) return null;
        return "$" + value.toBigInteger().toString();
    }

    private String area(BigDecimal value) {
        if (value == null) return null;
        return value.stripTrailingZeros().toPlainString() + " m²";
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
