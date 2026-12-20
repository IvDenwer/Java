package com.pharmacy.web;

// Исключение с HTTP-статусом для ответа API.
public class ApiException extends RuntimeException {
    private final int status;

    public ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }

    public static ApiException notFound(String message) {
        return new ApiException(404, message);
    }

    public static ApiException methodNotAllowed(String message) {
        return new ApiException(405, message);
    }
}
