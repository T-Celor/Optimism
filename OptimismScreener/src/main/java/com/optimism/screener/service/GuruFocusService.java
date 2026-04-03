package com.optimism.screener.service;

import com.optimism.screener.cache.MyCache;
import com.optimism.screener.entity.StockMetrics;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ApplicationScoped
public class GuruFocusService {

    @Inject
    MyCache cache;

    private Document loadPage(String url) {
        String cacheKey = "Html/" + url;
        Object htmlObj = cache.get(cacheKey);
        if (htmlObj != null) {
            return Jsoup.parse(htmlObj.toString());
        }

        try {
            // Random delay to avoid rate limiting (500-2000ms)
            long delay = 10 + (long)(Math.random() * 50);
            Thread.sleep(delay);
            
            Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36 Edg/130.0.0.0")
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,image/apng,*/*;q=0.8,application/signed-exchange;v=b3;q=0.7")
                    .header("Accept-Language", "en-US,en;q=0.9")
                    .header("Referer", "https://www.google.com/")
                    .header("Cache-Control", "max-age=0")
                    .header("Sec-Fetch-Dest", "document")
                    .header("Sec-Fetch-Mode", "navigate")
                    .header("Sec-Fetch-Site", "none")
                    .header("Sec-Fetch-User", "?1")
                    .header("Upgrade-Insecure-Requests", "1")
                    .header("Connection", "keep-alive")
                    .header("Keep-Alive", "timeout=5, max=100")
                    .header("DNT", "1")
                    .cookie("_ga", "GA1.2." + Math.random() * 100000000 + "." + System.currentTimeMillis())
                    .timeout(20_000)
                    .followRedirects(true)
                    .ignoreHttpErrors(false)
                    .get();
            cache.put(cacheKey, doc.outerHtml());
            System.out.println("✅ Fetched " + url);
            return doc;
        } catch (IOException e) {
            System.out.println("⚠️ Failed to fetch " + url + ": " + e.getMessage());
            throw new RuntimeException("Failed to fetch " + url + " - Premium content, IP blocked, or rate limited. Try again later.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Request interrupted", e);
        }
    }

    public StockMetrics getAllMetrics(String symbol) {
        // First check cache, then database for today
        StockMetrics cached = cache.getOrLoadFromDb(symbol, LocalDate.now());
        if (cached != null) {
            System.out.println("📦 Using cached/database data for " + symbol);
            return cached;
        }

        // Not in cache or database, fetch from GuruFocus
        System.out.println("🌐 Fetching fresh data from GuruFocus for " + symbol);
        StockMetrics m = new StockMetrics();
        m.symbol = symbol;

        try {
            // ROIC page (most data) – NOTE: now paywalled for Premium only
            Document roic = loadPage("https://www.gurufocus.com/term/roic/" + symbol);

            m.stockName = getText(roic, "#target_def_description > p:nth-child(2) > a:nth-child(1)");
            m.sector = getText(roic, "#breadcrumb > div > a:nth-child(5)");
            m.subSector = getText(roic, "#breadcrumb > div > a:nth-child(7)");
            m.price = parseFloat(roic, "#def_body_detail_height > a > div > div > div:nth-child(4) > div:nth-child(1) > span:nth-child(2)");
            m.gfValue = parseFloat(roic, "#def_body_detail_height > a > div > div > div:nth-child(4) > div:nth-child(2) > span:nth-child(2)");

            // Calculate valuation
            if (m.price != null && m.gfValue != null && !Double.isNaN(m.price) && !Double.isNaN(m.gfValue) && m.gfValue != 0) {
                double diff = (m.gfValue - m.price) / m.price;
                m.valuation = diff * 100.0;
            } else {
                m.valuation = null;
            }

            // PE TTM (still public)
            Document pettm = loadPage("https://www.gurufocus.com/term/pettm/" + symbol);
            m.peTtm = parseFloat(pettm, "#target_def_description > p:nth-child(3) > strong:nth-child(11)");

            // EVA Yield (needs ROIC + EV page)
            m.evaYield = calculateEvaYield(symbol, roic);

            // GF ratio
            Document gfDoc = loadPage("https://www.gurufocus.com/term/gf-score/" + symbol);
            m.gfScore = getText(gfDoc, "#def_body_detail_height > a > div > div > div:nth-child(3) > span:nth-child(1)");

            Element container = gfDoc.getElementById("target_def_description");
            if (container == null) {
                // fallback: try the second one if duplicated
                Elements containers = gfDoc.select("div[id=target_def_description]");
                if (!containers.isEmpty()) {
                    container = containers.get(containers.size() - 1); // last one usually has the list
                }
            }

            List<String> ranks = new ArrayList<>();

            if (container != null) {
                String fullText = container.text()
                        .replaceAll("\\s+", " ")           // normalize spaces
                        .replaceAll("\\s*([:/])\\s*", " $1 ")  // keep space around : and /
                        .replaceAll(" ", "")
                        .trim();

                // Regex: look for " : X/10" or ":X/10" or similar – capture the digit(s)
                Pattern pattern = Pattern.compile(":\\s*(\\d{1,2})/10");
                Matcher matcher = pattern.matcher(fullText);

                while (matcher.find()) {
                    ranks.add(matcher.group(1));  // e.g. "7", "9", "9", "8", "5"
                }
            }

            m.financialStrengthRank = Integer.parseInt(ranks.get(0));
            m.profitabilityRank     = Integer.parseInt(ranks.get(1));
            m.growthRank            = Integer.parseInt(ranks.get(2));
            m.gfValueRank           = Integer.parseInt(ranks.get(3));
            m.momentumRank          = Integer.parseInt(ranks.get(4));

            m.qualityScore  = (m.financialStrengthRank + m.profitabilityRank + m.growthRank) / 3.0;
            m.momentumScore = m.momentumRank.doubleValue();
            m.valueScore    = m.gfValueRank.doubleValue();

            // === BUILD THE TAG LIST ===
            m.tags.clear();

            if (m.qualityScore >= 8.0)      m.tags.add(StockMetrics.FactorTag.HIGH_QUALITY);
            else if (m.qualityScore >= 6.0) m.tags.add(StockMetrics.FactorTag.MEDIUM_QUALITY);
            else                            m.tags.add(StockMetrics.FactorTag.LOW_QUALITY);

            if (m.momentumScore >= 8)       m.tags.add(StockMetrics.FactorTag.STRONG_MOMENTUM);
            else if (m.momentumScore >= 6)  m.tags.add(StockMetrics.FactorTag.MEDIUM_MOMENTUM);
            else                            m.tags.add(StockMetrics.FactorTag.WEAK_MOMENTUM);

            if (m.valueScore >= 8)          m.tags.add(StockMetrics.FactorTag.ATTRACTIVE_VALUE);
            else if (m.valueScore >= 6)     m.tags.add(StockMetrics.FactorTag.FAIR_VALUE);
            else                            m.tags.add(StockMetrics.FactorTag.POOR_VALUE);


            // PE TTM (still public)
            Document moatDoc = loadPage("https://www.gurufocus.com/term/moat-score/" + symbol);
            String moatRaw = getText(moatDoc, "#def_body_detail_height > h1 > span");
            m.moatScore = (moatRaw == null || moatRaw.isBlank()) ? 0 :
                    Integer.parseInt(
                            moatRaw.replaceAll("[^/0-9]", "")
                                    .split("/")[0]
                    );
            m.status = "OK";

        } catch (Exception e) {
            m.status = "Error: " + e.getMessage();
            System.err.println("❌ Error fetching " + symbol + ": " + e.getMessage());
        }
        
        // Store metrics in cache
        cache.putStockMetrics(symbol, m);
        return m;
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
        // Reuse ROIC doc for wacc/roic/investedCapital
        double wacc = parseFloat(roicDoc, "#target_def_explanation > p.term_cal > strong:nth-child(3)") / 100;
        double roic = parseFloat(roicDoc, "#target_def_explanation > p.term_cal > strong:nth-child(4)") / 100;
        double invested = parseFloat(roicDoc, "#target_def_calculation > div:nth-child(14) > table > tbody > tr:nth-child(5) > td:nth-child(2)");

        Document evDoc = loadPage("https://www.gurufocus.com/term/enterprise-value/" + symbol);
        double ev = parseFloat(evDoc, "#target_def_explanation > div:nth-child(10) > table > tbody > tr:nth-child(2) > td:nth-child(3)");

        if (Double.isNaN(ev) || ev == 0) return Double.NaN;
        double eva = (roic - wacc) * invested;
        return Math.round((eva / ev) * 10000.0) / 10000.0;
    }
}