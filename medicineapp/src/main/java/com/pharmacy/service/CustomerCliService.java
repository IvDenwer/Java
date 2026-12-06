package com.pharmacy.service;

import com.pharmacy.model.Customer;
import java.util.List;
import java.util.Scanner;

/**
 * CLI-компонент для взаимодействия с заказчиками через консоль.
 */
public class CustomerCliService implements CliService {
    private final CustomerService customerService;
    private final Scanner scanner;

    public CustomerCliService(CustomerService customerService, Scanner scanner) {
        this.customerService = customerService;
        this.scanner = scanner;
    }

    @Override
    public String getCommandName() {
        return "customer";
    }

    @Override
    public String getHelpText() {
        return "customer add|list|get <id>|update <id>|delete <id>";
    }

    @Override
    public void handle(String action, String[] parts) {
        switch (action) {
            case "add" -> {
                System.out.print("Имя: ");
                String name = scanner.nextLine();
                System.out.print("Телефон: ");
                String phone = scanner.nextLine();
                System.out.print("Адрес: ");
                String addr = scanner.nextLine();
                Customer created = customerService.createCustomer(new Customer(null, name, phone, addr));
                System.out.println("Создан: " + created);
            }
            case "list" -> {
                List<Customer> all = customerService.getAllCustomers();
                if (all.isEmpty()) {
                    System.out.println("Заказчиков нет.");
                } else {
                    all.forEach(System.out::println);
                }
            }
            case "get" -> {
                Long id = parseId(parts, 2, "Использование: customer get <id>");
                customerService.getCustomerById(id).ifPresentOrElse(
                        System.out::println,
                        () -> System.out.println("Заказчик не найден.")
                );
            }
            case "update" -> {
                Long id = parseId(parts, 2, "Использование: customer update <id>");
                System.out.print("Новое имя: ");
                String name = scanner.nextLine();
                System.out.print("Новый телефон: ");
                String phone = scanner.nextLine();
                System.out.print("Новый адрес: ");
                String addr = scanner.nextLine();
                customerService.updateCustomer(id, new Customer(null, name, phone, addr))
                        .ifPresentOrElse(
                                c -> System.out.println("Обновлён: " + c),
                                () -> System.out.println("Заказчик не найден.")
                        );
            }
            case "delete" -> {
                Long id = parseId(parts, 2, "Использование: customer delete <id>");
                if (customerService.deleteCustomer(id)) {
                    System.out.println("Удалён.");
                } else {
                    System.out.println("Не найден.");
                }
            }
            default -> System.out.println("Неизвестное действие для customer. Справка: " + getHelpText());
        }
    }

    private Long parseId(String[] parts, int index, String usage) {
        if (parts.length <= index) {
            throw new IllegalArgumentException(usage);
        }
        return Long.parseLong(parts[index]);
    }
}
