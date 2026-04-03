package com.optimism.indicators.threeyield.domain.model;

public record ThreeYieldPoint(
    String date,
    double inflationExpectation,
    double realYield,
    double yieldCurve,
    String signal,
    String action
) {}
