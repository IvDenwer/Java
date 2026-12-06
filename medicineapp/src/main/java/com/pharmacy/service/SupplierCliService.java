package com.pharmacy.service;

import com.pharmacy.model.Supplier;
import java.util.List;
import java.util.Scanner;

/**
 * CLI-компонент для взаимодействия с поставщиками через консоль.
 */
public class SupplierCliService implements CliService {
    private final SupplierService supplierService;
    private final Scanner scanner;

    public SupplierCliService(SupplierService supplierService, Scanner scanner) {
        this.supplierService = supplierService;
        this.scanner = scanner;
    }

    @Override
    public String getCommandName() {
        return "supplier";
    }

    @Override
    public String getHelpText() {
        return "supplier add|list|get <id>|update <id>|delete <id>";
    }

    @Override
    public void handle(String action, String[] parts) {
        switch (action) {
            case "add" -> {
                System.out.print("Название: ");
                String name = scanner.nextLine();
                System.out.print("Контактное лицо: ");
                String contact = scanner.nextLine();
                System.out.print("Телефон: ");
                String phone = scanner.nextLine();
                Supplier created = supplierService.createSupplier(new Supplier(null, name, contact, phone));
                System.out.println("Создан: " + created);
            }
            case "list" -> {
                List<Supplier> all = supplierService.getAllSuppliers();
                if (all.isEmpty()) {
                    System.out.println("Поставщиков нет.");
                } else {
                    all.forEach(System.out::println);
                }
            }
            case "get" -> {
                Long id = parseId(parts, 2, "Использование: supplier get <id>");
                supplierService.getSupplierById(id).ifPresentOrElse(
                        System.out::println,
                        () -> System.out.println("Поставщик не найден.")
                );
            }
            case "update" -> {
                Long id = parseId(parts, 2, "Использование: supplier update <id>");
                System.out.print("Новое название: ");
                String name = scanner.nextLine();
                System.out.print("Новое контактное лицо: ");
                String contact = scanner.nextLine();
                System.out.print("Новый телефон: ");
                String phone = scanner.nextLine();
                supplierService.updateSupplier(id, new Supplier(null, name, contact, phone))
                        .ifPresentOrElse(
                                s -> System.out.println("Обновлён: " + s),
                                () -> System.out.println("Поставщик не найден.")
                        );
            }
            case "delete" -> {
                Long id = parseId(parts, 2, "Использование: supplier delete <id>");
                if (supplierService.deleteSupplier(id)) {
                    System.out.println("Удалён.");
                } else {
                    System.out.println("Не найден.");
                }
            }
            default -> System.out.println("Неизвестное действие для supplier. Справка: " + getHelpText());
        }
    }

    private Long parseId(String[] parts, int index, String usage) {
        if (parts.length <= index) {
            throw new IllegalArgumentException(usage);
        }
        return Long.parseLong(parts[index]);
    }
}
