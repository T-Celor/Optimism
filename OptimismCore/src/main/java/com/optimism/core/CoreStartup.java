package com.optimism.core;

import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.jboss.logging.Logger;

/**
 * EMPTY STARTUP CLASS - DOES ABSOLUTELY NOTHING
 * 
 * Its ONLY purpose is to tell Quarkus:
 *   "OptimismCore is the real application, not a library"
 * 
 * This makes quarkus:dev stop skipping the module and
 * automatically loads ALL REST resources from your extension modules
 * (OptimismThreeYield, OptimismQuadrant, OptimismScreener, etc.).
 * 
 * It runs once at application startup and then disappears.
 */
@ApplicationScoped
public class CoreStartup {

    private static final Logger LOG = Logger.getLogger(CoreStartup.class);

    /**
     * This method fires automatically when Quarkus starts.
     * You can leave it empty or keep the log line — it changes nothing.
     */
    void onStart(@Observes StartupEvent event) {
        LOG.info("✅ OptimismCore started - all REST endpoints from extensions are now active");
    }
}