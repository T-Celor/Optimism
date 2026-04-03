package com.optimism.indicators.quadrant.domain.model;

public record QuadrantPoint(
    String date,
    double deltaGrowth,
    double deltaInflation,
    double x,
    double y,
    String quadrant,
    String action,
    String eventName
) {
    public QuadrantPoint(String date, double deltaG, double deltaI, double x, double y, String quadrant, String action) {
        this(date, deltaG, deltaI, x, y, quadrant, action, null);
    }
}
