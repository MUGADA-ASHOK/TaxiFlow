package com.taxiflow.model;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Ride status flow:
 * Requested -> Driver assigned -> Driver arriving -> In progress -> Completed (or Cancelled)
 */
public enum BookingStatus {
    REQUESTED("Requested", 1),
    DRIVER_ASSIGNED("Driver assigned", 2),
    DRIVER_ARRIVING("Driver arriving", 3),
    IN_PROGRESS("In progress", 4),
    COMPLETED("Completed", 5),
    CANCELLED("Cancelled", 0);

    /** Statuses in which a ride is still "live". */
    public static final Set<BookingStatus> ACTIVE =
            EnumSet.of(REQUESTED, DRIVER_ASSIGNED, DRIVER_ARRIVING, IN_PROGRESS);

    /** Statuses a ride occupies once a driver has taken it. */
    public static final Set<BookingStatus> DRIVER_ACTIVE =
            EnumSet.of(DRIVER_ASSIGNED, DRIVER_ARRIVING, IN_PROGRESS);

    private final String label;
    private final int step;

    BookingStatus(String label, int step) {
        this.label = label;
        this.step = step;
    }

    public String getLabel() { return label; }
    public int getStep() { return step; }

    public String getCssClass() {
        return name().toLowerCase().replace('_', '-');
    }

    public boolean isActive() {
        return ACTIVE.contains(this);
    }

    /** Passengers may cancel any time before the trip starts. */
    public boolean isCancellableByPassenger() {
        return this == REQUESTED || this == DRIVER_ASSIGNED || this == DRIVER_ARRIVING;
    }

    /** The next status a driver can move the ride to, or null if none. */
    public BookingStatus nextDriverStatus() {
        return switch (this) {
            case DRIVER_ASSIGNED -> DRIVER_ARRIVING;
            case DRIVER_ARRIVING -> IN_PROGRESS;
            case IN_PROGRESS -> COMPLETED;
            default -> null;
        };
    }

    /** Button text shown to the driver for moving to the next status. */
    public String getDriverActionLabel() {
        return switch (this) {
            case DRIVER_ASSIGNED -> "Mark arrived at pickup";
            case DRIVER_ARRIVING -> "Start trip";
            case IN_PROGRESS -> "Complete trip";
            default -> "";
        };
    }

    public boolean canMoveTo(BookingStatus target) {
        return target != null && target == nextDriverStatus();
    }

    /** The normal flow, used to draw the progress tracker. */
    public static List<BookingStatus> flow() {
        return List.of(REQUESTED, DRIVER_ASSIGNED, DRIVER_ARRIVING, IN_PROGRESS, COMPLETED);
    }
}
