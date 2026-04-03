package com.optimism.quadrant.entity;

import com.fasterxml.jackson.annotation.JsonProperty;

public record DataPoint(
    @JsonProperty("date") String date,
    @JsonProperty("growthYoY") double growthYoY,
    @JsonProperty("inflationYoY") double inflationYoY,
    @JsonProperty("quadrant") String quadrant,
    @JsonProperty("action") String action
) {}