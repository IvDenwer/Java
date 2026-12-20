package com.pharmacy.service;

import com.pharmacy.model.Supplier;
import com.pharmacy.repository.SupplierRepository;
import java.util.List;
import java.util.Optional;

public class SupplierService {
    private static final SupplierService INSTANCE = new SupplierService(new SupplierRepository());

    private final SupplierRepository repository;

    public SupplierService(SupplierRepository repository) {
        this.repository = repository;
    }

    // синглтон для веб-слоя
    public static SupplierService getInstance() {
        return INSTANCE;
    }

    public Supplier createSupplier(Supplier supplier) {
        return repository.create(buildSupplier(supplier));
    }

    public Optional<Supplier> getSupplierById(Long id) {
        return repository.findById(id);
    }

    public List<Supplier> getAllSuppliers() {
        return repository.findAll();
    }

    public Optional<Supplier> updateSupplier(Long id, Supplier supplier) {
        return repository.update(id, buildSupplier(supplier));
    }

    public boolean deleteSupplier(Long id) {
        return repository.delete(id);
    }

    // проверка и нормализация входных данных
    private Supplier buildSupplier(Supplier supplier) {
        if (supplier == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        Supplier valid = new Supplier();
        valid.setName(Validation.requireText(supplier.getName(), "name"));
        valid.setContactPerson(Validation.trimToNull(supplier.getContactPerson()));
        valid.setPhone(Validation.trimToNull(supplier.getPhone()));
        return valid;
    }
}
