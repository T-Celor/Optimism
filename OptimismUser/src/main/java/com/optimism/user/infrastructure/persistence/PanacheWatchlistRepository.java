package com.optimism.user.infrastructure.persistence;

import com.optimism.user.domain.port.WatchlistRepository;
import com.optimism.user.entity.User;
import com.optimism.user.entity.Watchlist;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.stream.Collectors;

@ApplicationScoped
public class PanacheWatchlistRepository implements WatchlistRepository {

    @Override
    public List<String> findSymbolsByUserId(Long userId) {
        return Watchlist.findByUserId(userId).stream()
            .map(w -> w.symbol)
            .collect(Collectors.toList());
    }

    @Override
    public void addSymbol(Long userId, String symbol) {
        User user = User.findById(userId);
        if (user != null && Watchlist.findByUserAndSymbol(userId, symbol) == null) {
            Watchlist item = new Watchlist();
            item.user = user;
            item.symbol = symbol;
            item.persist();
        }
    }

    @Override
    public void removeSymbol(Long userId, String symbol) {
        Watchlist item = Watchlist.findByUserAndSymbol(userId, symbol);
        if (item != null) {
            item.delete();
        }
    }
}
