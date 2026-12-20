package com.pharmacy.web;

// Тело запроса POST /api/orders/{id}/products: {"productId": 1}
public record ProductRefRequest(Long productId) {
}
