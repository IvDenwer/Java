package com.pharmacy.web;

import com.pharmacy.model.Supplier;
import com.pharmacy.service.SupplierService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/api/suppliers/*")
public class SupplierServlet extends BaseServlet {
    private final SupplierService supplierService = SupplierService.getInstance();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            Long id = pathId(request);
            if (id != null) {
                Supplier supplier = supplierService.getSupplierById(id)
                        .orElseThrow(() -> ApiException.notFound("Supplier with id=" + id + " not found"));
                JsonUtil.write(response, HttpServletResponse.SC_OK, supplier);
                return;
            }
            JsonUtil.write(response, HttpServletResponse.SC_OK, supplierService.getAllSuppliers());
        });
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            requireCollectionPath(request, "POST", "/api/suppliers");
            Supplier body = JsonUtil.read(request.getInputStream(), Supplier.class);
            if (body == null) {
                throw new IllegalArgumentException("Request body is required");
            }
            Supplier created = supplierService.createSupplier(body);
            response.setHeader("Location", request.getContextPath() + "/api/suppliers/" + created.getId());
            JsonUtil.write(response, HttpServletResponse.SC_CREATED, created);
        });
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            Long id = pathId(request);
            requireEntityPath(id, "Supplier");

            if (supplierService.getSupplierById(id).isEmpty()) {
                throw ApiException.notFound("Supplier with id=" + id + " not found");
            }
            Supplier body = JsonUtil.read(request.getInputStream(), Supplier.class);
            if (body == null) {
                throw new IllegalArgumentException("Request body is required");
            }
            Supplier updated = supplierService.updateSupplier(id, body)
                    .orElseThrow(() -> ApiException.notFound("Supplier with id=" + id + " not found"));
            JsonUtil.write(response, HttpServletResponse.SC_OK, updated);
        });
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            Long id = pathId(request);
            requireEntityPath(id, "Supplier");

            if (!supplierService.deleteSupplier(id)) {
                throw ApiException.notFound("Supplier with id=" + id + " not found");
            }
            response.setStatus(HttpServletResponse.SC_NO_CONTENT);
        });
    }
}
