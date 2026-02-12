package com.example.demo.util;

import com.example.demo.model.Zone;

public class DistanceUtils {

    public static double distance(Zone z1, Zone z2) {
        double dx = z1.getX() - z2.getX();
        double dy = z1.getY() - z2.getY();
        return Math.sqrt(dx * dx + dy * dy);
    }
}
