package com.terrum.concierge.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.terrum.projects.entity.LotStatus;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = false)
public record SearchIntent(
        @Size(max = 200, message = "El texto de busqueda no puede superar 200 caracteres")
        String searchText,

        @Size(max = 80, message = "La ubicacion no puede superar 80 caracteres")
        String location,

        @DecimalMin(value = "0.00", message = "El precio minimo no puede ser negativo")
        @DecimalMax(value = "999999999999999999.99", message = "El precio minimo supera el limite tecnico")
        @Digits(integer = 18, fraction = 2, message = "El precio minimo supera el formato permitido")
        BigDecimal priceMin,

        @DecimalMin(value = "0.00", message = "El precio maximo no puede ser negativo")
        @DecimalMax(value = "999999999999999999.99", message = "El precio maximo supera el limite tecnico")
        @Digits(integer = 18, fraction = 2, message = "El precio maximo supera el formato permitido")
        BigDecimal priceMax,

        @DecimalMin(value = "0.00", message = "El area minima no puede ser negativa")
        @DecimalMax(value = "999999999999.99", message = "El area minima supera el limite tecnico")
        @Digits(integer = 12, fraction = 2, message = "El area minima supera el formato permitido")
        BigDecimal areaMin,

        @DecimalMin(value = "0.00", message = "El area maxima no puede ser negativa")
        @DecimalMax(value = "999999999999.99", message = "El area maxima supera el limite tecnico")
        @Digits(integer = 12, fraction = 2, message = "El area maxima supera el formato permitido")
        BigDecimal areaMax,

        @Size(max = 40, message = "La topografia no puede superar 40 caracteres")
        String topography,
        Boolean budgetFlexible,
        Boolean topographyFlexible,
        LotStatus status,
        @Size(max = 120, message = "El proyecto no puede superar 120 caracteres")
        String project,
        Boolean featured,
        ConciergeSort sort,
        PropertyType propertyType
) {
    @AssertTrue(message = "El rango de precio no es valido")
    public boolean isValidPriceRange() {
        return priceMin == null || priceMax == null || priceMin.compareTo(priceMax) <= 0;
    }

    @AssertTrue(message = "El rango de area no es valido")
    public boolean isValidAreaRange() {
        return areaMin == null || areaMax == null || areaMin.compareTo(areaMax) <= 0;
    }

    public static SearchIntent empty() {
        return new SearchIntent(null, null, null, null, null, null, null, null, null, null, null, null, null, null);
    }
}
