package com.pharmacy.service;

import com.pharmacy.model.Product;
import java.util.List;
import java.util.Scanner;

/**
 * CLI-компонент для взаимодействия с товарами через консоль.
 */
public class ProductCliService implements CliService {
    private final ProductService productService;
    private final Scanner scanner;

    public ProductCliService(ProductService productService, Scanner scanner) {
        this.productService = productService;
        this.scanner = scanner;
    }

    @Override
    public String getCommandName() {
        return "product";
    }

    @Override
    public String getHelpText() {
        return "product  add|list|get <id>|update <id>|delete <id>|by-supplier <supplierId>";
    }

    @Override
    public void handle(String action, String[] parts) {
        switch (action) {
            case "add" -> {
                System.out.print("Название: ");
                String name = scanner.nextLine();
                System.out.print("Цена: ");
                double price = Double.parseDouble(scanner.nextLine());
                System.out.print("Количество: ");
                int qty = Integer.parseInt(scanner.nextLine());
                System.out.print("ID поставщика: ");
                Long supId = Long.parseLong(scanner.nextLine());
                Product created = productService.createProduct(new Product(null, name, price, qty, supId));
                System.out.println("Создан: " + created);
            }
            case "list" -> {
                List<Product> all = productService.getAllProducts();
                if (all.isEmpty()) {
                    System.out.println("Товаров нет.");
                } else {
                    all.forEach(System.out::println);
                }
            }
            case "get" -> {
                Long id = parseId(parts, 2, "Использование: product get <id>");
                productService.getProductById(id).ifPresentOrElse(
                        System.out::println,
                        () -> System.out.println("Товар не найден.")
                );
            }
            case "update" -> {
                Long id = parseId(parts, 2, "Использование: product update <id>");
                var existing = productService.getProductById(id);
                if (existing.isEmpty()) {
                    System.out.println("Товар не найден.");
                    return;
                }
                Product p = existing.get();
                System.out.print("Новое название [" + p.getName() + "]: ");
                String name = scanner.nextLine();
                if (!name.isEmpty()) {
                    p.setName(name);
                }
                System.out.print("Новая цена [" + p.getPrice() + "]: ");
                String priceStr = scanner.nextLine();
                if (!priceStr.isEmpty()) {
                    p.setPrice(Double.parseDouble(priceStr));
                }
                System.out.print("Новое количество [" + p.getQuantity() + "]: ");
                String qtyStr = scanner.nextLine();
                if (!qtyStr.isEmpty()) {
                    p.setQuantity(Integer.parseInt(qtyStr));
                }
                productService.updateProduct(id, p);
                System.out.println("Обновлён: " + p);
            }
            case "delete" -> {
                Long id = parseId(parts, 2, "Использование: product delete <id>");
                if (productService.deleteProduct(id)) {
                    System.out.println("Удалён.");
                } else {
                    System.out.println("Не найден.");
                }
            }
            case "by-supplier" -> {
                Long supId = parseId(parts, 2, "Использование: product by-supplier <supplierId>");
                List<Product> list = productService.getProductsBySupplierId(supId);
                if (list.isEmpty()) {
                    System.out.println("Товаров от этого поставщика нет.");
                } else {
                    list.forEach(System.out::println);
                }
            }
            default -> System.out.println("Неизвестное действие для product. Справка: " + getHelpText());
        }
    }

    private Long parseId(String[] parts, int index, String usage) {
        if (parts.length <= index) {
            throw new IllegalArgumentException(usage);
        }
        return Long.parseLong(parts[index]);
    }
}
