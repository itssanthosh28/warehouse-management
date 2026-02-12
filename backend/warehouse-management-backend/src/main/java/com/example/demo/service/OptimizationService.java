package com.example.demo.service;

import com.example.demo.ga.Chromosome;
import com.example.demo.ga.GeneticOptimizer;
import com.example.demo.model.OptimizationResult;
import com.example.demo.model.Product;
import com.example.demo.model.ReallocationMove;
import com.example.demo.model.Zone;
import com.example.demo.util.CsvLoader;
import com.example.demo.util.DistanceUtils;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class OptimizationService {

    public OptimizationResult runOptimization() {

        // ==========================
        // 1) LOAD ZONE MAP (LAYOUT)
        // ==========================
        Map<String, Zone> zoneMap = CsvLoader.loadZones();

        // ==========================
        // 2) LOAD PRODUCT MAP (STATE)
        // ==========================
        Map<String, Product> productMap = CsvLoader.loadProducts();

        // ==========================
        // 3) RUN GENETIC ALGORITHM
        // ==========================
        GeneticOptimizer optimizer = new GeneticOptimizer();

        Chromosome bestChromosome = optimizer.run(
                productMap,
                zoneMap
        );

        // ==========================
        // 4) BUILD OPTIMIZATION RESULT
        // ==========================
        OptimizationResult result = new OptimizationResult();

        double baselineDistance = calculateBaselineDistance(productMap, zoneMap);
        double optimizedDistance = calculateOptimizedDistance(bestChromosome, zoneMap);
        double improvementPercent = 0.0;
        if (baselineDistance > 0.0) {
            improvementPercent = ((baselineDistance - optimizedDistance) / baselineDistance) * 100.0;
        }

        result.setBaselineDistance(baselineDistance);
        result.setOptimizedDistance(optimizedDistance);
        result.setImprovementPercent(improvementPercent);

        List<ReallocationMove> reallocationPlan = buildReallocationPlan(
                productMap,
                bestChromosome,
                zoneMap,
                baselineDistance
        );
        List<List<ReallocationMove>> dailyBatches = batchReallocationPlan(reallocationPlan, 200);
        result.setDaysRequired(dailyBatches.size());
        result.setReallocationPlan(reallocationPlan);
        result.setDailyBatches(dailyBatches);

        return result;
    }

    private double calculateBaselineDistance(Map<String, Product> productMap,
                                             Map<String, Zone> zoneMap) {
        Zone packingStation = zoneMap.get("A01");
        double total = 0.0;

        for (Product product : productMap.values()) {
            Zone currentZone = zoneMap.get(product.getCurrentZone());
            total += DistanceUtils.distance(packingStation, currentZone);
        }

        return total;
    }

    private double calculateOptimizedDistance(Chromosome chromosome,
                                              Map<String, Zone> zoneMap) {
        Zone packingStation = zoneMap.get("A01");
        double total = 0.0;

        for (String zoneId : chromosome.getGeneMap().values()) {
            Zone optimizedZone = zoneMap.get(zoneId);
            total += DistanceUtils.distance(packingStation, optimizedZone);
        }

        return total;
    }

    private List<ReallocationMove> buildReallocationPlan(Map<String, Product> productMap,
                                                         Chromosome chromosome,
                                                         Map<String, Zone> zoneMap,
                                                         double baselineDistance) {
        List<ReallocationMove> moves = new ArrayList<>();
        Zone packingStation = zoneMap.get("A01");

        for (Map.Entry<String, Product> entry : productMap.entrySet()) {
            String sku = entry.getKey();
            Product product = entry.getValue();
            String currentZoneId = product.getCurrentZone();
            String optimizedZoneId = chromosome.getGeneMap().get(sku);

            if (optimizedZoneId == null || currentZoneId.equals(optimizedZoneId)) {
                continue;
            }
            if ("A01".equalsIgnoreCase(currentZoneId) || "A01".equalsIgnoreCase(optimizedZoneId)) {
                continue;
            }

            Zone currentZone = zoneMap.get(currentZoneId);
            Zone optimizedZone = zoneMap.get(optimizedZoneId);
            if (currentZone == null || optimizedZone == null) {
                continue;
            }

            double currentDistance = DistanceUtils.distance(packingStation, currentZone);
            double optimizedDistance = DistanceUtils.distance(packingStation, optimizedZone);
            double distanceSaved = currentDistance - optimizedDistance;
            if (distanceSaved <= 0.0) {
                continue;
            }
            double priorityScore = 0.0;
            if (baselineDistance > 0.0) {
                priorityScore = distanceSaved / baselineDistance;
            }

            moves.add(new ReallocationMove(
                    sku,
                    currentZoneId,
                    optimizedZoneId,
                    distanceSaved,
                    priorityScore
            ));
        }

        moves.sort(Comparator.comparingDouble(ReallocationMove::getPriorityScore).reversed());
        return moves;
    }

    private List<List<ReallocationMove>> batchReallocationPlan(List<ReallocationMove> moves,
                                                               int maxPerDay) {
        List<List<ReallocationMove>> batches = new ArrayList<>();
        if (moves.isEmpty()) {
            return batches;
        }

        for (int i = 0; i < moves.size(); i += maxPerDay) {
            int end = Math.min(i + maxPerDay, moves.size());
            batches.add(new ArrayList<>(moves.subList(i, end)));
        }

        return batches;
    }
}
