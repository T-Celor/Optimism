package com.optimism.user.domain.service;

import com.optimism.user.domain.port.WatchlistRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;

@ApplicationScoped
public class WatchlistService {

    @Inject
    WatchlistRepository repository;

    public List<String> getUserWatchlist(Long userId) {
        return repository.findSymbolsByUserId(userId);
    }

    @Transactional
    public void addToWatchlist(Long userId, String symbol) {
        if (symbol == null || symbol.trim().isEmpty()) {
            throw new IllegalArgumentException("Symbol is required");
        }
        repository.addSymbol(userId, symbol.trim());
    }

    @Transactional
    public void removeFromWatchlist(Long userId, String symbol) {
        repository.removeSymbol(userId, symbol);
    }
}
