package com.example.demo.model;

import java.util.List;

public class OptimizationResult {

    private double baselineDistance;
    private double optimizedDistance;
    private double improvementPercent;
    private int daysRequired;
    private List<ReallocationMove> reallocationPlan;
    private List<List<ReallocationMove>> dailyBatches;

    // ---- Getters & Setters ----

    public double getBaselineDistance() {
        return baselineDistance;
    }

    public void setBaselineDistance(double baselineDistance) {
        this.baselineDistance = baselineDistance;
    }

    public double getOptimizedDistance() {
        return optimizedDistance;
    }

    public void setOptimizedDistance(double optimizedDistance) {
        this.optimizedDistance = optimizedDistance;
    }

    public double getImprovementPercent() {
        return improvementPercent;
    }

    public void setImprovementPercent(double improvementPercent) {
        this.improvementPercent = improvementPercent;
    }

    public int getDaysRequired() {
        return daysRequired;
    }

    public void setDaysRequired(int daysRequired) {
        this.daysRequired = daysRequired;
    }

    public List<ReallocationMove> getReallocationPlan() {
        return reallocationPlan;
    }

    public void setReallocationPlan(List<ReallocationMove> reallocationPlan) {
        this.reallocationPlan = reallocationPlan;
    }

    public List<List<ReallocationMove>> getDailyBatches() {
        return dailyBatches;
    }

    public void setDailyBatches(List<List<ReallocationMove>> dailyBatches) {
        this.dailyBatches = dailyBatches;
    }
}
