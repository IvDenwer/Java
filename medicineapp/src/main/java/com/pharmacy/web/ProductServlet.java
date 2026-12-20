package com.pharmacy.web;

import com.pharmacy.model.Product;
import com.pharmacy.service.ProductService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/api/products/*")
public class ProductServlet extends BaseServlet {
    private final ProductService productService = ProductService.getInstance();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            Long id = pathId(request);
            if (id != null) {
                Product product = productService.getProductById(id)
                        .orElseThrow(() -> ApiException.notFound("Product with id=" + id + " not found"));
                JsonUtil.write(response, HttpServletResponse.SC_OK, product);
                return;
            }

            String supplierIdValue = request.getParameter("supplierId");
            if (supplierIdValue != null && !supplierIdValue.isBlank()) {
                Long supplierId = parseLongParameter(supplierIdValue, "supplierId");
                JsonUtil.write(response, HttpServletResponse.SC_OK,
                        productService.getProductsBySupplierId(supplierId));
                return;
            }

            JsonUtil.write(response, HttpServletResponse.SC_OK, productService.getAllProducts());
        });
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            requireCollectionPath(request, "POST", "/api/products");
            Product body = JsonUtil.read(request.getInputStream(), Product.class);
            if (body == null) {
                throw new IllegalArgumentException("Request body is required");
            }
            Product created = productService.createProduct(body);
            response.setHeader("Location", request.getContextPath() + "/api/products/" + created.getId());
            JsonUtil.write(response, HttpServletResponse.SC_CREATED, created);
        });
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            Long id = pathId(request);
            requireEntityPath(id, "Product");

            if (productService.getProductById(id).isEmpty()) {
                throw ApiException.notFound("Product with id=" + id + " not found");
            }
            Product body = JsonUtil.read(request.getInputStream(), Product.class);
            if (body == null) {
                throw new IllegalArgumentException("Request body is required");
            }
            Product updated = productService.updateProduct(id, body)
                    .orElseThrow(() -> ApiException.notFound("Product with id=" + id + " not found"));
            JsonUtil.write(response, HttpServletResponse.SC_OK, updated);
        });
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) {
        execute(request, response, () -> {
            Long id = pathId(request);
            requireEntityPath(id, "Product");

            if (!productService.deleteProduct(id)) {
                throw ApiException.notFound("Product with id=" + id + " not found");
            }
            response.setStatus(HttpServletResponse.SC_NO_CONTENT);
        });
    }
}
