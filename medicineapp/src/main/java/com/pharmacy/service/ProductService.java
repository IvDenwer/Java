package com.pharmacy.service;

import com.pharmacy.model.Product;
import com.pharmacy.repository.ProductRepository;
import java.util.List;
import java.util.Optional;

public class ProductService {
    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    public Product createProduct(Product product) {
        return repository.create(product);
    }

    public Optional<Product> getProductById(Long id) {
        return repository.findById(id);
    }

    public List<Product> getAllProducts() {
        return repository.findAll();
    }

    public Optional<Product> updateProduct(Long id, Product product) {
        return repository.update(id, product);
    }

    public boolean deleteProduct(Long id) {
        return repository.delete(id);
    }

    public List<Product> getProductsBySupplierId(Long supplierId) {
        return repository.findBySupplierId(supplierId);
    }
}