package com.optimism.strategies.domain.strategy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

public class TrendTimedInvestmentStrategy implements InvestmentStrategy {

    private static final Logger LOG = LoggerFactory.getLogger(TrendTimedInvestmentStrategy.class);

    private static final int RSI_PERIOD = 14;
    private static final int SPY_MA_PERIOD = 200;
    private static final int PERFORMANCE_LOOKBACK_DAYS = 20; // Approx 1 month

    @Override
    public String getName() {
        return "Trend-Timed Strategy";
    }

    @Override
    public String getAction() {
        return "A one-ETF, trend-timed strategy using RSI and moving averages. It rotates among 3x tech (TQQQ/TECL), 3x S&P (UPRO), short tech (SQQQ), Treasuries (TLT) or volatility (UVXY). Tech vs KMLM decides risk-on vs defensive in each market regime.";
    }

    @Override
    public String getExplanation() {
        return "Owns one ETF at a time: mainly 3x tech (TQQQ/TECL), sometimes 3x S&P (UPRO), short tech (SQQQ), long Treasuries (TLT) or volatility (UVXY). RSI (0–100) = short-term “hot/cold.” Moving average = average of past prices. If the S&P 500 is above its 200-day avg: buy UVXY if it’s red-hot; else hold TQQQ if tech beats KMLM, or SQQQ if KMLM is stronger. If below: buy oversold bounces (TECL/UPRO); otherwise choose SQQQ or TLT (leaning to SQQQ when KMLM > tech). KMLM tracks trend-following across non-stock markets and acts as a risk-off compass.";
    }

    @Override
    public Set<String> getRequiredAssetTickers() {
        Set<String> tickers = new HashSet<>();
        tickers.add("TQQQ");
        tickers.add("TECL");
        tickers.add("UPRO");
        tickers.add("SQQQ");
        tickers.add("TLT");
        tickers.add("UVXY");
        tickers.add("SPY"); // For 200-day MA
        tickers.add("KMLM"); // For risk-on/off
        return tickers;
    }

    @Override
    public Set<String> getTradableAssets() {
        Set<String> tradable = new HashSet<>();
        tradable.add("TQQQ");
        tradable.add("TECL");
        tradable.add("UPRO");
        tradable.add("SQQQ");
        tradable.add("TLT");
        tradable.add("UVXY");
        return tradable;
    }

    @Override
    public String getBenchmarkTicker() {
        return "SPY";
    }

