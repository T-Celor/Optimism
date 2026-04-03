package com.optimism.guru.infrastructure.adapter;

import java.util.Random;

public class HeaderRotator {

    private static final Random RANDOM = new Random();

    private static final String[] ACCEPT = {
            "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8",
            "text/html,application/xml;q=0.9,*/*;q=0.8",
            "text/html,application/xhtml+xml;q=0.9,*/*;q=0.8"
    };

    private static final String[] LANG = {
            "en-US,en;q=0.9",
            "en-GB,en;q=0.8",
            "fr-FR,fr;q=0.9,en;q=0.8",
            "de-DE,de;q=0.9,en;q=0.8",
            "es-ES,es;q=0.9,en;q=0.8"
    };

    private static final String[] REFERERS = {
            "https://www.google.com/",
            "https://www.bing.com/",
            "https://duckduckgo.com/",
            "https://search.yahoo.com/",
            "https://www.ecosia.org/"
    };

    private static final String[] SEC_FETCH_SITE = {
            "none",
            "same-origin",
            "cross-site"
    };

    public static String randomAccept() {
        return ACCEPT[RANDOM.nextInt(ACCEPT.length)];
    }

    public static String randomLang() {
        return LANG[RANDOM.nextInt(LANG.length)];
    }

    public static String randomReferer() {
        return REFERERS[RANDOM.nextInt(REFERERS.length)];
    }

    public static String randomFetchSite() {
        return SEC_FETCH_SITE[RANDOM.nextInt(SEC_FETCH_SITE.length)];
    }
}