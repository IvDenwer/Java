package com.pharmacy.model;

// Статусы заказа аптеки
public enum OrderStatus {
    NEW,
    IN_PROGRESS,
    DELIVERED,
    CANCELLED;

    public static OrderStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Status is required");
        }
        try {
            return OrderStatus.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Unknown status '" + value + "'. Allowed: NEW, IN_PROGRESS, DELIVERED, CANCELLED");
        }
    }
}
