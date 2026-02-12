package com.example.demo.ga;

import com.example.demo.model.Product;
import com.example.demo.model.Zone;
import com.example.demo.util.CsvLoader;
import com.example.demo.util.DistanceUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.time.LocalDate;

public class FitnessEvaluator {

    private static final double CO_LOCATED_DISTANCE = 20.0;
    private static final double HOT_PAIR_MULTIPLIER = 2.0;
    private static final double DISTANCE_WEIGHT = 0.45;
    private static final double CONSTRAINT_WEIGHT = 0.25;
    private static final double AFFINITY_WEIGHT = 0.30;
    private static final double HEAVY_WEIGHT_THRESHOLD = 15.0;
    private static final double MEDIUM_WEIGHT_THRESHOLD = 5.0;
    private static final int AFFINITY_WINDOW_DAYS = 180;
    private static final int MIN_PAIR_COUNT = 2;

    private static AffinityData affinityData;

    public double evaluate(Chromosome chromosome,
                           Map<String, Product> productMap) {

        AffinityData data = getAffinityData();
        Map<String, Zone> zoneMap = data.zoneMap;
        Zone packingStation = zoneMap.get("A01");
        if (packingStation == null) {
            return 0.0;
        }

        Map<String, String> geneMap = chromosome.getGeneMap();
        Map<String, Integer> zoneCounts = new HashMap<>();
        double totalDistance = 0.0;
        double constraintPenalty = 0.0;

        for (Map.Entry<String, Product> entry : productMap.entrySet()) {
            String sku = entry.getKey();
            Product product = entry.getValue();
            String zoneId = geneMap.get(sku);
            Zone zone = zoneMap.get(zoneId);

            if (zone == null) {
                constraintPenalty += 2.0;
                continue;
            }

            totalDistance += DistanceUtils.distance(packingStation, zone);
            zoneCounts.put(zoneId, zoneCounts.getOrDefault(zoneId, 0) + 1);

            String shelfType = zone.getShelfType();
            if (product.getWeight() > HEAVY_WEIGHT_THRESHOLD) {
                if (!"LOW".equalsIgnoreCase(shelfType)) {
                    constraintPenalty += 1.0;
                }
            } else if (product.getWeight() >= MEDIUM_WEIGHT_THRESHOLD) {
                if ("HIGH".equalsIgnoreCase(shelfType)) {
                    constraintPenalty += 1.0;
                }
            }
        }

        for (Map.Entry<String, Integer> entry : zoneCounts.entrySet()) {
            Zone zone = zoneMap.get(entry.getKey());
            if (zone == null) {
                continue;
            }
            int overflow = entry.getValue() - zone.getCapacity();
            if (overflow > 0) {
                constraintPenalty += overflow * 0.5;
            }
        }

        if (!zoneCounts.isEmpty()) {
            double mean = 0.0;
            for (int count : zoneCounts.values()) {
                mean += count;
            }
            mean /= zoneCounts.size();

            double variance = 0.0;
            for (int count : zoneCounts.values()) {
                double diff = count - mean;
                variance += diff * diff;
            }
            variance /= zoneCounts.size();
            constraintPenalty += variance * 0.01;
        }

        double affinityScore = 0.0;
        if (data.totalAffinityWeight > 0.0) {
            double affinitySum = 0.0;
            for (Map.Entry<String, Integer> entry : data.pairCounts.entrySet()) {
                String key = entry.getKey();
                int sep = key.indexOf('|');
                String skuA = key.substring(0, sep);
                String skuB = key.substring(sep + 1);
                String zoneIdA = geneMap.get(skuA);
                String zoneIdB = geneMap.get(skuB);
                Zone zoneA = zoneMap.get(zoneIdA);
                Zone zoneB = zoneMap.get(zoneIdB);
                if (zoneA == null || zoneB == null) {
                    continue;
                }

                if (DistanceUtils.distance(zoneA, zoneB) <= CO_LOCATED_DISTANCE) {
                    double weight = entry.getValue();
                    if (data.hotSkus.contains(skuA) && data.hotSkus.contains(skuB)) {
                        weight *= HOT_PAIR_MULTIPLIER;
                    }
                    affinitySum += weight;
                }
            }
            affinityScore = affinitySum / data.totalAffinityWeight;
        }

        double distanceScore = 1.0 / (1.0 + totalDistance);
        double constraintScore = 1.0 / (1.0 + constraintPenalty);

        return (DISTANCE_WEIGHT * distanceScore)
                + (CONSTRAINT_WEIGHT * constraintScore)
                + (AFFINITY_WEIGHT * affinityScore);
    }

