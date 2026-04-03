package com.optimism.threeyield.entity;

import java.util.Map;

public record YieldPoint(
        String date,
        Map<String, Double> values  // key = series ID, value = yield value
) {}