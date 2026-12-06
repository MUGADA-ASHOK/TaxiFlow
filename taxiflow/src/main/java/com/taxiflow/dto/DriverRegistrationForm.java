package com.taxiflow.dto;

import com.taxiflow.model.VehicleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class DriverRegistrationForm extends PassengerRegistrationForm {

    @NotBlank(message = "Please enter your driving licence number")
    @Size(min = 5, max = 30, message = "Licence number looks too short")
    private String licenceNumber;

    @NotNull(message = "Please choose your vehicle type")
    private VehicleType vehicleType;

    @NotBlank(message = "Please enter the vehicle registration number")
    @Size(max = 20)
    private String vehicleNumber;

    @NotBlank(message = "Please enter the vehicle make and model")
    @Size(max = 60)
    private String vehicleModel;

    public String getLicenceNumber() { return licenceNumber; }
    public void setLicenceNumber(String licenceNumber) { this.licenceNumber = licenceNumber; }
    public VehicleType getVehicleType() { return vehicleType; }
    public void setVehicleType(VehicleType vehicleType) { this.vehicleType = vehicleType; }
    public String getVehicleNumber() { return vehicleNumber; }
    public void setVehicleNumber(String vehicleNumber) { this.vehicleNumber = vehicleNumber; }
    public String getVehicleModel() { return vehicleModel; }
    public void setVehicleModel(String vehicleModel) { this.vehicleModel = vehicleModel; }
}
