package com.pharmacy.service;

import com.pharmacy.model.Order;
import java.util.List;
import java.util.Scanner;

/**
 * CLI-компонент для взаимодействия с заказами через консоль.
 */
public class OrderCliService implements CliService {
    private final OrderService orderService;
    private final Scanner scanner;

    public OrderCliService(OrderService orderService, Scanner scanner) {
        this.orderService = orderService;
        this.scanner = scanner;
    }

    @Override
    public String getCommandName() {
        return "order";
    }

    @Override
    public String getHelpText() {
        return "order    create|list|get <id>|update-status <id> <status>|add-product <orderId> <productId>|delete <id>|by-customer <customerId>";
    }

    @Override
    public void handle(String action, String[] parts) {
        switch (action) {
            case "create" -> {
                System.out.print("ID заказчика: ");
                Long custId = Long.parseLong(scanner.nextLine());
                System.out.print("Адрес доставки: ");
                String addr = scanner.nextLine();
                Order created = orderService.createOrder(custId, addr);
                System.out.println("Создан заказ: " + created);
            }
            case "list" -> {
                List<Order> all = orderService.getAllOrders();
                if (all.isEmpty()) {
                    System.out.println("Заказов нет.");
                } else {
                    all.forEach(System.out::println);
                }
            }
            case "get" -> {
                Long id = parseId(parts, 2, "Использование: order get <id>");
                orderService.getOrderById(id).ifPresentOrElse(
                        System.out::println,
                        () -> System.out.println("Заказ не найден.")
                );
            }
            case "add-product" -> {
                if (parts.length < 4) {
                    throw new IllegalArgumentException("Использование: order add-product <orderId> <productId>");
                }
                Long orderId = Long.parseLong(parts[2]);
                Long productId = Long.parseLong(parts[3]);
                Order updated = orderService.addProductToOrder(orderId, productId);
                System.out.println("Товар добавлен. Текущая сумма: " + updated.getTotalAmount());
            }
            case "update-status" -> {
                if (parts.length < 4) {
                    throw new IllegalArgumentException("Использование: order update-status <id> <status>");
                }
                Long id = Long.parseLong(parts[2]);
                String status = parts[3].toUpperCase();
                Order updated = orderService.updateStatus(id, status);
                System.out.println("Статус обновлён: " + updated);
            }
            case "delete" -> {
                Long id = parseId(parts, 2, "Использование: order delete <id>");
                if (orderService.deleteOrder(id)) {
                    System.out.println("Удалён.");
                } else {
                    System.out.println("Не найден.");
                }
            }
            case "by-customer" -> {
                Long custId = parseId(parts, 2, "Использование: order by-customer <customerId>");
                List<Order> list = orderService.getOrdersByCustomer(custId);
                if (list.isEmpty()) {
                    System.out.println("Заказов у этого клиента нет.");
                } else {
                    list.forEach(System.out::println);
                }
            }
            default -> System.out.println("Неизвестное действие для order. Справка: " + getHelpText());
        }
    }

    private Long parseId(String[] parts, int index, String usage) {
        if (parts.length <= index) {
            throw new IllegalArgumentException(usage);
        }
        return Long.parseLong(parts[index]);
    }
}
