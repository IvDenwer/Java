package com.pharmacy.web;

// Единый формат ошибки API: {"error": "..."}
public record ErrorResponse(String error) {
}
