package com.optimism.guru.infrastructure.adapter;

import com.optimism.guru.domain.port.StockPageFetcher;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.IOException;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class JsoupPageFetcherAdapter implements StockPageFetcher {

    private final ConcurrentHashMap<String, String> htmlCache = new ConcurrentHashMap<>();

    @Scheduled(delay = 3600*1000*12, every = "12h")
    void clearCache() {
        htmlCache.clear();
    }

    @Override
    public Document loadPage(String url) {
        String cacheKey = "Html/" + url;
        String cachedHtml = htmlCache.get(cacheKey);
        if (cachedHtml != null) {
            return Jsoup.parse(cachedHtml);
        }

        try {
            long delay = 10000 + (long) (Math.random() * 50000);
            Thread.sleep(delay);

            Document doc = Jsoup.connect(url)
                    .userAgent(UserAgentRotator.getRandomAgent())
                    .header("Accept", HeaderRotator.randomAccept())
                    .header("Accept-Language", HeaderRotator.randomLang())
                    .header("Referer", HeaderRotator.randomReferer())
                    .header("Upgrade-Insecure-Requests", "1")
                    .header("Sec-Fetch-Dest", "document")
                    .header("Sec-Fetch-Mode", "navigate")
                    .header("Sec-Fetch-Site", HeaderRotator.randomFetchSite())
                    .header("Sec-Fetch-User", "?1")
                    .header("DNT", String.valueOf(new Random().nextInt(2)))
                    .header("Connection", "keep-alive")
                    .timeout(20000)
                    .get();

            htmlCache.put(cacheKey, doc.outerHtml());
            return doc;
        } catch (IOException e) {
            System.out.println("Failed to fetch " + url + ": " + e.getMessage());
            throw new RuntimeException("Failed to fetch " + url, e);
        } catch (InterruptedException e) {
            System.out.println("Request interrupted " + e.getMessage());
            Thread.currentThread().interrupt();
            throw new RuntimeException("Request interrupted", e);
        }
    }


}
