package com.pharmacy.service;

import com.pharmacy.model.Customer;
import com.pharmacy.repository.CustomerRepository;
import java.util.List;
import java.util.Optional;

public class CustomerService {
    private static final CustomerService INSTANCE = new CustomerService(new CustomerRepository());

    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    // синглтон для веб-слоя
    public static CustomerService getInstance() {
        return INSTANCE;
    }

    public Customer createCustomer(Customer customer) {
        return repository.create(buildCustomer(customer));
    }

    public Optional<Customer> getCustomerById(Long id) {
        return repository.findById(id);
    }

    public List<Customer> getAllCustomers() {
        return repository.findAll();
    }

    public Optional<Customer> updateCustomer(Long id, Customer customer) {
        return repository.update(id, buildCustomer(customer));
    }

    public boolean deleteCustomer(Long id) {
        return repository.delete(id);
    }

    // проверка и нормализация входных данных
    private Customer buildCustomer(Customer customer) {
        if (customer == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        Customer valid = new Customer();
        valid.setName(Validation.requireText(customer.getName(), "name"));
        valid.setPhone(Validation.trimToNull(customer.getPhone()));
        valid.setAddress(Validation.trimToNull(customer.getAddress()));
        return valid;
    }
}
