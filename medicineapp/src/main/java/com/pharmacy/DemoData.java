package com.pharmacy;

import com.pharmacy.model.Customer;
import com.pharmacy.model.Order;
import com.pharmacy.model.Product;
import com.pharmacy.model.Supplier;
import com.pharmacy.service.CustomerService;
import com.pharmacy.service.OrderService;
import com.pharmacy.service.ProductService;
import com.pharmacy.service.SupplierService;

import java.util.List;

// Небольшой набор тестовых данных для первого запуска.
// Данные сохраняются в SQLite, поэтому повторно они не добавляются.
public final class DemoData {
    private DemoData() {
    }

    public static void seed() {
        CustomerService customers = CustomerService.getInstance();
        SupplierService suppliers = SupplierService.getInstance();
        ProductService products = ProductService.getInstance();
        OrderService orders = OrderService.getInstance();

        if (customers.getAllCustomers().isEmpty()) {
            customers.createCustomer(new Customer(null, "Иван Петров", "+79001112233", "ул. Ленина, 1"));
            customers.createCustomer(new Customer(null, "Анна Смирнова", "+79004445566", "ул. Мира, 5"));
        }

        if (suppliers.getAllSuppliers().isEmpty()) {
            suppliers.createSupplier(new Supplier(null, "ФармОпт", "Сергей Иванов", "+79007778899"));
            suppliers.createSupplier(new Supplier(null, "МедСнаб", "Ольга Кузнецова", "+79002223344"));
        }

        if (products.getAllProducts().isEmpty()) {
            List<Supplier> availableSuppliers = suppliers.getAllSuppliers();
            if (!availableSuppliers.isEmpty()) {
                Long firstSupplierId = availableSuppliers.get(0).getId();
                Long secondSupplierId = availableSuppliers.size() > 1
                        ? availableSuppliers.get(1).getId()
                        : firstSupplierId;

                products.createProduct(new Product(null, "Анальгин 500 мг, 10 таб.", 120.0, 50, firstSupplierId));
                products.createProduct(new Product(null, "Парацетамол 500 мг, 20 таб.", 95.5, 30, firstSupplierId));
                products.createProduct(new Product(null, "Витамин C 1000 мг, 30 таб.", 250.0, 20, secondSupplierId));
            }
        }

        if (orders.getAllOrders().isEmpty() && !customers.getAllCustomers().isEmpty()) {
            Long customerId = customers.getAllCustomers().get(0).getId();
            Order order = orders.createOrder(customerId, "ул. Ленина, 1");
            List<Product> availableProducts = products.getAllProducts();
            if (!availableProducts.isEmpty()) {
                orders.addProductToOrder(order.getId(), availableProducts.get(0).getId());
            }
        }
    }
}
