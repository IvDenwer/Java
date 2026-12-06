package com.pharmacy.service;

import com.pharmacy.model.Supplier;
import com.pharmacy.repository.SupplierRepository;
import java.util.List;
import java.util.Optional;

public class SupplierService {
    private final SupplierRepository repository;

    public SupplierService(SupplierRepository repository) {
        this.repository = repository;
    }

    public Supplier createSupplier(Supplier supplier) {
        return repository.create(supplier);
    }

    public Optional<Supplier> getSupplierById(Long id) {
        return repository.findById(id);
    }

    public List<Supplier> getAllSuppliers() {
        return repository.findAll();
    }

    public Optional<Supplier> updateSupplier(Long id, Supplier supplier) {
        return repository.update(id, supplier);
    }

    public boolean deleteSupplier(Long id) {
        return repository.delete(id);
    }
}