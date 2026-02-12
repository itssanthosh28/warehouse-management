package com.example.demo.model;

public class Product {
    private final String sku;
    private final double weight;
    private final String currentZone;
    private final String shelfLevel;

    public Product(String sku, double weight, String currentZone, String shelfLevel) {
        this.sku = sku;
        this.weight = weight;
        this.currentZone = currentZone;
        this.shelfLevel = shelfLevel;
    }

    public String getSku() {
        return sku;
    }

    public double getWeight() {
        return weight;
    }

    public String getCurrentZone() {
        return currentZone;
    }

    public String getShelfLevel() {
        return shelfLevel;
    }
}
