package com.optimism.screener.service;

import com.optimism.screener.cache.MyCache;
import io.quarkus.logging.Log;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@ApplicationScoped
public class TickerLoader {

    @Inject
    GuruFocusService service;

    @Inject
    MyCache cache;

    @ConfigProperty(name = "app.ticker.file", defaultValue = "tickers")
    String tickerFile;

    @ConfigProperty(name = "app.ticker.enabled", defaultValue = "true")
    Boolean tickerLoadingEnabled;

    @ConfigProperty(name = "app.ticker.async", defaultValue = "true")
    Boolean asyncLoading;

    @ConfigProperty(name = "app.ticker.base-dir", defaultValue = ".")
    String baseDir;             // "." = current dir, or override to project root etc.

    void onStart(@Observes StartupEvent ev) {
        if (!tickerLoadingEnabled) {
            System.out.println("⏭️ Ticker loading disabled");
            return;
        }

        LocalDate today = LocalDate.now();
        System.out.println("📅 Today's date: " + today);

        // Try to load from database first
        System.out.println("🔍 Checking database for today's cache...");
        cache.loadFromDatabase(today);

        // Check if we have data in cache (either from DB or previously loaded)
        int cachedCount = cache.retrieveAll().size();
        if (cachedCount > 0) {
            System.out.println("✅ Found " + cachedCount + " stocks in cache/database for today");
            System.out.println("⏭️ Skipping GuruFocus fetch - using cached data");
            return;
        }

        // No data for today, fetch from GuruFocus
        System.out.println("🚀 No cached data for today - loading fresh from GuruFocus");
        System.out.println("📋 Reading tickers from file: " + tickerFile);

        List<String> tickers = readTickersFromFile();
        System.out.println("📊 Found " + tickers.size() + " tickers to cache");

        if (tickers.isEmpty()) {
            System.out.println("⚠️ No tickers found in file");
            return;
        }

        if (asyncLoading) {
            loadAsynchronously(tickers, today);
        } else {
            loadSynchronously(tickers, today);
        }
    }

    private void loadAsynchronously(List<String> tickers, LocalDate date) {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.submit(() -> {
            loadTickers(tickers, date);
            executor.shutdown();
        });
    }

    private void loadSynchronously(List<String> tickers, LocalDate date) {
        loadTickers(tickers, date);
    }

    private void loadTickers(List<String> tickers, LocalDate date) {
        for (int i = 0; i < tickers.size(); i++) {
            String ticker = tickers.get(i);
            try {
                System.out.println("📊 [" + (i + 1) + "/" + tickers.size() + "] Fetching data for: " + ticker);
                service.getAllMetrics(ticker);
            } catch (Exception e) {
                System.out.println("❌ Error loading " + ticker + ": " + e.getMessage());
            }
        }
        System.out.println("✅ Ticker cache loading completed!");

        cache.saveToDatabase(date);
    }

    private Reader createTickerReader() throws IOException {
        Path resolvedPath = Paths.get(baseDir, tickerFile)
                .toAbsolutePath()
                .normalize();

        if (Files.isRegularFile(resolvedPath)) {
            Log.infof("Loading tickers from filesystem → %s", resolvedPath);
            return Files.newBufferedReader(resolvedPath, StandardCharsets.UTF_8);
        }

        Log.infof("Filesystem path not found → trying classpath: %s", tickerFile);
        InputStream is = Thread.currentThread().getContextClassLoader()
                .getResourceAsStream(tickerFile);

        if (is == null) {
            is = Thread.currentThread().getContextClassLoader()
                    .getResourceAsStream("/" + tickerFile);
        }

        if (is == null) {
            throw new FileNotFoundException(
                    "Ticker file not found at filesystem: " + resolvedPath +
                            " nor on classpath: " + tickerFile);
        }

        Log.infof("Loaded from classpath → %s", tickerFile);
        return new InputStreamReader(is, StandardCharsets.UTF_8);
    }

    private List<String> readTickersFromFile()  {
        List<String> tickers = new ArrayList<>();

        try {
            Reader readerNative = createTickerReader();
            BufferedReader reader = new BufferedReader(readerNative);

            String line;
            while ((line = reader.readLine()) != null) {
                String ticker = line.trim();
                if (!ticker.isEmpty() && !ticker.startsWith("#")) {
                    tickers.add(ticker);
                }
            }
        } catch (IOException e) {
            System.out.println("❌ Error reading tickers file: " + e.getMessage());
        }
        return tickers;
    }
}

