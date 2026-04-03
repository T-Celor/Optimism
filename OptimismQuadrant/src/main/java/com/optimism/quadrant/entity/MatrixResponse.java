package com.optimism.quadrant.entity;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record MatrixResponse(
    @JsonProperty("history") List<DataPoint> history,
    @JsonProperty("current") DataPoint current,
    @JsonProperty("message") String message
) {}