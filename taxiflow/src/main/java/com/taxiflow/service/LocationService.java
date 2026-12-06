package com.taxiflow.service;

import com.taxiflow.dto.Location;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Preset list of city places (Visakhapatnam). Coordinates are approximate;
 * distances use the Haversine formula, so no paid maps service is needed.
 */
@Service
public class LocationService {

    private static final List<Location> LOCATIONS = List.of(
            new Location("ANITS, Sangivalasa", 17.9140, 83.4260),
            new Location("Bheemunipatnam", 17.8900, 83.4510),
            new Location("Dwaraka Bus Station", 17.7262, 83.3036),
            new Location("Gajuwaka", 17.6868, 83.2093),
            new Location("Jagadamba Junction", 17.7111, 83.3015),
            new Location("Kailasagiri", 17.7489, 83.3426),
            new Location("Maddilapalem", 17.7387, 83.3195),
            new Location("Madhurawada", 17.8100, 83.3550),
            new Location("MVP Colony", 17.7425, 83.3330),
            new Location("Pendurthi", 17.8106, 83.2009),
            new Location("RK Beach", 17.7142, 83.3237),
            new Location("Rushikonda Beach", 17.7826, 83.3851),
            new Location("Simhachalam Temple", 17.7665, 83.2502),
            new Location("Siripuram", 17.7208, 83.3166),
            new Location("Visakhapatnam Airport", 17.7212, 83.2245),
            new Location("Visakhapatnam Railway Station", 17.7215, 83.2895),
            new Location("Vizag Steel Plant", 17.6100, 83.1900)
    );

    public List<Location> findAll() {
        return LOCATIONS;
    }

    public Optional<Location> findByName(String name) {
        if (name == null) return Optional.empty();
        return LOCATIONS.stream().filter(l -> l.name().equalsIgnoreCase(name.trim())).findFirst();
    }

    public Location require(String name) {
        return findByName(name).orElseThrow(() -> new BookingException("Unknown location: " + name));
    }

    /** Distance between two named places, rounded to 0.1 km. */
    public double distanceKm(String from, String to) {
        Location a = require(from);
        Location b = require(to);
        return DistanceCalculator.round1(
                DistanceCalculator.haversineKm(a.latitude(), a.longitude(), b.latitude(), b.longitude()));
    }
}
