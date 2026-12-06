package com.pharmacy.service;

import com.pharmacy.model.Order;
import com.pharmacy.model.Product;
import com.pharmacy.repository.*;
import java.util.List;
import java.util.Optional;

public class OrderService {
    private final OrderRepository orderRepo;
    private final ProductRepository productRepo;
    private final CustomerRepository customerRepo;

    public OrderService(OrderRepository orderRepo, ProductRepository productRepo, CustomerRepository customerRepo) {
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
        this.customerRepo = customerRepo;
    }

    public Order createOrder(Long customerId, String address) {
        if (customerRepo.findById(customerId).isEmpty()) {
            throw new IllegalArgumentException("Заказчик с ID " + customerId + " не найден.");
        }
        return orderRepo.create(new Order(null, customerId, address));
    }

    public Order addProductToOrder(Long orderId, Long productId) {
        Order order = orderRepo.findById(orderId).orElseThrow(() -> new RuntimeException("Заказ не найден."));
        Product product = productRepo.findById(productId).orElseThrow(() -> new RuntimeException("Товар не найден."));

        if (product.getQuantity() <= 0) {
            throw new IllegalStateException("Товар '" + product.getName() + "' отсутствует на складе.");
        }

        // Бизнес-логика
        order.getProductIds().add(productId);
        order.setTotalAmount(order.getTotalAmount() + product.getPrice());
        product.setQuantity(product.getQuantity() - 1);

        // Сохраняем изменения в БД
        productRepo.update(productId, product);
        return orderRepo.update(orderId, order).orElseThrow(() -> new RuntimeException("Ошибка обновления заказа."));
    }

    public Order updateStatus(Long orderId, String status) {
        Order order = orderRepo.findById(orderId).orElseThrow(() -> new RuntimeException("Заказ не найден."));
        order.setStatus(status);
        return orderRepo.update(orderId, order).orElseThrow(() -> new RuntimeException("Ошибка обновления статуса."));
    }

    public List<Order> getAllOrders() { return orderRepo.findAll(); }
    public Optional<Order> getOrderById(Long id) { return orderRepo.findById(id); }
    public List<Order> getOrdersByCustomer(Long customerId) { return orderRepo.findByCustomerId(customerId); }
    public boolean deleteOrder(Long id) { return orderRepo.delete(id); }
}