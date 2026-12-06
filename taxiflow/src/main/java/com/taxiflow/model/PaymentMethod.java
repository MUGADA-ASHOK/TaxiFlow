package com.taxiflow.model;

public enum PaymentMethod {
    CASH("Cash"), UPI("UPI"), CARD("Card");

    private final String label;
    PaymentMethod(String label) { this.label = label; }
    public String getLabel() { return label; }
}
