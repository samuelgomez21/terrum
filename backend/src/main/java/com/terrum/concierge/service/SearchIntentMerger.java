package com.terrum.concierge.service;

import com.terrum.concierge.model.SearchIntent;
import org.springframework.stereotype.Component;

@Component
public class SearchIntentMerger {

    public SearchIntent merge(SearchIntent currentIntent, SearchIntent newIntent) {
        SearchIntent current = currentIntent == null ? SearchIntent.empty() : currentIntent;
        SearchIntent incoming = newIntent == null ? SearchIntent.empty() : newIntent;

        return new SearchIntent(
                coalesce(incoming.searchText(), current.searchText()),
                coalesce(incoming.location(), current.location()),
                coalesce(incoming.priceMin(), current.priceMin()),
                coalesce(incoming.priceMax(), current.priceMax()),
                coalesce(incoming.areaMin(), current.areaMin()),
                coalesce(incoming.areaMax(), current.areaMax()),
                coalesce(incoming.topography(), current.topography()),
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
}