    @Override
    public Map<String, Double> getDailyAllocations(LocalDate date, Map<String, Float> currentPrices, Map<String, TreeMap<LocalDate, Float>> historicalPrices) {
        Map<String, Double> allocations = new HashMap<>();
        String allocatedTicker = null;

        LOG.debug("TrendTimedInvestmentStrategy - Calculating allocations for date: {}", date);

        // Ensure we have enough data for calculations
        if (!hasEnoughData(date, historicalPrices)) {
            LOG.warn("TrendTimedInvestmentStrategy - Insufficient data for date {}. Allocating to CASH.", date);
            allocations.put("CASH", 1.0);
            return allocations;
        }

        // 1. Calculate SPY 200-day SMA
        Double spySMA200 = calculateSMA("SPY", date, SPY_MA_PERIOD, historicalPrices);
        Float spyCurrentPrice = currentPrices.get("SPY");

        if (spySMA200 == null || spyCurrentPrice == null) {
            LOG.warn("TrendTimedInvestmentStrategy - SPY SMA200 or current price is null for date {}. Allocating to CASH.", date);
            allocations.put("CASH", 1.0);
            return allocations;
        }

        boolean spyAboveMA = (spyCurrentPrice > spySMA200);
        LOG.debug("TrendTimedInvestmentStrategy - Date: {}, SPY Current: {}, SPY SMA200: {}, SPY Above MA: {}", date, spyCurrentPrice, spySMA200, spyAboveMA);

        // 2. Calculate RSIs
        Double uvxyRSI = calculateRSI("UVXY", date, RSI_PERIOD, historicalPrices);
        Double teclRSI = calculateRSI("TECL", date, RSI_PERIOD, historicalPrices);
        Double uproRSI = calculateRSI("UPRO", date, RSI_PERIOD, historicalPrices);
        LOG.debug("TrendTimedInvestmentStrategy - Date: {}, UVXY RSI: {}, TECL RSI: {}, UPRO RSI: {}", date, uvxyRSI, teclRSI, uproRSI);


        // 3. Calculate performance for Tech vs KMLM
        Double tqqqPerformance = getReturn("TQQQ", date.minusDays(PERFORMANCE_LOOKBACK_DAYS), date, historicalPrices);
        Double kmlmPerformance = getReturn("KMLM", date.minusDays(PERFORMANCE_LOOKBACK_DAYS), date, historicalPrices);

        if (tqqqPerformance == null || kmlmPerformance == null) {
            LOG.warn("TrendTimedInvestmentStrategy - TQQQ or KMLM performance is null for date {}. Allocating to CASH.", date);
            allocations.put("CASH", 1.0);
            return allocations;
        }

        boolean techBeatsKMLM = (tqqqPerformance > kmlmPerformance);
        boolean kmlmStronger = (kmlmPerformance > tqqqPerformance);
        LOG.debug("TrendTimedInvestmentStrategy - Date: {}, TQQQ Perf: {}, KMLM Perf: {}, Tech Beats KMLM: {}, KMLM Stronger: {}", date, tqqqPerformance, kmlmPerformance, techBeatsKMLM, kmlmStronger);


        if (spyAboveMA) {
            // If the S&P 500 is above its 200-day avg:
            // buy UVXY if it’s red-hot (RSI > 70, for example);
            if (uvxyRSI != null && uvxyRSI > 70) { // "red-hot" threshold
                allocatedTicker = "UVXY";
                LOG.debug("TrendTimedInvestmentStrategy - Date: {}, Condition: SPY Above MA & UVXY Red-Hot. Allocating: UVXY", date);
            }
            // else hold TQQQ if tech beats KMLM,
            else if (techBeatsKMLM) {
                allocatedTicker = "TQQQ";
                LOG.debug("TrendTimedInvestmentStrategy - Date: {}, Condition: SPY Above MA & Tech Beats KMLM. Allocating: TQQQ", date);
            }
            // or SQQQ if KMLM is stronger.
            else if (kmlmStronger) {
                allocatedTicker = "SQQQ";
                LOG.debug("TrendTimedInvestmentStrategy - Date: {}, Condition: SPY Above MA & KMLM Stronger. Allocating: SQQQ", date);
            } else {
                // Default if none of the above conditions met in risk-on
                allocatedTicker = "TQQQ"; // Lean towards growth
                LOG.debug("TrendTimedInvestmentStrategy - Date: {}, Condition: SPY Above MA & no specific signal. Defaulting to TQQQ", date);
            }
        } else {
            // If below (S&P 500 below 200-day avg):
            // buy oversold bounces (TECL/UPRO) (RSI < 30, for example);
            if (teclRSI != null && teclRSI < 30) { // "oversold" threshold
                allocatedTicker = "TECL";
                LOG.debug("TrendTimedInvestmentStrategy - Date: {}, Condition: SPY Below MA & TECL Oversold. Allocating: TECL", date);
            } else if (uproRSI != null && uproRSI < 30) { // "oversold" threshold
                allocatedTicker = "UPRO";
                LOG.debug("TrendTimedInvestmentStrategy - Date: {}, Condition: SPY Below MA & UPRO Oversold. Allocating: UPRO", date);
            }
            // otherwise choose SQQQ or TLT (leaning to SQQQ when KMLM > tech).
            else if (kmlmStronger) {
                allocatedTicker = "SQQQ";
                LOG.debug("TrendTimedInvestmentStrategy - Date: {}, Condition: SPY Below MA & KMLM Stronger. Allocating: SQQQ", date);
            } else {
                allocatedTicker = "TLT"; // Default defensive
                LOG.debug("TrendTimedInvestmentStrategy - Date: {}, Condition: SPY Below MA & no specific signal. Defaulting to TLT", date);
            }
        }

        if (allocatedTicker != null) {
            allocations.put(allocatedTicker, 1.0);
            LOG.debug("TrendTimedInvestmentStrategy - Date: {}, Final Allocation: {}", date, allocatedTicker);
        } else {
            allocations.put("CASH", 1.0); // Fallback to cash
            LOG.warn("TrendTimedInvestmentStrategy - Date: {}, No ticker allocated. Defaulting to CASH.", date);
        }

        return allocations;
    }

