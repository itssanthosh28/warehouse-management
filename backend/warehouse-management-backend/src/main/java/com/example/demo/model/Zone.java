package com.example.demo.model;

public class Zone {

    private final String warehouseId;
    private final String zoneId;
    private final double x;
    private final double y;
    private final String shelfType;
    private final int capacity;

    public Zone(String warehouseId, String zoneId, double x, double y, int capacity) {
        this(warehouseId, zoneId, x, y, null, capacity);
    }

    public Zone(String warehouseId, String zoneId, double x, double y, String shelfType, int capacity) {
        this.warehouseId = warehouseId;
        this.zoneId = zoneId;
        this.x = x;
        this.y = y;
        this.shelfType = shelfType;
        this.capacity = capacity;
    }

    public String getWarehouseId() {
        return warehouseId;
    }

    public String getZoneId() {
        return zoneId;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public String getShelfType() {
        return shelfType;
    }

    public int getCapacity() {
        return capacity;
    }
}
