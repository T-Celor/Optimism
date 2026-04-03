package com.optimism.guru.domain.service;

import com.optimism.guru.domain.model.GuruStockData;
import com.optimism.guru.domain.port.StockPageFetcher;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ApplicationScoped
public class GuruStockService {

    @Inject
    StockPageFetcher fetcher;

    public GuruStockData getStockData(String symbol) {
        GuruStockData data = new GuruStockData();
        data.symbol = symbol;

        try {
            Document roic = fetcher.loadPage("https://www.gurufocus.com/term/roic/" + symbol);

            data.stockName = getText(roic, "#target_def_description > p:nth-child(2) > a:nth-child(1)");
            data.sector = getText(roic, "#breadcrumb > div > a:nth-child(5)");
            data.subSector = getText(roic, "#breadcrumb > div > a:nth-child(7)");
            data.price = parseFloat(roic, "#def_body_detail_height > a > div > div > div:nth-child(4) > div:nth-child(1) > span:nth-child(2)");
            data.gfValue = parseFloat(roic, "#def_body_detail_height > a > div > div > div:nth-child(4) > div:nth-child(2) > span:nth-child(2)");

            if (data.price != null && data.gfValue != null && !Double.isNaN(data.price) && !Double.isNaN(data.gfValue) && data.gfValue != 0) {
                data.valuation = (data.gfValue - data.price) / data.price * 100.0;
            }

            data.evaYield = calculateEvaYield(symbol, roic);

            Document pettm = fetcher.loadPage("https://www.gurufocus.com/term/pettm/" + symbol);
            data.peTtm = parseFloat(pettm, "#target_def_description > p:nth-child(3) > strong:nth-child(11)");

            Document gfDoc = fetcher.loadPage("https://www.gurufocus.com/term/gf-score/" + symbol);
            data.gfScore = getText(gfDoc, "#def_body_detail_height > a > div > div > div:nth-child(3) > span:nth-child(1)");

            Element container = gfDoc.getElementById("target_def_description");
            if (container == null) {
                Elements containers = gfDoc.select("div[id=target_def_description]");
                if (!containers.isEmpty()) container = containers.get(containers.size() - 1);
            }

            List<String> ranks = new ArrayList<>();
            if (container != null) {
                String fullText = container.text().replaceAll("\\s+", " ")
                        .replaceAll("\\s*([:/])\\s*", " $1 ")
                        .replaceAll(" ", "")
                        .trim();
                Matcher matcher = Pattern.compile(":\\s*(\\d{1,2})/10").matcher(fullText);
                while (matcher.find()) ranks.add(matcher.group(1));
            }

            if (ranks.size() >= 5) {
                data.financialStrengthRank = Integer.parseInt(ranks.get(0));
                data.profitabilityRank = Integer.parseInt(ranks.get(1));
                data.growthRank = Integer.parseInt(ranks.get(2));
                data.gfValueRank = Integer.parseInt(ranks.get(3));
                data.momentumRank = Integer.parseInt(ranks.get(4));
            }

            data.qualityScore = (data.financialStrengthRank + data.profitabilityRank + data.growthRank) / 3.0;
            data.momentumScore = data.momentumRank != null ? data.momentumRank.doubleValue() : 0;
            data.valueScore = data.gfValueRank != null ? data.gfValueRank.doubleValue() : 0;

            Document moatDoc = fetcher.loadPage("https://www.gurufocus.com/term/moat-score/" + symbol);
            String moatRaw = getText(moatDoc, "#def_body_detail_height > h1 > span");
            data.moatScore = (moatRaw == null || moatRaw.isBlank()) ? 0 :
                    Integer.parseInt(moatRaw.replaceAll("[^/0-9]", "").split("/")[0]);

        } catch (Exception e) {
            data.status = "Error: " + e.getMessage();
        }

        return data;
    }

    private double parseFloat(Document doc, String selector) {
        Element el = doc.selectFirst(selector);
        if (el == null) return Double.NaN;
        String text = el.text().replaceAll("[^0-9.-]", "").replace(",", ".");
        return text.isEmpty() ? Double.NaN : Double.parseDouble(text);
    }

    private String getText(Document doc, String selector) {
        Element el = doc.selectFirst(selector);
        return el != null ? el.text().trim() : "";
    }

    private double calculateEvaYield(String symbol, Document roicDoc) {
        double wacc = parseFloat(roicDoc, "#target_def_explanation > p.term_cal > strong:nth-child(3)") / 100;
        double roic = parseFloat(roicDoc, "#target_def_explanation > p.term_cal > strong:nth-child(4)") / 100;
        double invested = parseFloat(roicDoc, "#target_def_calculation > div:nth-child(14) > table > tbody > tr:nth-child(5) > td:nth-child(2)");

        Document evDoc = fetcher.loadPage("https://www.gurufocus.com/term/enterprise-value/" + symbol);
        double ev = parseFloat(evDoc, "#target_def_explanation > div:nth-child(10) > table > tbody > tr:nth-child(2) > td:nth-child(3)");

        if (Double.isNaN(ev) || ev == 0) return Double.NaN;
        double eva = (roic - wacc) * invested;
        return Math.round((eva / ev) * 10000.0) / 10000.0;
    }
}
