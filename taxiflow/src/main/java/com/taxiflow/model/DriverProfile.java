package com.taxiflow.model;

import jakarta.persistence.*;

/** Driver-specific details: licence, vehicle and availability. */
@Entity
@Table(name = "driver_profiles")
public class DriverProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false, length = 30)
    private String licenceNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VehicleType vehicleType;

    @Column(nullable = false, length = 20)
    private String vehicleNumber;

    @Column(nullable = false, length = 60)
    private String vehicleModel;

    /** Set by the admin after checking documents. */
    private boolean verified = false;

    /** Set by the admin to block a driver from taking rides. */
    private boolean suspended = false;

    /** Driver's own availability switch. */
    private boolean online = false;

    public DriverProfile() {
    }

    public DriverProfile(User user, String licenceNumber, VehicleType vehicleType,
                         String vehicleNumber, String vehicleModel) {
        this.user = user;
        this.licenceNumber = licenceNumber;
        this.vehicleType = vehicleType;
        this.vehicleNumber = vehicleNumber;
        this.vehicleModel = vehicleModel;
    }

    /** A driver can take rides only when verified, not suspended and enabled. */
    public boolean canTakeRides() {
        return verified && !suspended && user != null && user.isEnabled();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getLicenceNumber() { return licenceNumber; }
    public void setLicenceNumber(String licenceNumber) { this.licenceNumber = licenceNumber; }
    public VehicleType getVehicleType() { return vehicleType; }
    public void setVehicleType(VehicleType vehicleType) { this.vehicleType = vehicleType; }
    public String getVehicleNumber() { return vehicleNumber; }
    public void setVehicleNumber(String vehicleNumber) { this.vehicleNumber = vehicleNumber; }
    public String getVehicleModel() { return vehicleModel; }
    public void setVehicleModel(String vehicleModel) { this.vehicleModel = vehicleModel; }
    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }
    public boolean isSuspended() { return suspended; }
    public void setSuspended(boolean suspended) { this.suspended = suspended; }
    public boolean isOnline() { return online; }
    public void setOnline(boolean online) { this.online = online; }
}
