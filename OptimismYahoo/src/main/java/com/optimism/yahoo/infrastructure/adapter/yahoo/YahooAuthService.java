package com.optimism.yahoo.infrastructure.adapter.yahoo;

import jakarta.enterprise.context.ApplicationScoped;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

@ApplicationScoped
public class YahooAuthService {

    private static final String FC_URL = "https://fc.yahoo.com/";
    private static final String GET_CRUMB_URL = "https://query1.finance.yahoo.com/v1/test/getcrumb";
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36";

    private String cachedCrumb;
    private String cachedCookie;
    private long lastRefresh = 0;
    private static final long CACHE_DURATION = Duration.ofMinutes(20).toMillis();

    public synchronized String getCrumb() {
        if (cachedCrumb == null || isExpired()) {
            refresh();
        }
        return cachedCrumb != null ? cachedCrumb : "";
    }

    public synchronized String getCookie() {
        if (cachedCookie == null || isExpired()) {
            refresh();
        }
        return cachedCookie != null ? cachedCookie : "";
    }

    public synchronized void refreshAuth() {
        refresh();
    }

    private void refresh() {
        try {
            CookieManager cookieManager = new CookieManager();
            cookieManager.setCookiePolicy(CookiePolicy.ACCEPT_ALL);

            HttpClient client = HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.ALWAYS)
                    .cookieHandler(cookieManager)
                    .connectTimeout(Duration.ofSeconds(15))
                    .build();

            HttpRequest fcRequest = HttpRequest.newBuilder()
                    .uri(URI.create(FC_URL))
                    .header("User-Agent", USER_AGENT)
                    .timeout(Duration.ofSeconds(20))
                    .build();

            client.send(fcRequest, HttpResponse.BodyHandlers.ofString());

            List<HttpCookie> cookies = cookieManager.getCookieStore().getCookies();
            cachedCookie = cookies.stream()
                    .map(c -> c.getName() + "=" + c.getValue())
                    .collect(Collectors.joining("; "));

            HttpRequest crumbRequest = HttpRequest.newBuilder()
                    .uri(URI.create(GET_CRUMB_URL))
                    .header("User-Agent", USER_AGENT)
                    .header("Cookie", cachedCookie)
                    .timeout(Duration.ofSeconds(15))
                    .build();

            HttpResponse<String> crumbResponse = client.send(crumbRequest, HttpResponse.BodyHandlers.ofString());
            
            if (crumbResponse.statusCode() == 200) {
                cachedCrumb = crumbResponse.body().trim();
                lastRefresh = System.currentTimeMillis();
            }
        } catch (Exception ignored) {}
    }

    private boolean isExpired() {
        return System.currentTimeMillis() - lastRefresh > CACHE_DURATION;
    }
}
