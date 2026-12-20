package com.pharmacy.service;

// Конфликт с текущим состоянием данных: нет товара на складе,
// товар уже добавлен в заказ и т.п. (в REST API превращается в HTTP 409).
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
