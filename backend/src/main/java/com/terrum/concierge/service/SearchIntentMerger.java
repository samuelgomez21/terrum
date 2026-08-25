package com.terrum.concierge.service;

import com.terrum.concierge.model.SearchIntent;
import com.terrum.concierge.interpreter.DeterministicSearchIntentInterpreter;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class SearchIntentMerger {

    public SearchIntent merge(SearchIntent currentIntent, SearchIntent newIntent) {
        SearchIntent current = currentIntent == null ? SearchIntent.empty() : currentIntent;
        SearchIntent incoming = newIntent == null ? SearchIntent.empty() : newIntent;

        boolean clearTopography = DeterministicSearchIntentInterpreter.ANY_TOPOGRAPHY.equals(incoming.topography());
        boolean clearBudget = Boolean.TRUE.equals(incoming.budgetFlexible());
        boolean largerRefinement = contains(incoming.searchText(), "mas grande") || contains(incoming.searchText(), "más grande") || contains(incoming.searchText(), "algo mas grande") || contains(incoming.searchText(), "algo más grande");
        boolean smallerRefinement = contains(incoming.searchText(), "mas pequeno") || contains(incoming.searchText(), "más pequeño") || contains(incoming.searchText(), "algo mas pequeno") || contains(incoming.searchText(), "algo más pequeño");
        boolean cheaperRefinement = contains(incoming.searchText(), "mas barato") || contains(incoming.searchText(), "más barato") || contains(incoming.searchText(), "algo mas economico") || contains(incoming.searchText(), "algo más económico");
        boolean higherBudgetRefinement = contains(incoming.searchText(), "aumentar presupuesto") || contains(incoming.searchText(), "subir presupuesto");

        BigDecimal areaMin = coalesce(incoming.areaMin(), current.areaMin());
        BigDecimal areaMax = coalesce(incoming.areaMax(), current.areaMax());
        BigDecimal priceMax = clearBudget ? null : coalesce(incoming.priceMax(), current.priceMax());

        if (largerRefinement && incoming.areaMin() == null && incoming.areaMax() == null && current.areaMax() != null) {
            areaMin = current.areaMax();
            areaMax = null;
        }
        if (smallerRefinement && incoming.areaMin() == null && incoming.areaMax() == null && current.areaMin() != null) {
            areaMin = null;
            areaMax = current.areaMin();
        }
        if (cheaperRefinement && incoming.priceMax() == null && current.priceMax() != null) {
            priceMax = current.priceMax().multiply(new BigDecimal("0.90"));
        }
        if (higherBudgetRefinement && incoming.priceMax() == null && current.priceMax() != null) {
            priceMax = current.priceMax().multiply(new BigDecimal("1.10"));
        }

        return new SearchIntent(
                coalesce(incoming.searchText(), current.searchText()),
                coalesce(incoming.location(), current.location()),
                clearBudget ? null : coalesce(incoming.priceMin(), current.priceMin()),
                priceMax,
                areaMin,
                areaMax,
                clearTopography ? null : coalesce(incoming.topography(), current.topography()),
                mergeBudgetFlexible(current, incoming, clearBudget),
                mergeTopographyFlexible(current, incoming, clearTopography),
                coalesce(incoming.status(), current.status()),
                coalesce(incoming.project(), current.project()),
                coalesce(incoming.featured(), current.featured()),
                coalesce(incoming.sort(), current.sort()),
                coalesce(incoming.propertyType(), current.propertyType())
        );
    }

    private <T> T coalesce(T newValue, T previousValue) {
        return newValue == null ? previousValue : newValue;
    }

    private Boolean mergeBudgetFlexible(SearchIntent current, SearchIntent incoming, boolean clearBudget) {
        if (clearBudget) return Boolean.TRUE;
        if (incoming.priceMin() != null || incoming.priceMax() != null) return Boolean.FALSE;
        return coalesce(incoming.budgetFlexible(), current.budgetFlexible());
    }

    private Boolean mergeTopographyFlexible(SearchIntent current, SearchIntent incoming, boolean clearTopography) {
        if (clearTopography) return Boolean.TRUE;
        if (incoming.topography() != null) return Boolean.FALSE;
        return coalesce(incoming.topographyFlexible(), current.topographyFlexible());
    }

    private boolean contains(String value, String token) {
        return value != null && value.toLowerCase().contains(token);
    }
}
