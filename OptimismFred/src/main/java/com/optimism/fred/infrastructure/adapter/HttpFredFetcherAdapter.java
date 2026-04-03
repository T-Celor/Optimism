package com.optimism.fred.infrastructure.adapter;

import com.optimism.fred.domain.port.SeriesFetcher;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

@ApplicationScoped
public class HttpFredFetcherAdapter implements SeriesFetcher {

    private static final Logger LOG = Logger.getLogger(HttpFredFetcherAdapter.class);

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    public String fetchSeriesCsv(String seriesId) {
        int maxRetries = 3;
        long backoffMs = 1000;

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                String url = "https://fred.stlouisfed.org/graph/fredgraph.csv?id=" + seriesId;

                HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(15))
                        .header("User-Agent", "OptimismFred/1.0 (contact@optimism.com)")
                        .header("Accept", "text/csv")
                        .build();

                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() != 200) {
                    throw new IOException("FRED HTTP error " + response.statusCode());
                }

                return response.body();

            } catch (Exception e) {
                LOG.warnf("Attempt %d/%d failed for %s: %s - %s",
                        attempt, maxRetries, seriesId, e.getClass().getSimpleName(), e.getMessage());

                if (attempt == maxRetries) {
                    throw new RuntimeException("All retries failed for FRED series " + seriesId, e);
                }

                try {
                    TimeUnit.MILLISECONDS.sleep(backoffMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Interrupted during backoff", ie);
                }
                backoffMs *= 2;
            }
        }
        throw new RuntimeException("Unexpected exit from retry loop for " + seriesId);
    }
}
