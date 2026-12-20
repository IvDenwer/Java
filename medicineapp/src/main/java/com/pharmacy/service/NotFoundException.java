package com.pharmacy.service;

// Объект с указанным id не найден (в REST API превращается в HTTP 404).
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
