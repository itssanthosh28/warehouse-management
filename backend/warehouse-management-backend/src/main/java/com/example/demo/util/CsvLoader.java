package com.example.demo.util;

import com.example.demo.model.Product;
import com.example.demo.model.Zone;
import org.springframework.core.io.ClassPathResource;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CsvLoader {

    public static Map<String, Product> loadProducts() {
        ClassPathResource resource = new ClassPathResource("data/products.csv");
        Map<String, Product> productMap = new HashMap<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream()))) {
            String line = reader.readLine();
            int lineNumber = 1;
            if (line == null) {
                return productMap;
            }

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String[] parts = line.split(",");
                if (parts.length < 4) {
                    throw new IllegalStateException("Malformed products.csv at line " + lineNumber);
                }

                String sku = parts[0].trim();
                double weight = Double.parseDouble(parts[1].trim());
                String currentZone = normalizeZoneId(parts[2].trim());
                if ("A01".equalsIgnoreCase(currentZone)) {
                    continue;
                }
                String shelfLevel = parts[3].trim();

                productMap.put(sku, new Product(sku, weight, currentZone, shelfLevel));
            }
        } catch (IOException | NumberFormatException e) {
            throw new IllegalStateException("Failed to load products.csv", e);
        }

        return productMap;
    }

    public static Map<String, Zone> loadZones() {
        ClassPathResource resource = new ClassPathResource("data/warehouse_layout.csv");
        Map<String, Zone> zoneMap = new HashMap<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream()))) {
            String line = reader.readLine();
            int lineNumber = 1;
            if (line == null) {
                return zoneMap;
            }

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String[] parts = line.split(",");
                if (parts.length < 6) {
                    throw new IllegalStateException("Malformed warehouse_layout.csv at line " + lineNumber);
                }

                String warehouseId = parts[0].trim();
                String zoneId = normalizeZoneId(parts[1].trim());
                double x = Double.parseDouble(parts[2].trim());
                double y = Double.parseDouble(parts[3].trim());
                String shelfType = parts[4].trim();
                int capacity = Integer.parseInt(parts[5].trim());

                zoneMap.put(zoneId, new Zone(warehouseId, zoneId, x, y, shelfType, capacity));
            }
        } catch (IOException | NumberFormatException e) {
            throw new IllegalStateException("Failed to load warehouse_layout.csv", e);
        }

        return zoneMap;
    }

    public static Map<String, List<String>> loadOrders() {
        ClassPathResource resource = new ClassPathResource("data/orders.csv");
        Map<String, List<String>> orders = new HashMap<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream()))) {
            String line = reader.readLine();
            int lineNumber = 1;
            if (line == null) {
                return orders;
            }

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String[] parts = line.split(",");
                if (parts.length < 4) {
                    throw new IllegalStateException("Malformed orders.csv at line " + lineNumber);
                }

                String orderId = parts[0].trim();
                String sku = parts[1].trim();

                orders.computeIfAbsent(orderId, key -> new ArrayList<>()).add(sku);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load orders.csv", e);
        }

        return orders;
    }

    public static List<OrderLine> loadOrderLines() {
        ClassPathResource resource = new ClassPathResource("data/orders.csv");
        List<OrderLine> lines = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream()))) {
            String line = reader.readLine();
            int lineNumber = 1;
            if (line == null) {
                return lines;
            }

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String[] parts = line.split(",");
                if (parts.length < 4) {
                    throw new IllegalStateException("Malformed orders.csv at line " + lineNumber);
                }

                String orderId = parts[0].trim();
                String sku = parts[1].trim();
                String warehouseId = parts[2].trim();
                LocalDate orderDate = LocalDate.parse(parts[3].trim());

                lines.add(new OrderLine(orderId, sku, warehouseId, orderDate));
            }
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Failed to load orders.csv", e);
        }

        return lines;
    }

    public static class OrderLine {
        private final String orderId;
        private final String sku;
        private final String warehouseId;
        private final LocalDate orderDate;

        public OrderLine(String orderId, String sku, String warehouseId, LocalDate orderDate) {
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

        public LocalDate getOrderDate() {
            return orderDate;
        }
    }

    private static String normalizeZoneId(String zoneId) {
        if (zoneId == null) {
            return null;
        }
        String trimmed = zoneId.trim();
        if (trimmed.length() == 2 && trimmed.startsWith("A")) {
            return "A0" + trimmed.substring(1);
        }
        return trimmed;
    }
}
