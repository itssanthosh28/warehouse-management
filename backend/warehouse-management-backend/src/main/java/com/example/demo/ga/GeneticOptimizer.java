package com.example.demo.ga;

import com.example.demo.model.Product;
import com.example.demo.model.Zone;
import com.example.demo.util.DistanceUtils;
import java.util.*;

public class GeneticOptimizer {

    private final FitnessEvaluator evaluator = new FitnessEvaluator();
    private final Random random = new Random();
    private List<String> zoneIds = Collections.emptyList();
    private Map<String, Product> productMap = Collections.emptyMap();
    private Map<String, Zone> zoneMap = Collections.emptyMap();

    public Chromosome run(Map<String, Product> productMap,
                          Map<String, Zone> zoneMap) {

        int populationSize = 100;
        int generations = 200;
        double mutationRate = 0.08;
        this.productMap = productMap;
        this.zoneMap = zoneMap;
        zoneIds = new ArrayList<>(zoneMap.keySet());
        zoneIds.remove("A01");
        if (zoneIds.isEmpty()) {
            throw new IllegalStateException("No valid storage zones found (A01 is reserved)");
        }
        double baselineDistance = calculateBaselineDistance(productMap, zoneMap);

        List<Chromosome> population = initializePopulation(
                populationSize,
                productMap,
                zoneMap
        );

        for (int generation = 0; generation < generations; generation++) {
            evaluatePopulation(population, productMap, zoneMap, baselineDistance);
            population.sort(Comparator.comparingDouble(Chromosome::getFitness).reversed());

            List<Chromosome> nextGeneration = new ArrayList<>(populationSize);
            int eliteCount = Math.min(
                    Math.max(1, (int) Math.ceil(populationSize * 0.05)),
                    populationSize / 5
            );
            for (int i = 0; i < Math.min(eliteCount, population.size()); i++) {
                nextGeneration.add(copyChromosome(population.get(i)));
            }

            while (nextGeneration.size() < populationSize) {
                Chromosome parent1 = selectParent(population);
                Chromosome parent2 = selectParent(population);
                Chromosome child = crossover(parent1, parent2);
                mutate(child, mutationRate);
                repairChromosome(child);
                nextGeneration.add(child);
            }

            population = nextGeneration;
        }

        evaluatePopulation(population, productMap, zoneMap, baselineDistance);
        population.sort(Comparator.comparingDouble(Chromosome::getFitness).reversed());
        Chromosome chromosome = population.get(0);

        return chromosome;
    }

    private List<Chromosome> initializePopulation(int populationSize,
                                                  Map<String, Product> productMap,
                                                  Map<String, Zone> zoneMap) {
        List<Chromosome> population = new ArrayList<>(populationSize);

        for (int i = 0; i < populationSize; i++) {
            Map<String, String> geneMap = new HashMap<>();
            Map<String, Integer> zoneCounts = initializeZoneCounts(zoneMap);
            List<String> shuffledZones = new ArrayList<>(zoneIds);
            Collections.shuffle(shuffledZones, random);
            List<String> skus = new ArrayList<>(productMap.keySet());
            Collections.shuffle(skus, random);

            for (String sku : skus) {
                Product product = productMap.get(sku);
                List<String> candidateZones = filterZonesForProduct(product);
                if (candidateZones.isEmpty()) {
                    candidateZones = new ArrayList<>(shuffledZones);
                }

                String zoneId = pickZoneIdWithCapacity(candidateZones, zoneMap, zoneCounts);
                boolean counted = zoneId != null;
                if (zoneId == null) {
                    zoneId = candidateZones.get(random.nextInt(candidateZones.size()));
                }
                geneMap.put(sku, zoneId);
                if (counted && zoneCounts.containsKey(zoneId)) {
                    zoneCounts.put(zoneId, zoneCounts.get(zoneId) + 1);
                }
            }

            Chromosome chromosome = new Chromosome(geneMap);
            repairChromosome(chromosome);
            population.add(chromosome);
        }

        return population;
    }

    private Chromosome selectParent(List<Chromosome> population) {
        int tournamentSize = 5;
        Chromosome best = null;

        for (int i = 0; i < tournamentSize; i++) {
            Chromosome candidate = population.get(random.nextInt(population.size()));
            if (best == null || candidate.getFitness() > best.getFitness()) {
                best = candidate;
            }
        }

        return best;
    }

