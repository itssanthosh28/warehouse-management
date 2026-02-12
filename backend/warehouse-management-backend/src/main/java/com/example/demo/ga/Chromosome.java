package com.example.demo.ga;

import java.util.Map;

public class Chromosome {

    private final Map<String, String> geneMap; // SKU -> Zone
    private double fitness;

    public Chromosome(Map<String, String> geneMap) {
        this.geneMap = geneMap;
    }

    public Map<String, String> getGeneMap() {
        return geneMap;
    }

    public double getFitness() {
        return fitness;
    }

    public void setFitness(double fitness) {
        this.fitness = fitness;
    }
}
