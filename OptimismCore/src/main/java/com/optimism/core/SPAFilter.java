package com.optimism.core;

import io.quarkus.vertx.web.RouteFilter;
import io.vertx.core.http.Cookie;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.jwt.JsonWebToken;
import io.smallrye.jwt.auth.principal.JWTParser;
import io.smallrye.jwt.auth.principal.ParseException;

import java.util.List;
import java.util.Set;

/**
 * SPA Filter for History-based Routing and Authentication
 */
@ApplicationScoped
public class SPAFilter {

    @Inject
    JWTParser jwtParser;

    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/login",
            "/api/auth/login",
            "/api/auth/register"
    );

    private static final List<String> API_PREFIXES = List.of(
            "/api/",
            "/yield-strategy",
            "/harry-browne"
    );

    private static final List<String> STATIC_EXTENSIONS = List.of(
            ".js", ".css", ".png", ".jpg", ".jpeg", ".gif", ".svg", ".ico", ".woff", ".woff2", ".ttf", ".eot", ".json", ".html"
    );

    private static final Set<String> SPA_ROUTES = Set.of(
            "/home",
            "/login",
            "/backtest",
            "/strategy/threeyield",
            "/strategy/harry-browne",
            "/strategy/almat100",
            "/strategy/quadrant",
            "/strategy/barbell-portfolio",
            "/strategy/trendtimed",
            "/strategies/almat100-btcsim",
            "/indicator/threeyield",
            "/indicator/quadrant"
    );

    @RouteFilter(9)
    void filter(RoutingContext rc) {
        String path = rc.normalizedPath();

        // 1. Allow public paths
        if (PUBLIC_PATHS.contains(path)) {
            if (SPA_ROUTES.contains(path)) {
                rc.reroute("/index.html");
            }
            rc.next();
            return;
        }

        // 2. Allow static files
        if (STATIC_EXTENSIONS.stream().anyMatch(path::endsWith)) {
            rc.next();
            return;
        }

        // 3. Authentication Logic (Check Header then Cookie)
        String token = extractToken(rc);
        boolean isAuthenticated = false;

        if (token != null) {
            try {
                JsonWebToken jwt = jwtParser.parse(token);
                if (jwt.getGroups().contains("USER")) {
                    isAuthenticated = true;
                }
            } catch (ParseException e) {
                // Invalid token
            }
        }

        if (!isAuthenticated) {
            if (API_PREFIXES.stream().anyMatch(path::startsWith)) {
                rc.response().setStatusCode(401).end("Unauthorized");
                rc.reroute("/index.html");

            } else {
                rc.reroute("/index.html");
            }
            return;
        }

        // 4. API Pass-through
        if (API_PREFIXES.stream().anyMatch(path::startsWith)) {
            rc.next();
            return;
        }

        // 5. SPA Routing
        // If it's a known SPA route or a general path that should be handled by the SPA
        if (SPA_ROUTES.contains(path) || (!path.equals("/") && !path.equals("/index.html"))) {
            rc.reroute("/index.html");
            return;
        }

        rc.next();
    }

    private String extractToken(RoutingContext rc) {
        String authHeader = rc.request().getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        Cookie cookie = rc.request().getCookie("jwt");
        return (cookie != null) ? cookie.getValue() : null;
    }
}