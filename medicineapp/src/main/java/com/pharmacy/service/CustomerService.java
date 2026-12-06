package com.pharmacy.service;

import com.pharmacy.model.Customer;
import com.pharmacy.repository.CustomerRepository;
import java.util.List;
import java.util.Optional;

public class CustomerService {
    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    public Customer createCustomer(Customer customer) {
        return repository.create(customer);
    }

    public Optional<Customer> getCustomerById(Long id) {
        return repository.findById(id);
    }

    public List<Customer> getAllCustomers() {
        return repository.findAll();
    }

    public Optional<Customer> updateCustomer(Long id, Customer customer) {
        return repository.update(id, customer);
    }

    public boolean deleteCustomer(Long id) {
        return repository.delete(id);
    }
}