    public boolean hasEnoughData(LocalDate date, Map<String, TreeMap<LocalDate, Float>> historicalPrices) {
        // Check if SPY has enough data for 200-day MA
        TreeMap<LocalDate, Float> spyHistory = historicalPrices.get("SPY");
        if (spyHistory == null) {
            LOG.trace("hasEnoughData - SPY history is null for date {}", date);
            return false;
        }
        // Need 200 data points *before or on* the current date for SMA
        LocalDate date200DaysAgo = date.minusDays(SPY_MA_PERIOD + 30); // Add buffer for non-trading days
        if (spyHistory.headMap(date.plusDays(1)).size() < SPY_MA_PERIOD) {
            LOG.trace("hasEnoughData - SPY history size {} < {} for date {}", spyHistory.headMap(date.plusDays(1)).size(), SPY_MA_PERIOD, date);
            return false;
        }

        // Check if other assets have enough data for RSI and performance lookback
        Set<String> assetsForRSIAndPerformance = new HashSet<>(Arrays.asList("UVXY", "TECL", "UPRO", "TQQQ", "KMLM"));
        for (String ticker : assetsForRSIAndPerformance) {
            TreeMap<LocalDate, Float> history = historicalPrices.get(ticker);
            if (history == null) {
                LOG.trace("hasEnoughData - History for {} is null for date {}", ticker, date);
                return false;
            }
            // Need enough data for RSI (14 periods) and performance (20 days)
            int requiredDataPoints = Math.max(RSI_PERIOD + 5, PERFORMANCE_LOOKBACK_DAYS + 5); // Add buffer
            if (history.headMap(date.plusDays(1)).size() < requiredDataPoints) {
                LOG.trace("hasEnoughData - History for {} size {} < {} for date {}", ticker, history.headMap(date.plusDays(1)).size(), requiredDataPoints, date);
                return false;
            }
            // Ensure the date exists in the historical data for the ticker
            LocalDate actualDate = history.floorKey(date);
            if (actualDate == null) {
                LOG.trace("hasEnoughData - No actual date found for {} on or before {}", ticker, date);
                return false;
            }
        }
        LOG.trace("hasEnoughData - All data checks passed for date {}", date);
        return true;
    }

    private Double calculateSMA(String ticker, LocalDate date, int period, Map<String, TreeMap<LocalDate, Float>> historicalPrices) {
        TreeMap<LocalDate, Float> history = historicalPrices.get(ticker);
        if (history == null) {
            LOG.warn("calculateSMA - History for {} is null for date {}", ticker, date);
            return null;
        }

        // Get prices up to and including the current date
        List<Map.Entry<LocalDate, Float>> entries = history.headMap(date.plusDays(1)).entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .collect(Collectors.toList());

        if (entries.size() < period) {
            LOG.warn("calculateSMA - Not enough data for {} SMA for date {}. Required: {}, Available: {}", ticker, date, period, entries.size());
            return null;
        }

        double sum = 0;
        for (int i = entries.size() - period; i < entries.size(); i++) {
            sum += entries.get(i).getValue();
        }
        LOG.debug("calculateSMA - Ticker: {}, Date: {}, SMA: {}", ticker, date, sum / period);
        return sum / period;
    }