    private Chromosome crossover(Chromosome parent1,
                                 Chromosome parent2) {
        Map<String, String> geneMap = new HashMap<>();
        List<String> skus = new ArrayList<>(parent1.getGeneMap().keySet());
        int subsetSize = Math.max(1, random.nextInt(skus.size() + 1));
        Collections.shuffle(skus, random);
        Set<String> fromFirst = new HashSet<>(skus.subList(0, subsetSize));

        for (String sku : parent1.getGeneMap().keySet()) {
            String zoneId = fromFirst.contains(sku)
                    ? parent1.getGeneMap().get(sku)
                    : parent2.getGeneMap().get(sku);
            if ("A01".equals(zoneId) || zoneId == null) {
                zoneId = zoneIds.get(random.nextInt(zoneIds.size()));
            }
            geneMap.put(sku, zoneId);
        }

        Chromosome child = new Chromosome(geneMap);
        repairChromosome(child);
        return child;
    }

    private void mutate(Chromosome chromosome, double mutationRate) {
        List<String> skus = new ArrayList<>(chromosome.getGeneMap().keySet());

        for (int i = 0; i < skus.size(); i++) {
            if (random.nextDouble() < mutationRate) {
                Map<String, String> geneMap = chromosome.getGeneMap();
                if (random.nextBoolean() && skus.size() > 1) {
                    int swapIndex = random.nextInt(skus.size());
                    if (swapIndex == i) {
                        continue;
                    }
                    String skuA = skus.get(i);
                    String skuB = skus.get(swapIndex);
                    String zoneA = geneMap.get(skuA);
                    String zoneB = geneMap.get(skuB);
                    geneMap.put(skuA, zoneB);
                    geneMap.put(skuB, zoneA);
                } else {
                    String sku = skus.get(i);
                    Product product = productMap.get(sku);
                    List<String> candidateZones = filterZonesForProduct(product);
                    if (candidateZones.isEmpty()) {
                        candidateZones = new ArrayList<>(zoneIds);
                    }
                    String newZoneId = candidateZones.get(random.nextInt(candidateZones.size()));
                    geneMap.put(sku, newZoneId);
                }
            }
        }
    }

    private void evaluatePopulation(List<Chromosome> population,
                                    Map<String, Product> productMap,
                                    Map<String, Zone> zoneMap,
                                    double baselineDistance) {
        for (Chromosome chromosome : population) {
            double fitness = evaluator.evaluate(chromosome, productMap);
            double optimizedDistance = calculateOptimizedDistance(chromosome, zoneMap);
            if (baselineDistance > 0.0) {
                if (Double.compare(optimizedDistance, baselineDistance) == 0) {
                    fitness *= 0.98;
                }
                double improvement = (baselineDistance - optimizedDistance) / baselineDistance;
                if (improvement > 0.0) {
                    fitness *= (1.0 + improvement);
                }
            }
            chromosome.setFitness(fitness);
        }
    }

    private Map<String, Integer> initializeZoneCounts(Map<String, Zone> zoneMap) {
        Map<String, Integer> zoneCounts = new HashMap<>();
        for (String zoneId : zoneMap.keySet()) {
            zoneCounts.put(zoneId, 0);
        }
        return zoneCounts;
    }

    private String pickZoneIdWithCapacity(List<String> zoneCandidates,
                                          Map<String, Zone> zoneMap,
                                          Map<String, Integer> zoneCounts) {
        List<String> available = new ArrayList<>();
        for (String zoneId : zoneCandidates) {
            int capacity = zoneMap.get(zoneId).getCapacity();
            int used = zoneCounts.get(zoneId);
            if (used < capacity) {
                available.add(zoneId);
            }
        }

        if (available.isEmpty()) {
            return null;
        }

        return available.get(random.nextInt(available.size()));
    }

    private double calculateBaselineDistance(Map<String, Product> productMap,
                                             Map<String, Zone> zoneMap) {
        Zone packingStation = zoneMap.get("A01");
        if (packingStation == null) {
            return 0.0;
        }

        double total = 0.0;
        for (Product product : productMap.values()) {
            Zone currentZone = zoneMap.get(product.getCurrentZone());
            if (currentZone != null) {
                total += DistanceUtils.distance(packingStation, currentZone);
            }
        }

        return total;
    }

    private double calculateOptimizedDistance(Chromosome chromosome,
                                              Map<String, Zone> zoneMap) {
        Zone packingStation = zoneMap.get("A01");
        if (packingStation == null) {
            return 0.0;
        }

        double total = 0.0;
        for (String zoneId : chromosome.getGeneMap().values()) {
            Zone zone = zoneMap.get(zoneId);
            if (zone != null) {
                total += DistanceUtils.distance(packingStation, zone);
            }
        }

        return total;
    }

