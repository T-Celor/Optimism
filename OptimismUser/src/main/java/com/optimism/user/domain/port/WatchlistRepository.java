package com.optimism.user.domain.port;

import java.util.List;

public interface WatchlistRepository {
    List<String> findSymbolsByUserId(Long userId);
    void addSymbol(Long userId, String symbol);
    void removeSymbol(Long userId, String symbol);
}
