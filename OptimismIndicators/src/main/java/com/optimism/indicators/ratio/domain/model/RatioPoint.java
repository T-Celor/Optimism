package com.optimism.indicators.ratio.domain.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public record RatioPoint(
    @JsonProperty("date") String date,
    @JsonProperty("ratioValue") double ratioValue,
    @JsonProperty("average7") double average7,
    @JsonProperty("change") double change,
    @JsonProperty("description") String description
) {}
