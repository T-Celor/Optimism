package com.optimism.core.repository;

import com.optimism.core.entity.OptimizationResult;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public interface OptimizationResultRepository extends PanacheRepository<OptimizationResult> {
    // custom queries can be added here
}
