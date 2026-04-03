package com.optimism.yahoo.infrastructure.persistence;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.time.LocalDate;
import java.util.List;

@ApplicationScoped
public class SimulatedHistoricalDataRepository implements PanacheRepositoryBase<SimulatedHistoricalData, Long> {


    @Transactional // Ensure this method runs in a transaction
    public List<SimulatedHistoricalData> findByTickerAndDateRange(String ticker, LocalDate startDate, LocalDate endDate) {
        return list("ticker = ?1 and date >= ?2 and date <= ?3 order by date", ticker, startDate, endDate);
    }
    
    public boolean existsByTicker(String ticker) {
        return count("ticker", ticker) > 0;
    }
}
