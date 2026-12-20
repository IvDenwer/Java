package com.pharmacy.web;

import com.pharmacy.model.Customer;
import com.pharmacy.service.CustomerService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/api/customers/*")
public class CustomerServlet extends BaseServlet {
    private final CustomerService customerService = CustomerService.getInstance();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            Long id = pathId(request);
            if (id != null) {
                Customer customer = customerService.getCustomerById(id)
                        .orElseThrow(() -> ApiException.notFound("Customer with id=" + id + " not found"));
                JsonUtil.write(response, HttpServletResponse.SC_OK, customer);
                return;
            }
            JsonUtil.write(response, HttpServletResponse.SC_OK, customerService.getAllCustomers());
        });
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            requireCollectionPath(request, "POST", "/api/customers");
            Customer body = JsonUtil.read(request.getInputStream(), Customer.class);
            if (body == null) {
                throw new IllegalArgumentException("Request body is required");
            }
            Customer created = customerService.createCustomer(body);
            response.setHeader("Location", request.getContextPath() + "/api/customers/" + created.getId());
            JsonUtil.write(response, HttpServletResponse.SC_CREATED, created);
        });
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            Long id = pathId(request);
            requireEntityPath(id, "Customer");

            if (customerService.getCustomerById(id).isEmpty()) {
                throw ApiException.notFound("Customer with id=" + id + " not found");
            }
            Customer body = JsonUtil.read(request.getInputStream(), Customer.class);
            if (body == null) {
                throw new IllegalArgumentException("Request body is required");
            }
            Customer updated = customerService.updateCustomer(id, body)
                    .orElseThrow(() -> ApiException.notFound("Customer with id=" + id + " not found"));
            JsonUtil.write(response, HttpServletResponse.SC_OK, updated);
        });
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            Long id = pathId(request);
            requireEntityPath(id, "Customer");

            if (!customerService.deleteCustomer(id)) {
                throw ApiException.notFound("Customer with id=" + id + " not found");
            }
            response.setStatus(HttpServletResponse.SC_NO_CONTENT);
        });
    }
}
