package com.pharmacy.model;
public class Product {
    private Long id;
    private String name;
    private double price;
    private int quantity;
    private Long supplierId;

    public Product() {}

    public Product(Long id, String name, double price, int quantity, Long supplierId) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.quantity = quantity;
        this.supplierId = supplierId;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }

    @Override
    public String toString() {
        return String.format("Товар [id=%d, название='%s', цена=%.2f, остаток=%d, поставщик_id=%d]",
                id, name, price, quantity, supplierId);
    }
}