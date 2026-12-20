package com.pharmacy.web;

import com.pharmacy.model.Order;
import com.pharmacy.service.OrderService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/api/orders/*")
public class OrderServlet extends BaseServlet {
    private final OrderService orderService = OrderService.getInstance();

    // Разбор пути: /api/orders, /api/orders/{id}, /api/orders/{id}/products, /api/orders/{id}/status
    private record OrderPath(Long id, String subresource) {
    }

    private OrderPath parsePath(HttpServletRequest request) {
        String pathInfo = request.getPathInfo();
        if (pathInfo == null || pathInfo.isEmpty() || "/".equals(pathInfo)) {
            return new OrderPath(null, null);
        }
        String value = pathInfo.startsWith("/") ? pathInfo.substring(1) : pathInfo;
        String[] segments = value.split("/");
        if (segments.length == 0 || segments.length > 2) {
            throw new IllegalArgumentException("Invalid path: " + pathInfo);
        }
        Long id = parseId(segments[0]);
        String subresource = segments.length == 2 ? segments[1] : null;
        if (subresource != null && subresource.isEmpty()) {
            throw new IllegalArgumentException("Invalid path: " + pathInfo);
        }
        return new OrderPath(id, subresource);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            OrderPath path = parsePath(request);
            if (path.id() != null) {
                if (path.subresource() != null) {
                    throw ApiException.methodNotAllowed("GET is allowed only on /api/orders or /api/orders/{id}");
                }
                Order order = orderService.getOrderById(path.id())
                        .orElseThrow(() -> ApiException.notFound("Order with id=" + path.id() + " not found"));
                JsonUtil.write(response, HttpServletResponse.SC_OK, order);
                return;
            }

            String status = request.getParameter("status");
            if (status != null && !status.isBlank()) {
                JsonUtil.write(response, HttpServletResponse.SC_OK, orderService.getOrdersByStatus(status));
                return;
            }

            String customerIdValue = request.getParameter("customerId");
            if (customerIdValue != null && !customerIdValue.isBlank()) {
                Long customerId = parseLongParameter(customerIdValue, "customerId");
                JsonUtil.write(response, HttpServletResponse.SC_OK,
                        orderService.getOrdersByCustomer(customerId));
                return;
            }

            JsonUtil.write(response, HttpServletResponse.SC_OK, orderService.getAllOrders());
        });
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            OrderPath path = parsePath(request);

            if (path.id() == null) {
                Order body = JsonUtil.read(request.getInputStream(), Order.class);
                if (body == null) {
                    throw new IllegalArgumentException("Request body is required");
                }
                Order created = orderService.createOrder(body.getCustomerId(), body.getDeliveryAddress());
                response.setHeader("Location", request.getContextPath() + "/api/orders/" + created.getId());
                JsonUtil.write(response, HttpServletResponse.SC_CREATED, created);
                return;
            }

            if (!"products".equals(path.subresource())) {
                throw ApiException.methodNotAllowed(
                        "POST is allowed only on /api/orders or /api/orders/{id}/products");
            }

            ProductRefRequest body = JsonUtil.read(request.getInputStream(), ProductRefRequest.class);
            if (body == null) {
                throw new IllegalArgumentException("Request body is required");
            }
            Order updated = orderService.addProductToOrder(path.id(), body.productId());
            JsonUtil.write(response, HttpServletResponse.SC_OK, updated);
        });
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            OrderPath path = parsePath(request);
            if (path.id() == null || path.subresource() != null) {
                throw ApiException.methodNotAllowed("PUT is allowed only on /api/orders/{id}");
            }

            Order body = JsonUtil.read(request.getInputStream(), Order.class);
            if (body == null) {
                throw new IllegalArgumentException("Request body is required");
            }
            Order updated = orderService.updateOrder(path.id(), body);
            JsonUtil.write(response, HttpServletResponse.SC_OK, updated);
        });
    }

    @Override
    protected void doPatch(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            OrderPath path = parsePath(request);
            if (path.id() == null || !"status".equals(path.subresource())) {
                throw ApiException.methodNotAllowed("PATCH is allowed only on /api/orders/{id}/status");
            }

            StatusRequest body = JsonUtil.read(request.getInputStream(), StatusRequest.class);
            if (body == null) {
                throw new IllegalArgumentException("Request body is required");
            }
            Order updated = orderService.updateStatus(path.id(), body.status());
            JsonUtil.write(response, HttpServletResponse.SC_OK, updated);
        });
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            OrderPath path = parsePath(request);
            if (path.id() == null || path.subresource() != null) {
                throw ApiException.methodNotAllowed("DELETE is allowed only on /api/orders/{id}");
            }

            if (!orderService.deleteOrder(path.id())) {
                throw ApiException.notFound("Order with id=" + path.id() + " not found");
            }
            response.setStatus(HttpServletResponse.SC_NO_CONTENT);
        });
    }
}
