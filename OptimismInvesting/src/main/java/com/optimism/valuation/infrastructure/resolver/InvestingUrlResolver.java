package com.optimism.valuation.infrastructure.resolver;

import jakarta.enterprise.context.ApplicationScoped;

import java.text.Normalizer;
import java.util.Locale;

@ApplicationScoped
public class InvestingUrlResolver {

    public String resolve10YearBondUrl(String country) {
        String decoded = country;
        try {
            decoded = java.net.URLDecoder.decode(country, java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            // fallback to original
        }
        String slug = slugify(decoded);

        if ("united-states".equals(slug)) {
            return "https://www.investing.com/rates-bonds/u.s.-10-year-bond-yield";
        }

        if ("united-kingdom".equals(slug)) {
            return "https://www.investing.com/rates-bonds/uk-10-year-bond-yield";
        }

        if ("luxembourg".equals(slug)) {
            return "https://www.investing.com/rates-bonds/france-10-year-bond-yield";
        }

        return "https://www.investing.com/rates-bonds/"
                + slug
                + "-10-year-bond-yield";
    }

    private String slugify(String input) {

        String normalized =
                Normalizer.normalize(
                        input,
                        Normalizer.Form.NFD
                );

        normalized =
                normalized.replaceAll(
                        "\\p{InCombiningDiacriticalMarks}+",
                        ""
                );

        return normalized
                .toLowerCase(Locale.ROOT)
                .replace("&", "and")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
    }
}