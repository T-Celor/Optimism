package com.optimism.user.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "watchlist", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "symbol"}))
public class Watchlist extends PanacheEntity {

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    public User user;

    @Column(nullable = false)
    public String symbol;

    @Column(nullable = false)
    public LocalDateTime addedAt = LocalDateTime.now();

    public static List<Watchlist> findByUserId(Long userId) {
        return list("user.id", userId);
    }

    public static Watchlist findByUserAndSymbol(Long userId, String symbol) {
        return find("user.id = ?1 and symbol = ?2", userId, symbol).firstResult();
    }

    public static void addToWatchlist(Long userId, String symbol) {
        User user = User.findById(userId);
        if (user != null && findByUserAndSymbol(userId, symbol) == null) {
            Watchlist item = new Watchlist();
            item.user = user;
            item.symbol = symbol;
            item.persist();
        }
    }

    public static void removeFromWatchlist(Long userId, String symbol) {
        Watchlist item = findByUserAndSymbol(userId, symbol);
        if (item != null) {
            item.delete();
        }
    }
}
