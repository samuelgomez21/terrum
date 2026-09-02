package com.terrum.shared.pagination;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class PaginationGuard {

    public static final int MAX_PUBLIC_PAGE = 100;
    public static final int MAX_ADMIN_PAGE = 1000;

    private PaginationGuard() {
    }

    public static int requirePageInRange(int page, int maxPage) {
        if (page < 0 || page > maxPage) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pagina fuera de rango");
        }
        return page;
    }
}
