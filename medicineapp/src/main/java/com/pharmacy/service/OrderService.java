package com.pharmacy.service;

import com.pharmacy.model.Order;
import com.pharmacy.model.OrderStatus;
import com.pharmacy.model.Product;
import com.pharmacy.repository.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class OrderService {
    private static final OrderService INSTANCE = new OrderService(
            new OrderRepository(), new ProductRepository(), new CustomerRepository());

    private final OrderRepository orderRepo;
    private final ProductRepository productRepo;
    private final CustomerRepository customerRepo;

    public OrderService(OrderRepository orderRepo, ProductRepository productRepo, CustomerRepository customerRepo) {
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
        this.customerRepo = customerRepo;
    }

    // синглтон для веб-слоя
    public static OrderService getInstance() {
        return INSTANCE;
    }

    public Order createOrder(Long customerId, String address) {
        if (customerId == null) {
            throw new IllegalArgumentException("customerId is required");
        }
        if (customerRepo.findById(customerId).isEmpty()) {
            throw new IllegalArgumentException("Customer with id=" + customerId + " does not exist");
        }
        String deliveryAddress = Validation.requireText(address, "deliveryAddress");
        return orderRepo.create(new Order(null, customerId, deliveryAddress));
    }

    public Order addProductToOrder(Long orderId, Long productId) {
        if (productId == null) {
            throw new IllegalArgumentException("productId is required");
        }
        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order with id=" + orderId + " not found"));
        Product product = productRepo.findById(productId)
                .orElseThrow(() -> new NotFoundException("Product with id=" + productId + " not found"));

        if (product.getQuantity() <= 0) {
            throw new ConflictException("Product '" + product.getName() + "' is out of stock");
        }
        if (order.getProductIds().contains(productId)) {
            throw new ConflictException("Product with id=" + productId + " is already in order " + orderId);
        }

        // Бизнес-логика
        order.getProductIds().add(productId);
        order.setTotalAmount(order.getTotalAmount() + product.getPrice());
        product.setQuantity(product.getQuantity() - 1);

        // Сохраняем изменения в БД
        productRepo.update(productId, product);
        return orderRepo.update(orderId, order)
                .orElseThrow(() -> new NotFoundException("Order with id=" + orderId + " not found"));
    }

    public Order updateStatus(Long orderId, String status) {
        OrderStatus parsed = OrderStatus.fromString(status);
        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order with id=" + orderId + " not found"));
        order.setStatus(parsed);
        return orderRepo.update(orderId, order)
                .orElseThrow(() -> new NotFoundException("Order with id=" + orderId + " not found"));
    }

    // Полное обновление заказа (PUT /api/orders/{id}): дата создания сохраняется
    public Order updateOrder(Long orderId, Order updated) {
        if (updated == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        Order existing = orderRepo.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order with id=" + orderId + " not found"));

        Long customerId = updated.getCustomerId();
        if (customerId == null) {
            throw new IllegalArgumentException("customerId is required");
        }
        if (customerRepo.findById(customerId).isEmpty()) {
            throw new IllegalArgumentException("Customer with id=" + customerId + " does not exist");
        }
        String deliveryAddress = Validation.requireText(updated.getDeliveryAddress(), "deliveryAddress");

        List<Long> productIds = updated.getProductIds() == null
                ? new ArrayList<>()
                : new ArrayList<>(updated.getProductIds());
        for (Long productId : productIds) {
            if (productId == null) {
                throw new IllegalArgumentException("productIds must not contain null");
            }
            if (productRepo.findById(productId).isEmpty()) {
                throw new IllegalArgumentException("Product with id=" + productId + " does not exist");
            }
        }

        Order order = new Order();
        order.setId(orderId);
        order.setCustomerId(customerId);
        order.setDeliveryAddress(deliveryAddress);
        order.setStatus(updated.getStatus() == null ? existing.getStatus() : updated.getStatus());
        order.setProductIds(productIds);
        order.setTotalAmount(updated.getTotalAmount());
        order.setCreatedAt(existing.getCreatedAt());
        return orderRepo.update(orderId, order)
                .orElseThrow(() -> new NotFoundException("Order with id=" + orderId + " not found"));
    }

    public List<Order> getAllOrders() { return orderRepo.findAll(); }
    public Optional<Order> getOrderById(Long id) { return orderRepo.findById(id); }
    public List<Order> getOrdersByCustomer(Long customerId) { return orderRepo.findByCustomerId(customerId); }
    public List<Order> getOrdersByStatus(String status) { return orderRepo.findByStatus(OrderStatus.fromString(status)); }
    public boolean deleteOrder(Long id) { return orderRepo.delete(id); }
}
