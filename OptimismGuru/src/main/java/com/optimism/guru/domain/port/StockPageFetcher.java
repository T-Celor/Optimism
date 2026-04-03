package com.optimism.guru.domain.port;

import org.jsoup.nodes.Document;

public interface StockPageFetcher {
    Document loadPage(String url);
}
