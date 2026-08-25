package com.terrum.concierge.interpreter;

import com.terrum.concierge.model.ConciergeSort;
import com.terrum.concierge.model.PropertyType;
import com.terrum.concierge.model.SearchIntent;
import com.terrum.projects.entity.LotStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class DeterministicSearchIntentInterpreter implements SearchIntentInterpreter {

    public static final String ANY_TOPOGRAPHY = "__ANY_TOPOGRAPHY__";

    private static final Pattern PRICE_BETWEEN = Pattern.compile("\\bentre\\s+([\\d.,]+)\\s+(?:y|a)\\s+([\\d.,]+)\\s+millones?\\b");
    private static final Pattern PRICE_MAX = Pattern.compile("\\b(?:hasta|maximo|menos\\s+de|por\\s+debajo\\s+de)\\s+([\\d.,]+)\\s+millones?\\b");
    private static final Pattern PRICE_MAX_AFTER = Pattern.compile("\\b([\\d.,]+)\\s+millones?\\s+(?:maximo|como\\s+maximo|tope)\\b");
    private static final Pattern PRICE_MIN = Pattern.compile("\\b(?:desde|mas\\s+de|minimo)\\s+([\\d.,]+)\\s+millones?\\b");
    private static final Pattern AREA_BETWEEN = Pattern.compile("\\bentre\\s+([\\d.,]+)\\s+(?:y|a)\\s+([\\d.,]+)\\s*(?:metros?|m2|m²)\\b");
    private static final Pattern AREA_MIN = Pattern.compile("\\b(?:mas\\s+de|minimo|desde)\\s+([\\d.,]+)\\s*(?:metros?|m2|m²)\\b");
    private static final Pattern AREA_SINGLE = Pattern.compile("\\b(?:unos?|aprox(?:imadamente)?|de)?\\s*([\\d.,]+)\\s*(?:metros?|m2|m²)\\b");
    private static final Pattern LOCATION = Pattern.compile("\\b(?:en|por|cerca\\s+de)\\s+([a-z0-9áéíóúñü\\s,.-]{2,80})");

    @Override
    public SearchIntent interpret(String message) {
        String original = message == null ? "" : message.trim();
        String normalized = normalize(replaceBasicNumberWords(original));

        BigDecimal priceMin = null;
        BigDecimal priceMax = null;
        Matcher priceBetween = PRICE_BETWEEN.matcher(normalized);
        if (priceBetween.find()) {
            priceMin = toMillions(priceBetween.group(1));
            priceMax = toMillions(priceBetween.group(2));
        } else {
            Matcher max = PRICE_MAX.matcher(normalized);
            if (max.find()) {
                priceMax = toMillions(max.group(1));
            } else {
                Matcher maxAfter = PRICE_MAX_AFTER.matcher(normalized);
                if (maxAfter.find()) {
                    priceMax = toMillions(maxAfter.group(1));
                }
            }
            Matcher min = PRICE_MIN.matcher(normalized);
            if (min.find()) {
                priceMin = toMillions(min.group(1));
            }
        }

        BigDecimal areaMin = null;
        BigDecimal areaMax = null;
        Matcher areaBetween = AREA_BETWEEN.matcher(normalized);
        if (areaBetween.find()) {
            areaMin = parseNumber(areaBetween.group(1));
            areaMax = parseNumber(areaBetween.group(2));
        } else {
            Matcher minArea = AREA_MIN.matcher(normalized);
            if (minArea.find()) {
                areaMin = parseNumber(minArea.group(1));
            } else {
                Matcher singleArea = AREA_SINGLE.matcher(normalized);
                if (singleArea.find()) {
                    BigDecimal target = parseNumber(singleArea.group(1));
                    BigDecimal tolerance = target.multiply(new BigDecimal("0.10"));
                    areaMin = target.subtract(tolerance).setScale(2, RoundingMode.HALF_UP);
                    areaMax = target.add(tolerance).setScale(2, RoundingMode.HALF_UP);
                }
            }
        }

        String topography = extractTopography(normalized);
        Boolean budgetFlexible = extractBudgetFlexible(normalized);
        ConciergeSort sort = extractSort(normalized);
        String location = extractLocation(normalized);
        PropertyType propertyType = extractPropertyType(normalized);
        LotStatus status = extractStatus(normalized);
        String project = extractProject(original, normalized);

        return new SearchIntent(
                original.isBlank() ? null : original,
                location,
                priceMin,
                priceMax,
                areaMin,
                areaMax,
                topography,
                budgetFlexible,
                ANY_TOPOGRAPHY.equals(topography) ? Boolean.TRUE : null,
                status,
                project,
                null,
                sort,
                propertyType
        );
    }

    private String extractTopography(String value) {
        if (value.matches(".*\\b(sin importar topografia|sin preferencia de topografia|topografia indiferente|me es indiferente|indiferente)\\b.*")) {
            return ANY_TOPOGRAPHY;
        }
        if (value.matches(".*\\b(plan[oa]s?|plano|plana)\\b.*")) {
            return "plano";
        }
        if (value.matches(".*\\b(ondulad[oa]s?|ondulado|ondulada)\\b.*")) {
            return "ondulado";
        }
        if (value.matches(".*\\b(inclinad[oa]s?|inclinado|inclinada|pendiente)\\b.*") && !value.contains("no sea tan inclinado")) {
            return "inclinado";
        }
        if (value.matches(".*\\b(mixt[oa]s?|mixto|mixta)\\b.*")) {
            return "mixto";
        }
        return null;
    }

    private Boolean extractBudgetFlexible(String value) {
        if (value.matches(".*\\b(me da igual el presupuesto|me da igual presupuesto|sin importar presupuesto|no importa el presupuesto|presupuesto indiferente)\\b.*")) {
            return Boolean.TRUE;
        }
        return null;
    }

    private ConciergeSort extractSort(String value) {
        if (value.contains("mas grande") || value.contains("el mas grande")) {
            return ConciergeSort.LARGEST;
        }
        if (value.contains("mas pequeno") || value.contains("el mas pequeno")) {
            return ConciergeSort.SMALLEST;
        }
        if (value.contains("mas barato") || value.contains("mas economico") || value.contains("el mas economico")) {
            return ConciergeSort.PRICE_ASC;
        }
        if (value.contains("mas caro") || value.contains("el mas caro")) {
            return ConciergeSort.PRICE_DESC;
        }
        return null;
    }

    private String extractLocation(String value) {
        String knownMunicipality = extractKnownMunicipality(value);
        if (knownMunicipality != null) {
            return knownMunicipality;
        }
        Matcher matcher = LOCATION.matcher(value);
        if (!matcher.find()) {
            return null;
        }
        String candidate = matcher.group(1)
                .replaceAll("\\b(?:hasta|maximo|menos de|desde|entre|con|solo|un|una|lote|lotes|casa|apartamento|finca|local|metros?|m2|m²).*$", "")
                .replaceAll("[^a-z0-9áéíóúñü\\s,.-]", "")
                .trim();
        return candidate.isBlank() ? null : candidate.substring(0, Math.min(candidate.length(), 80));
    }

    private String extractKnownMunicipality(String value) {
        String[] municipalities = {"quimbaya", "montenegro", "armenia", "filandia", "circasia", "salento", "calarca", "tebaida", "la tebaida", "pijao", "cordoba", "genova", "buenavista"};
        for (String municipality : municipalities) {
            if (value.matches(".*\\b" + Pattern.quote(municipality) + "\\b.*")) {
                return municipality;
            }
        }
        if (value.matches(".*\\bquindio\\b.*")) {
            return "quindio";
        }
        return null;
    }

    private String extractProject(String original, String normalized) {
        Matcher matcher = Pattern.compile("\\bproyecto\\s+([a-z0-9áéíóúñü\\s,.-]{2,80})").matcher(normalized);
        if (!matcher.find()) {
            return null;
        }
        String candidate = matcher.group(1)
                .replaceAll("\\b(?:en|por|hasta|maximo|menos de|desde|entre|con|solo|lote|lotes|metros?|m2|m²).*$", "")
                .trim();
        if (candidate.isBlank()) {
            return null;
        }
        return original.substring(Math.max(0, original.toLowerCase(Locale.ROOT).indexOf("proyecto") + 8)).trim();
    }

    private PropertyType extractPropertyType(String value) {
        if (value.matches(".*\\b(casas?|viviendas?)\\b.*")) {
            return PropertyType.HOUSE;
        }
        if (value.matches(".*\\b(apartamentos?|apto)\\b.*")) {
            return PropertyType.APARTMENT;
        }
        if (value.matches(".*\\b(fincas?)\\b.*")) {
            return PropertyType.FARM;
        }
        if (value.matches(".*\\b(local(?:es)?|comercial(?:es)?)\\b.*")) {
            return PropertyType.COMMERCIAL;
        }
        if (value.matches(".*\\b(lotes?|terrenos?|parcelas?)\\b.*")) {
            return PropertyType.LOT;
        }
        return null;
    }

    private LotStatus extractStatus(String value) {
        if (value.matches(".*\\b(vendido|vendidos|sold)\\b.*")) {
            return LotStatus.SOLD;
        }
        if (value.matches(".*\\b(reservado|reservados|reserved)\\b.*")) {
            return LotStatus.RESERVED;
        }
        if (value.matches(".*\\b(disponible|disponibles|available)\\b.*")) {
            return LotStatus.AVAILABLE;
        }
        return null;
    }

    private BigDecimal toMillions(String value) {
        return parseNumber(value).multiply(new BigDecimal("1000000"));
    }

    private BigDecimal parseNumber(String value) {
        String clean = value.replace(".", "").replace(",", ".");
        return new BigDecimal(clean).setScale(2, RoundingMode.HALF_UP);
    }

    private String normalize(String value) {
        String lower = value.toLowerCase(Locale.ROOT)
                .replace('²', '2');
        return Normalizer.normalize(lower, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }

    private String replaceBasicNumberWords(String value) {
        return value
                .replaceAll("(?i)\\bdos\\s+mil\\b", "2000")
                .replaceAll("(?i)\\btres\\s+mil\\b", "3000")
                .replaceAll("(?i)\\bmil\\b", "1000")
                .replaceAll("(?i)\\bquinientos\\b", "500")
                .replaceAll("(?i)\\bseiscientos\\b", "600")
                .replaceAll("(?i)\\bsetecientos\\b", "700")
                .replaceAll("(?i)\\bochocientos\\b", "800")
                .replaceAll("(?i)\\bnovecientos\\b", "900")
                .replaceAll("(?i)\\bcien\\b", "100")
                .replaceAll("(?i)\\bciento\\s+cincuenta\\b", "150")
                .replaceAll("(?i)\\bciento\\s+sesenta\\b", "160")
                .replaceAll("(?i)\\bciento\\s+ochenta\\b", "180")
                .replaceAll("(?i)\\bdoscientos\\b", "200");
    }
}
