package com.pharmacy.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Order {
    private Long id;
    private Long customerId;
    private List<Long> productIds;
    private String status; // NEW, IN_PROGRESS, DELIVERED, CANCELLED
    private double totalAmount;
    private String deliveryAddress;
    private LocalDateTime createdAt;

    public Order() {
        this.productIds = new ArrayList<>();
        this.status = "NEW";
        this.createdAt = LocalDateTime.now();
    }

    public Order(Long id, Long customerId, String deliveryAddress) {
        this();
        this.id = id;
        this.customerId = customerId;
        this.deliveryAddress = deliveryAddress;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    
    public List<Long> getProductIds() { return productIds; }
    public void setProductIds(List<Long> productIds) { this.productIds = productIds; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }
    
    public String getDeliveryAddress() { return deliveryAddress; }
    public void setDeliveryAddress(String deliveryAddress) { this.deliveryAddress = deliveryAddress; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    
    // ДОБАВЛЕННЫЙ МЕТОД:
    public void setCreatedAt(LocalDateTime createdAt) { 
        this.createdAt = createdAt; 
    }

    @Override
    public String toString() {
        return String.format("Заказ [id=%d, заказчик_id=%d, статус='%s', сумма=%.2f, адрес='%s', создан=%s, товары=%s]",
                id, customerId, status, totalAmount, deliveryAddress, createdAt, productIds);
    }
}