    private Chromosome copyChromosome(Chromosome original) {
        Chromosome copy = new Chromosome(new HashMap<>(original.getGeneMap()));
        copy.setFitness(original.getFitness());
        return copy;
    }

    private List<String> filterZonesForProduct(Product product) {
        List<String> candidates = new ArrayList<>();
        if (product == null) {
            return candidates;
        }

        for (String zoneId : zoneIds) {
            Zone zone = zoneMap.get(zoneId);
            if (zone != null && isZoneAllowed(product, zone)) {
                candidates.add(zoneId);
            }
        }

        return candidates;
    }

    private boolean isZoneAllowed(Product product, Zone zone) {
        String shelfType = zone.getShelfType();
        if (shelfType == null) {
            return true;
        }

        double weight = product.getWeight();
        if (weight > 15.0) {
            return "LOW".equalsIgnoreCase(shelfType);
        }
        if (weight >= 5.0) {
            return !"HIGH".equalsIgnoreCase(shelfType);
        }
        return true;
    }

    private void repairChromosome(Chromosome chromosome) {
        Map<String, String> geneMap = chromosome.getGeneMap();
        Map<String, Integer> zoneCounts = initializeZoneCounts(zoneMap);
        Map<String, List<String>> zoneToSkus = new HashMap<>();

        for (Map.Entry<String, String> entry : geneMap.entrySet()) {
            String sku = entry.getKey();
            String zoneId = entry.getValue();
            if ("A01".equals(zoneId) || zoneId == null) {
                zoneId = zoneIds.get(random.nextInt(zoneIds.size()));
                geneMap.put(sku, zoneId);
            }

            Product product = productMap.get(sku);
            Zone zone = zoneMap.get(zoneId);
            if (product != null && zone != null && !isZoneAllowed(product, zone)) {
                List<String> candidates = filterZonesForProduct(product);
                if (!candidates.isEmpty()) {
                    zoneId = candidates.get(random.nextInt(candidates.size()));
                    geneMap.put(sku, zoneId);
                }
            }

            zoneCounts.put(zoneId, zoneCounts.getOrDefault(zoneId, 0) + 1);
            zoneToSkus.computeIfAbsent(zoneId, key -> new ArrayList<>()).add(sku);
        }

        List<String> underCapacityZones = new ArrayList<>();
        for (Map.Entry<String, Zone> entry : zoneMap.entrySet()) {
            String zoneId = entry.getKey();
            if ("A01".equals(zoneId)) {
                continue;
            }
            int capacity = entry.getValue().getCapacity();
            int used = zoneCounts.getOrDefault(zoneId, 0);
            if (used < capacity) {
                underCapacityZones.add(zoneId);
            }
        }

        for (Map.Entry<String, Zone> entry : zoneMap.entrySet()) {
            String zoneId = entry.getKey();
            if ("A01".equals(zoneId)) {
                continue;
            }
            int capacity = entry.getValue().getCapacity();
            List<String> skus = zoneToSkus.get(zoneId);
            if (skus == null) {
                continue;
            }

            while (zoneCounts.getOrDefault(zoneId, 0) > capacity && !underCapacityZones.isEmpty()) {
                String sku = skus.remove(skus.size() - 1);
                Product product = productMap.get(sku);
                String targetZoneId = pickZoneForRepair(product, underCapacityZones);
                if (targetZoneId == null) {
                    break;
                }
                geneMap.put(sku, targetZoneId);
                zoneCounts.put(zoneId, zoneCounts.get(zoneId) - 1);
                zoneCounts.put(targetZoneId, zoneCounts.getOrDefault(targetZoneId, 0) + 1);
                zoneToSkus.computeIfAbsent(targetZoneId, key -> new ArrayList<>()).add(sku);

                Zone targetZone = zoneMap.get(targetZoneId);
                if (targetZone != null && zoneCounts.get(targetZoneId) >= targetZone.getCapacity()) {
                    underCapacityZones.remove(targetZoneId);
                }
            }
        }
    }

    private String pickZoneForRepair(Product product, List<String> candidates) {
        if (product == null || candidates.isEmpty()) {
            return null;
        }

        List<String> filtered = new ArrayList<>();
        for (String zoneId : candidates) {
            Zone zone = zoneMap.get(zoneId);
            if (zone != null && isZoneAllowed(product, zone)) {
                filtered.add(zoneId);
            }
        }

        if (filtered.isEmpty()) {
            return candidates.get(random.nextInt(candidates.size()));
        }
        return filtered.get(random.nextInt(filtered.size()));
    }
}
