package com.optimism.yahoo.infrastructure.persistence;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;

@Entity
@Table(name = "simulated_historical_data", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"ticker", "date"})
})
public class SimulatedHistoricalData extends PanacheEntity {
    public String ticker;
    public LocalDate date;
    public Float dailyPerformanceChange;

    public SimulatedHistoricalData() {}

    public SimulatedHistoricalData(String ticker, LocalDate date, Float dailyPerformanceChange) {
        this.ticker = ticker;
        this.date = date;
        this.dailyPerformanceChange = dailyPerformanceChange;
    }

    public LocalDate getDate() { return date; }
    public Float getDailyPerformanceChange() { return dailyPerformanceChange; }
    public String getTicker() { return ticker; }
}