    private Double calculateRSI(String ticker, LocalDate date, int period, Map<String, TreeMap<LocalDate, Float>> historicalPrices) {
        TreeMap<LocalDate, Float> history = historicalPrices.get(ticker);
        if (history == null) {
            LOG.warn("calculateRSI - History for {} is null for date {}", ticker, date);
            return null;
        }

        List<Map.Entry<LocalDate, Float>> entries = history.headMap(date.plusDays(1)).entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .collect(Collectors.toList());

        // Need at least period + 1 data points to calculate initial gains/losses
        if (entries.size() <= period) {
            LOG.warn("calculateRSI - Not enough data for {} RSI for date {}. Required: {}, Available: {}", ticker, date, period + 1, entries.size());
            return null;
        }

        double avgGain = 0;
        double avgLoss = 0;

        // Calculate initial average gain and loss over the first 'period' changes
        // We need 'period + 1' prices to get 'period' changes
        for (int i = entries.size() - period; i < entries.size(); i++) {
            float change = entries.get(i).getValue() - entries.get(i - 1).getValue();
            if (change > 0) {
                avgGain += change;
            } else {
                avgLoss += Math.abs(change);
            }
        }
        avgGain /= period;
        avgLoss /= period;

        // The RSI calculation typically uses a smoothing factor.
        // The provided code calculates the "smoothed" average gain/loss over the last 'period'
        // using the current day's change. This is a common way to implement RSI.
        // The loop below seems to be an attempt to smooth, but it's iterating over the same 'period'
        // again. Let's simplify to the standard RSI calculation.

        // Standard RSI calculation uses the last 'period' changes to get the initial RS,
        // then subsequent RS values are smoothed. For a single point calculation,
        // we just need the average gain/loss over the 'period' leading up to the date.

        // The previous loop already calculated the average gain/loss for the last 'period'
        // of changes. This is sufficient for a single RSI value at 'date'.

        if (avgLoss == 0) {
            LOG.debug("calculateRSI - Ticker: {}, Date: {}, RSI: 100 (no losses)", ticker, date);
            return 100.0; // No losses, RSI is 100
        }
        if (avgGain == 0) {
            LOG.debug("calculateRSI - Ticker: {}, Date: {}, RSI: 0 (no gains)", ticker, date);
            return 0.0; // No gains, RSI is 0
        }

        double rs = avgGain / avgLoss;
        double rsi = 100 - (100 / (1 + rs));
        LOG.debug("calculateRSI - Ticker: {}, Date: {}, RSI: {}", ticker, date, rsi);
        return rsi;
    }

    private Double getReturn(String ticker, LocalDate startDate, LocalDate endDate, Map<String, TreeMap<LocalDate, Float>> historicalPrices) {
        TreeMap<LocalDate, Float> history = historicalPrices.get(ticker);
        if (history == null) {
            LOG.warn("getReturn - History for {} is null for date range {} to {}", ticker, startDate, endDate);
            return null;
        }

        // Find the closest available price for startDate and endDate
        LocalDate actualStartDate = history.floorKey(startDate);
        LocalDate actualEndDate = history.floorKey(endDate);

        if (actualStartDate == null || actualEndDate == null || actualStartDate.isAfter(actualEndDate)) {
            LOG.warn("getReturn - Invalid date range or missing data for {} from {} to {}. Actual start: {}, Actual end: {}", ticker, startDate, endDate, actualStartDate, actualEndDate);
            return null;
        }

        Float startPrice = history.get(actualStartDate);
        Float endPrice = history.get(actualEndDate);

        if (startPrice == null || endPrice == null || startPrice == 0) {
            LOG.warn("getReturn - Missing start/end price or start price is zero for {} from {} to {}. Start Price: {}, End Price: {}", ticker, actualStartDate, actualEndDate, startPrice, endPrice);
            return null;
        }

        double ret = (double) (endPrice - startPrice) / startPrice;
        LOG.debug("getReturn - Ticker: {}, Start Date: {}, End Date: {}, Return: {}", ticker, actualStartDate, actualEndDate, ret);
        return ret;
    }

    @Override
    public String getTickerDisplayName(String ticker) {
        return ticker; // Default to ticker symbol
    }

    @Override
    public String getTickerColor(String ticker) {
        switch (ticker) {
            case "TQQQ":
                return "#FFD700"; // Gold
            case "TECL":
                return "#FFA500"; // Orange
            case "UPRO":
                return "#8A2BE2"; // BlueViolet
            case "SQQQ":
                return "#DC143C"; // Crimson
            case "TLT":
                return "#00BFFF"; // DeepSkyBlue
            case "UVXY":
                return "#FF00FF"; // Magenta
            case "SPY":
                return "#A9A9A9"; // DarkGray
            case "KMLM":
                return "#228B22"; // ForestGreen
            default:
                return "#CCCCCC"; // LightGray
        }
    }
}
