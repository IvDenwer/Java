package com.pharmacy.web;

// Тело запроса PATCH /api/orders/{id}/status: {"status": "DELIVERED"}
public record StatusRequest(String status) {
}
