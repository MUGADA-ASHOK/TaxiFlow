package com.taxiflow.dto;

import com.taxiflow.model.PaymentMethod;
import com.taxiflow.model.VehicleType;

public class BookingForm {
    private String pickup;
    private String drop;
    private VehicleType vehicleType = VehicleType.HATCHBACK;
    private PaymentMethod paymentMethod = PaymentMethod.CASH;

    public String getPickup() { return pickup; }
    public void setPickup(String pickup) { this.pickup = pickup; }
    public String getDrop() { return drop; }
    public void setDrop(String drop) { this.drop = drop; }
    public VehicleType getVehicleType() { return vehicleType; }
    public void setVehicleType(VehicleType vehicleType) { this.vehicleType = vehicleType; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; }
}
