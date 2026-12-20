package com.pharmacy.service;

import com.pharmacy.model.Product;
import com.pharmacy.repository.ProductRepository;
import com.pharmacy.repository.SupplierRepository;
import java.util.List;
import java.util.Optional;

public class ProductService {
    private static final ProductService INSTANCE =
            new ProductService(new ProductRepository(), new SupplierRepository());

    private final ProductRepository repository;
    private final SupplierRepository supplierRepository;

    public ProductService(ProductRepository repository, SupplierRepository supplierRepository) {
        this.repository = repository;
        this.supplierRepository = supplierRepository;
    }

    // синглтон для веб-слоя
    public static ProductService getInstance() {
        return INSTANCE;
    }

    public Product createProduct(Product product) {
        return repository.create(buildProduct(product));
    }

    public Optional<Product> getProductById(Long id) {
        return repository.findById(id);
    }

    public List<Product> getAllProducts() {
        return repository.findAll();
    }

    public Optional<Product> updateProduct(Long id, Product product) {
        return repository.update(id, buildProduct(product));
    }

    public boolean deleteProduct(Long id) {
        return repository.delete(id);
    }

    public List<Product> getProductsBySupplierId(Long supplierId) {
        return repository.findBySupplierId(supplierId);
    }

    // проверка и нормализация входных данных
    private Product buildProduct(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        Product valid = new Product();
        valid.setName(Validation.requireText(product.getName(), "name"));

        double price = product.getPrice();
        if (!Double.isFinite(price) || price < 0) {
            throw new IllegalArgumentException("price must be a non-negative number");
        }
        if (product.getQuantity() < 0) {
            throw new IllegalArgumentException("quantity must be >= 0");
        }

        Long supplierId = product.getSupplierId();
        if (supplierId != null && supplierRepository.findById(supplierId).isEmpty()) {
            throw new IllegalArgumentException("Supplier with id=" + supplierId + " does not exist");
        }

        valid.setPrice(price);
        valid.setQuantity(product.getQuantity());
        valid.setSupplierId(supplierId);
        return valid;
    }
}
