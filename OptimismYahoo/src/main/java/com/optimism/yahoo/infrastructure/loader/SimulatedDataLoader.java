package com.optimism.yahoo.infrastructure.loader;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.optimism.fred.domain.port.EconomicDataGateway;
import com.optimism.yahoo.infrastructure.persistence.SimulatedHistoricalData;
import com.optimism.yahoo.infrastructure.persistence.SimulatedHistoricalDataRepository;
import io.quarkus.runtime.StartupEvent;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.TreeMap;

@ApplicationScoped
public class SimulatedDataLoader {

    private static final Logger LOG = LoggerFactory.getLogger(SimulatedDataLoader.class);
    private static final String WTI_SERIES = "DCOILWTICO";
    private static final String USOIL_TICKER = "USOILSIM";

    public record DataLoadedEvent() {}

    @Inject
    SimulatedHistoricalDataRepository repository;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    Event<DataLoadedEvent> dataLoadedEvent;

    @Inject
    EconomicDataGateway economicDataGateway;

    public void loadSimulatedDataStartup(@Observes StartupEvent ev) {
        LOG.info("SimulatedDataLoader - Starting data load on startup...");
        loadSimulatedData();
    }

    @Scheduled(cron = "0 0 1 * * ?")
    public void scheduledLoad() {
        LOG.info("SimulatedDataLoader - Starting scheduled data load...");
        loadSimulatedData();
    }

    public void loadSimulatedData() {
        try {
            loadWtiData();

            try (InputStream is = Thread.currentThread()
                    .getContextClassLoader()
                    .getResourceAsStream("assetSimulated.json")) {

                if (is == null) {
                    LOG.warn("SimulatedDataLoader - assetSimulated.json not found.");
                    return;
                }

                JsonNode root = objectMapper.readTree(is);
                JsonNode assetsArray = root.get("assets");

                if (assetsArray == null || !assetsArray.isArray()) {
                    LOG.error("SimulatedDataLoader - Invalid JSON: 'assets' missing or not an array.");
                    return;
                }

                for (JsonNode assetNode : assetsArray) {

                    JsonNode tickerNode = assetNode.get("ticker");
                    JsonNode historyArray = assetNode.get("history");

                    if (tickerNode == null || historyArray == null || !historyArray.isArray()) {
                        LOG.warn("SimulatedDataLoader - Invalid asset structure: {}", assetNode);
                        continue;
                    }

                    if (historyArray.size() < 2) {
                        LOG.warn("SimulatedDataLoader - History must contain [timestamps, values] for ticker: {}", tickerNode.asText());
                        continue;
                    }

                    String ticker = tickerNode.asText();
                    JsonNode timestamps = historyArray.get(0);
                    JsonNode values = historyArray.get(1);

                    if (!timestamps.isArray() || !values.isArray()) {
                        LOG.warn("SimulatedDataLoader - Invalid arrays for ticker: {}", ticker);
                        continue;
                    }

                    processAssetData(ticker, timestamps, values);
                }
            }

            LOG.info("SimulatedDataLoader - Initialization complete.");
            dataLoadedEvent.fire(new DataLoadedEvent());

        } catch (Exception e) {
            LOG.error("SimulatedDataLoader - Failed to load data", e);
            dataLoadedEvent.fire(new DataLoadedEvent());
        }
    }

    @Transactional
    public void processAssetData(String ticker, JsonNode timestamps, JsonNode values) {

        if (repository.existsByTicker(ticker)) {
            LOG.info("SimulatedDataLoader - {} already initialized.", ticker);
            return;
        }

        int size = Math.min(timestamps.size(), values.size());

        if (timestamps.size() != values.size()) {
            LOG.warn("SimulatedDataLoader - Mismatch for {}: timestamps={}, values={}",
                    ticker, timestamps.size(), values.size());
        }

        if (size == 0) return;

        LOG.info("SimulatedDataLoader - Loading {} ({} data points)...", ticker, size);

        // First point = 1.0
        long firstTs = timestamps.get(0).asLong();
        repository.persist(new SimulatedHistoricalData(
                ticker,
                Instant.ofEpochSecond(firstTs).atZone(ZoneId.of("UTC")).toLocalDate(),
                1.0f
        ));

        for (int j = 1; j < size; j++) {

            float prev = (float) values.get(j - 1).asDouble();
            float curr = (float) values.get(j).asDouble();

            if (prev == 0) continue;

            LocalDate date = Instant.ofEpochSecond(timestamps.get(j).asLong())
                    .atZone(ZoneId.of("UTC"))
                    .toLocalDate();

            repository.persist(new SimulatedHistoricalData(
                    ticker,
                    date,
                    curr / prev
            ));
        }
    }

    @Transactional
    public void loadWtiData() {

        if (repository.existsByTicker(USOIL_TICKER)) {
            LOG.info("SimulatedDataLoader - {} already initialized.", USOIL_TICKER);
            return;
        }

        LOG.info("SimulatedDataLoader - Fetching WTI data from FRED ({})...", WTI_SERIES);

        TreeMap<LocalDate, Double> wtiData = economicDataGateway.getSeriesData(WTI_SERIES);

        if (wtiData == null || wtiData.isEmpty()) {
            LOG.warn("SimulatedDataLoader - No WTI data received.");
            return;
        }

        LOG.info("SimulatedDataLoader - Loading {} ({} data points)...", USOIL_TICKER, wtiData.size());

        LocalDate firstDate = wtiData.firstKey();
        repository.persist(new SimulatedHistoricalData(USOIL_TICKER, firstDate, 1.0f));

        Double prevValue = wtiData.get(firstDate);

        for (Map.Entry<LocalDate, Double> entry : wtiData.tailMap(firstDate, false).entrySet()) {

            if (prevValue != null && prevValue != 0) {
                repository.persist(new SimulatedHistoricalData(
                        USOIL_TICKER,
                        entry.getKey(),
                        (float) (entry.getValue() / prevValue)
                ));
            }

            prevValue = entry.getValue();
        }
    }
}