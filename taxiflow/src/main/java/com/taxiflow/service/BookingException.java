package com.taxiflow.service;

/** A business rule was broken (e.g. a driver tries to accept a ride that is already taken). */
public class BookingException extends RuntimeException {
    public BookingException(String message) {
        super(message);
    }
}
