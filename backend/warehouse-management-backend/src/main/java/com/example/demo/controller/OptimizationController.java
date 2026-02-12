package com.example.demo.controller;

import com.example.demo.model.OptimizationResult;
import com.example.demo.service.OptimizationService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class OptimizationController {

    private final OptimizationService service;

    public OptimizationController(OptimizationService service) {
        this.service = service;
    }

    @GetMapping("/optimize")
    public OptimizationResult optimize() {
        return service.runOptimization();
    }
}
