package com.terrum.concierge.service;

import com.terrum.concierge.dto.ConciergeCtaResponse;
import com.terrum.concierge.dto.ConciergeResultResponse;
import com.terrum.concierge.model.ConciergeCtaAction;
import com.terrum.concierge.model.ConciergeSort;
import com.terrum.concierge.model.PropertyType;
import com.terrum.concierge.model.SearchIntent;
import com.terrum.concierge.repository.ConciergeLotSearchProjection;
import com.terrum.concierge.repository.ConciergeLotSearchRepository;
import com.terrum.projects.entity.LotStatus;
import com.terrum.shared.persistence.LikePattern;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InventorySearchService {

    private static final int MAX_PAGE = 20;
    private static final int MAX_SIZE = 12;

    private final ConciergeLotSearchRepository repository;

    public InventorySearchService(ConciergeLotSearchRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Page<ConciergeResultResponse> search(SearchIntent intent, int page, int size) {
        if (intent.propertyType() != null && intent.propertyType() != PropertyType.LOT) {
            return Page.empty(PageRequest.of(safePage(page), safeSize(size)));
        }

        LotStatus status = intent.status() == null ? LotStatus.AVAILABLE : intent.status();
        String sortKey = normalizeSort(intent.sort()).name();

        return repository.searchLots(
                status,
                intent.areaMin(),
                intent.areaMax(),
                intent.priceMin(),
                intent.priceMax(),
                LikePattern.containsLowercase(toTopographySearchToken(intent.topography())),
                LikePattern.containsLowercase(intent.location()),
                LikePattern.containsLowercase(intent.project()),
                intent.featured(),
                LikePattern.containsLowercase(effectiveSearchText(intent)),
                sortKey,
                PageRequest.of(safePage(page), safeSize(size))
        ).map(this::toResult);
    }

    @Transactional(readOnly = true)
    public boolean hasPublishedAvailableLots() {
        return repository.countPublishedLots(LotStatus.AVAILABLE) > 0;
    }

    private ConciergeResultResponse toResult(ConciergeLotSearchProjection row) {
        BigDecimal pricePerSquareMeter = null;
        if (row.price() != null && row.areaSquareMeters() != null && row.areaSquareMeters().compareTo(BigDecimal.ZERO) > 0) {
            pricePerSquareMeter = row.price().divide(row.areaSquareMeters(), 2, RoundingMode.HALF_UP);
        }
        return new ConciergeResultResponse(
                PropertyType.LOT.name(),
                row.projectId(),
                row.projectName(),
                row.projectSlug(),
                row.location(),
                row.imageUrl(),
                row.lotId(),
                row.lotCode(),
                row.areaSquareMeters(),
                row.price(),
                pricePerSquareMeter,
                row.status(),
                row.topography(),
                row.commercialNote(),
                row.status() == LotStatus.AVAILABLE,
                new ConciergeCtaResponse("Ver lote", ConciergeCtaAction.VIEW_PROPERTY)
        );
    }

    private ConciergeSort normalizeSort(ConciergeSort sort) {
        if (sort == null || sort == ConciergeSort.RELEVANCE) {
            return ConciergeSort.RELEVANCE;
        }
        return sort;
    }

    private String toTopographySearchToken(String topography) {
        String clean = clean(topography);
        if (clean == null) {
            return null;
        }
        String lower = clean.toLowerCase(Locale.ROOT);
        if (lower.startsWith("plan")) {
            return "plan";
        }
        if (lower.startsWith("ondulad")) {
            return "ondulad";
        }
        if (lower.startsWith("inclinad")) {
            return "inclinad";
        }
        if (lower.startsWith("mixt")) {
            return "mixt";
        }
        return lower;
    }

    private String effectiveSearchText(SearchIntent intent) {
        boolean hasStructuredFilters = intent.location() != null
                || intent.priceMin() != null
                || intent.priceMax() != null
                || intent.areaMin() != null
                || intent.areaMax() != null
                || intent.topography() != null
                || intent.project() != null
                || intent.featured() != null;
        return hasStructuredFilters ? null : clean(intent.searchText());
    }

    private int safePage(int page) {
        if (page < 0 || page > MAX_PAGE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pagina fuera de rango");
        }
        return page;
    }

    private int safeSize(int size) {
        if (size < 1 || size > MAX_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tamano de pagina fuera de rango");
        }
        return size;
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
