package com.taxiflow.model;

/**
 * Vehicle categories. Each type scales the base fare and per-km rate
 * with a multiplier and has its own minimum fare.
 */
public enum VehicleType {
    AUTO("Auto", "🛺", 3, 0.8, 40),
    HATCHBACK("Hatchback", "🚗", 4, 1.0, 60),
    SEDAN("Sedan", "🚘", 4, 1.25, 80),
    SUV("SUV", "🚙", 6, 1.6, 120);

    private final String label;
    private final String icon;
    private final int seats;
    private final double multiplier;
    private final double minimumFare;

    VehicleType(String label, String icon, int seats, double multiplier, double minimumFare) {
        this.label = label;
        this.icon = icon;
        this.seats = seats;
        this.multiplier = multiplier;
        this.minimumFare = minimumFare;
    }

    public String getLabel() { return label; }
    public String getIcon() { return icon; }
    public int getSeats() { return seats; }
    public double getMultiplier() { return multiplier; }
    public double getMinimumFare() { return minimumFare; }
}
