package com.pharmacy.web;

import com.pharmacy.service.ConflictException;
import com.pharmacy.service.NotFoundException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

// Общая обработка ошибок и разбор id из URL для всех REST-сервлетов.
public abstract class BaseServlet extends HttpServlet {

    @FunctionalInterface
    protected interface Action {
        void run() throws Exception;
    }

    // PATCH не входит в стандартный набор методов HttpServlet, поэтому
    // маршрутизируем его сами (работает и на Tomcat 10.0, и на Tomcat 10.1).
    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("PATCH".equalsIgnoreCase(request.getMethod())) {
            doPatch(request, response);
        } else {
            super.service(request, response);
        }
    }

    protected void doPatch(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            throw ApiException.methodNotAllowed("PATCH is not supported for " + request.getRequestURI());
        });
    }

    protected void execute(HttpServletRequest request, HttpServletResponse response, Action action) {
        try {
            request.setCharacterEncoding("UTF-8");
            action.run();
        } catch (ApiException e) {
            writeError(response, e.getStatus(), e.getMessage());
        } catch (NotFoundException e) {
            writeError(response, HttpServletResponse.SC_NOT_FOUND, e.getMessage());
        } catch (ConflictException e) {
            writeError(response, HttpServletResponse.SC_CONFLICT, e.getMessage());
        } catch (IllegalArgumentException e) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            log("Request failed: " + request.getMethod() + " " + request.getRequestURI(), e);
            writeError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Internal server error");
        }
    }

    // null — это запрос к коллекции (/api/customers), иначе id из /api/customers/{id}
    protected Long pathId(HttpServletRequest request) {
        String pathInfo = request.getPathInfo();
        if (pathInfo == null || pathInfo.isEmpty() || "/".equals(pathInfo)) {
            return null;
        }

        String value = pathInfo.startsWith("/") ? pathInfo.substring(1) : pathInfo;
        if (value.isEmpty() || value.contains("/")) {
            throw new IllegalArgumentException("Invalid path: " + pathInfo);
        }
        return parseId(value);
    }

    protected Long parseId(String value) {
        try {
            long id = Long.parseLong(value);
            if (id <= 0) {
                throw new NumberFormatException();
            }
            return id;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid id: " + value);
        }
    }

    protected Long parseLongParameter(String value, String name) {
        try {
            long parsed = Long.parseLong(value.trim());
            if (parsed <= 0) {
                throw new NumberFormatException();
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(name + " must be a positive integer, got: " + value);
        }
    }

    protected void requireCollectionPath(HttpServletRequest request, String method, String collectionPath) {
        if (pathId(request) != null) {
            throw ApiException.methodNotAllowed(method + " is allowed only on " + collectionPath);
        }
    }

    protected void requireEntityPath(Long id, String entityName) {
        if (id == null) {
            throw new IllegalArgumentException(entityName + " id is required in path");
        }
    }

    private void writeError(HttpServletResponse response, int status, String message) {
        if (response.isCommitted()) {
            return;
        }
        try {
            response.resetBuffer();
            JsonUtil.error(response, status, message);
        } catch (IOException e) {
            log("Failed to write error response", e);
        }
    }
}
