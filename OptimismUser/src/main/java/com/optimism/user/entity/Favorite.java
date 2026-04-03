package com.optimism.user.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "favorites", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "symbol"}))
public class Favorite extends PanacheEntity {

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    public User user;

    @Column(nullable = false)
    public String symbol;

    @Column(nullable = false)
    public LocalDateTime addedAt = LocalDateTime.now();

    public static List<Favorite> findByUserId(Long userId) {
        return list("user.id", userId);
    }

    public static Favorite findByUserAndSymbol(Long userId, String symbol) {
        return find("user.id = ?1 and symbol = ?2", userId, symbol).firstResult();
    }

    public static void addFavorite(Long userId, String symbol) {
        User user = User.findById(userId);
        if (user != null && findByUserAndSymbol(userId, symbol) == null) {
            Favorite fav = new Favorite();
            fav.user = user;
            fav.symbol = symbol;
            fav.persist();
        }
    }

    public static void removeFavorite(Long userId, String symbol) {
        Favorite fav = findByUserAndSymbol(userId, symbol);
        if (fav != null) {
            fav.delete();
        }
    }
}