    private static synchronized AffinityData getAffinityData() {
        if (affinityData == null) {
            affinityData = buildAffinityData();
        }
        return affinityData;
    }

    private static AffinityData buildAffinityData() {
        Map<String, Zone> zoneMap = CsvLoader.loadZones();
        List<CsvLoader.OrderLine> orderLines = CsvLoader.loadOrderLines();

        if (orderLines.isEmpty()) {
            return new AffinityData(zoneMap, Collections.emptyMap(), Collections.emptySet(), 0.0);
        }

        LocalDate maxDate = orderLines.get(0).getOrderDate();
        for (CsvLoader.OrderLine line : orderLines) {
            if (line.getOrderDate().isAfter(maxDate)) {
                maxDate = line.getOrderDate();
            }
        }
        LocalDate cutoffDate = maxDate.minusDays(AFFINITY_WINDOW_DAYS);
        Map<String, List<String>> orders = new HashMap<>();
        for (CsvLoader.OrderLine line : orderLines) {
            if (line.getOrderDate().isBefore(cutoffDate)) {
                continue;
            }
            orders.computeIfAbsent(line.getOrderId(), key -> new ArrayList<>()).add(line.getSku());
        }

        Map<String, Integer> skuCounts = new HashMap<>();
        Map<String, Integer> pairCounts = new HashMap<>();

        for (List<String> orderSkus : orders.values()) {
            Set<String> uniqueSkus = new HashSet<>(orderSkus);
            List<String> skuList = new ArrayList<>(uniqueSkus);

            for (String sku : skuList) {
                skuCounts.put(sku, skuCounts.getOrDefault(sku, 0) + 1);
            }

            for (int i = 0; i < skuList.size(); i++) {
                for (int j = i + 1; j < skuList.size(); j++) {
                    String skuA = skuList.get(i);
                    String skuB = skuList.get(j);
                    String key = pairKey(skuA, skuB);
                    pairCounts.put(key, pairCounts.getOrDefault(key, 0) + 1);
                }
            }
        }

        List<Map.Entry<String, Integer>> rankedSkus = new ArrayList<>(skuCounts.entrySet());
        rankedSkus.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        int hotCount = Math.max(1, (int) Math.ceil(rankedSkus.size() * 0.2));
        Set<String> hotSkus = new HashSet<>();
        for (int i = 0; i < Math.min(hotCount, rankedSkus.size()); i++) {
            hotSkus.add(rankedSkus.get(i).getKey());
        }

        Map<String, Integer> filteredPairs = new HashMap<>();
        double totalAffinityWeight = 0.0;
        for (Map.Entry<String, Integer> entry : pairCounts.entrySet()) {
            if (entry.getValue() >= MIN_PAIR_COUNT) {
                filteredPairs.put(entry.getKey(), entry.getValue());
                totalAffinityWeight += entry.getValue();
            }
        }

        return new AffinityData(zoneMap, filteredPairs, hotSkus, totalAffinityWeight);
    }

    private static String pairKey(String skuA, String skuB) {
        if (skuA.compareTo(skuB) <= 0) {
            return skuA + "|" + skuB;
        }
        return skuB + "|" + skuA;
    }

    private static class AffinityData {
        private final Map<String, Zone> zoneMap;
        private final Map<String, Integer> pairCounts;
        private final Set<String> hotSkus;
        private final double totalAffinityWeight;

        private AffinityData(Map<String, Zone> zoneMap,
                             Map<String, Integer> pairCounts,
                             Set<String> hotSkus,
                             double totalAffinityWeight) {
            this.zoneMap = Collections.unmodifiableMap(zoneMap);
            this.pairCounts = Collections.unmodifiableMap(pairCounts);
            this.hotSkus = Collections.unmodifiableSet(hotSkus);
            this.totalAffinityWeight = totalAffinityWeight;
        }
    }
}
