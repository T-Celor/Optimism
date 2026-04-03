package com.optimism.valuation.infrastructure.adapter;

import com.optimism.valuation.domain.port.SovereignBondYieldProvider;
import com.optimism.valuation.infrastructure.resolver.InvestingUrlResolver;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.MathContext; // Import MathContext

@ApplicationScoped
public class InvestingBondYieldAdapter
        implements SovereignBondYieldProvider {

    @Inject
    InvestingUrlResolver urlResolver;

    @Override
    public BigDecimal get10YearYield(String country) {

        String url = urlResolver.resolve10YearBondUrl(country);
        Document doc;

        try {
            doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/108.0.0.0 Safari/537.36")
                    .timeout(20000) // 20 seconds timeout
                    .get();
        } catch (IOException e) {
            System.err.println("Failed to fetch " + url + ": " + e.getMessage());
            throw new RuntimeException("Failed to fetch " + url, e);
        }

        Element yieldElement = doc.selectFirst("[data-test='instrument-price-last']");

        if (yieldElement == null) {
            throw new IllegalStateException(
                    "Cannot retrieve yield for " + country + ". Element not found with selector [data-test='instrument-price-last']"
            );
        }

        String raw =
                yieldElement.text()
                        .replace("%", "")
                        .replace(",", ".")
                        .trim();

        // Re-adding the division by 100 to convert percentage to decimal
        return new BigDecimal(raw).divide(BigDecimal.valueOf(100), MathContext.DECIMAL64);
    }
}