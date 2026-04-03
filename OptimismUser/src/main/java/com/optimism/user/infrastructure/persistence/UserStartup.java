package com.optimism.user.infrastructure.persistence;

import com.optimism.user.entity.User;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.transaction.Transactional;
import org.jboss.logging.Logger;

@ApplicationScoped
public class UserStartup {

    private static final Logger LOG = Logger.getLogger(UserStartup.class);

    @Transactional
    void onStart(@Observes StartupEvent event) {
        if (User.findByUsername("test") == null) {
            LOG.info("Creating default test user...");
            User.add("test", "12test3!");
        } else {
            LOG.info("Test user already exists.");
        }
    }
}
