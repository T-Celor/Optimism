package com.optimism.indicators.quadrant.domain.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public record DataPoint(
    @JsonProperty("date") String date,
    @JsonProperty("deltaGrowth") double deltaGrowth,
    @JsonProperty("deltaInflation") double deltaInflation,
    @JsonProperty("x") double x,
    @JsonProperty("y") double y,
    @JsonProperty("quadrant") String quadrant,
    @JsonProperty("action") String action,
    @JsonProperty("eventName") String eventName
) {}
