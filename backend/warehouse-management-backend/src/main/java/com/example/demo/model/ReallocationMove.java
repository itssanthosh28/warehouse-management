package com.example.demo.model;

public class ReallocationMove {
    private final String sku;
    private final String fromZone;
    private final String toZone;
    private final double distanceSaved;
    private final double priorityScore;

    public ReallocationMove(String sku, String fromZone, String toZone, double distanceSaved, double priorityScore) {
        this.sku = sku;
        this.fromZone = fromZone;
        this.toZone = toZone;
        this.distanceSaved = distanceSaved;
        this.priorityScore = priorityScore;
    }

    public String getSku() {
        return sku;
    }

    public String getFromZone() {
        return fromZone;
    }

    public String getToZone() {
        return toZone;
    }

    public double getDistanceSaved() {
        return distanceSaved;
    }

    public double getPriorityScore() {
        return priorityScore;
    }
}
