package com.optimism.threeyield.entity;

import java.util.List;

public record YieldResponse(
    String date,
    String action,
    String explanation,
    String color,
    List<YieldPoint> history
) {}