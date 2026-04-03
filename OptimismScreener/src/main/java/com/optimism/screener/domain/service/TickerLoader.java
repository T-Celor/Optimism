package com.optimism.screener.domain.service;

import com.optimism.screener.domain.cache.MyCache;
import io.quarkus.runtime.StartupEvent;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.context.ManagedExecutor;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class TickerLoader {

    @Inject ScreenerService service;
    @Inject MyCache cache;

    @ConfigProperty(name = "app.ticker.file", defaultValue = "tickers")
    String tickerFile;
    @ConfigProperty(name = "app.ticker.enabled", defaultValue = "true")
    Boolean tickerLoadingEnabled;
    @ConfigProperty(name = "app.ticker.base-dir", defaultValue = ".")
    String baseDir;

    @Inject
    ManagedExecutor executor;

    void onStart(@Observes StartupEvent ev) {
        executor.runAsync(this::startLoading);
    }

    @Scheduled(cron = "0 0 1 * * ?")
    void scheduledLoading() {
        startLoading();
    }

    void startLoading() {
        if (!tickerLoadingEnabled) return;

        LocalDate today = LocalDate.now();

        System.out.println("[TickerLoader] [FETCH] Loading fresh data from GuruFocus...");
        List<String> tickers = readTickersFromFile();
        if (tickers.isEmpty()) return;

        loadTickers(tickers, today);
    }

    private void loadTickers(List<String> tickers, LocalDate date) {
        for (int i = 0; i < tickers.size(); i++) {
            String ticker = tickers.get(i);
            try {
                System.out.println("[TickerLoader] [" + (i + 1) + "/" + tickers.size() + "] Fetching: " + ticker);
                service.getAllMetrics(ticker);
            } catch (Exception e) {
                System.out.println("[TickerLoader] [ERROR] " + ticker + ": " + e.getMessage());
            }
        }
        System.out.println("[TickerLoader] [OK] Incremental caching completed.");
    }

    private List<String> readTickersFromFile()  {
        List<String> tickers = new ArrayList<>();
        try {
            Path path = Paths.get(baseDir, tickerFile).toAbsolutePath().normalize();
            BufferedReader br;
            if (Files.isRegularFile(path)) {
                br = Files.newBufferedReader(path, StandardCharsets.UTF_8);
            } else {
                InputStream is = Thread.currentThread().getContextClassLoader().getResourceAsStream(tickerFile);
                if (is == null) return tickers;
                br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            }
            String line;
            while ((line = br.readLine()) != null) {
                String t = line.trim();
                if (!t.isEmpty() && !t.startsWith("#")) tickers.add(t);
            }
            br.close();
        } catch (IOException e) {
            System.out.println("[TickerLoader] [ERROR] Reading file: " + e.getMessage());
        }
        return tickers;
    }
}
