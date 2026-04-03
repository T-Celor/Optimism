package com.optimism.indicators.threeyield.domain.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record ThreeYieldResponse(
    @JsonProperty("history") List<ThreeYieldPoint> history,
    @JsonProperty("current") ThreeYieldPoint current,
    @JsonProperty("message") String message
) {}
