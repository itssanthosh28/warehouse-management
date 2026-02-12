package com.example.demo.model;

public class Order {
    private final String orderId;
    private final String sku;
    private final String warehouseId;
    private final String orderDate;

    public Order(String orderId, String sku, String warehouseId, String orderDate) {
        this.orderId = orderId;
        this.sku = sku;
        this.warehouseId = warehouseId;
        this.orderDate = orderDate;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getSku() {
        return sku;
    }

    public String getWarehouseId() {
        return warehouseId;
    }

    public String getOrderDate() {
        return orderDate;
    }
}
