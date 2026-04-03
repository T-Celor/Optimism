package com.optimism.strategies.domain.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MacroRegimePoint(
    @JsonProperty("date") String date,
    @JsonProperty("regime") String regime,
    @JsonProperty("targetAsset") String targetAsset,
    @JsonProperty("positionSize") double positionSize,
    @JsonProperty("spyPrice") double spyPrice,
    @JsonProperty("gldPrice") double gldPrice,
    @JsonProperty("oilPrice") double oilPrice,
    @JsonProperty("vixValue") double vixValue,
    @JsonProperty("r1") double r1,
    @JsonProperty("zR1") double zR1,
    @JsonProperty("momSpy") double momSpy,
    @JsonProperty("momGld") double momGld,
    @JsonProperty("momOil") double momOil,
    @JsonProperty("volSpy") double volSpy,
    @JsonProperty("score") int score
) {}
