package com.pharmacy.controller;

import com.pharmacy.repository.CustomerRepository;
import com.pharmacy.repository.OrderRepository;
import com.pharmacy.repository.ProductRepository;
import com.pharmacy.repository.SupplierRepository;
import com.pharmacy.service.CliService;
import com.pharmacy.service.CustomerCliService;
import com.pharmacy.service.CustomerService;
import com.pharmacy.service.OrderCliService;
import com.pharmacy.service.OrderService;
import com.pharmacy.service.ProductCliService;
import com.pharmacy.service.ProductService;
import com.pharmacy.service.SupplierCliService;
import com.pharmacy.service.SupplierService;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Scanner;

/**
 * Центральный контроллер приложения.
 * Отвечает за инициализацию всех слоёв (репозитории -> сервисы -> CLI-компоненты),
 * управление жизненным циклом консольного цикла и маршрутизацию команд.
 */
public class ConsoleController {
    private final Scanner scanner = new Scanner(System.in);
    private final Map<String, CliService> handlers = new LinkedHashMap<>();
    private boolean running = true;

    public ConsoleController() {
        // 1. Инициализация репозиториев (слой работы с SQLite БД)
        CustomerRepository customerRepo = new CustomerRepository();
        SupplierRepository supplierRepo = new SupplierRepository();
        ProductRepository productRepo = new ProductRepository();
        OrderRepository orderRepo = new OrderRepository();

        // 2. Инициализация бизнес-сервисов
        CustomerService customerService = new CustomerService(customerRepo);
        SupplierService supplierService = new SupplierService(supplierRepo);
        ProductService productService = new ProductService(productRepo, supplierRepo);
        OrderService orderService = new OrderService(orderRepo, productRepo, customerRepo);

        // 3. Регистрация CLI-компонентов из пакета service
        registerHandler(new CustomerCliService(customerService, scanner));
        registerHandler(new SupplierCliService(supplierService, scanner));
        registerHandler(new ProductCliService(productService, scanner));
        registerHandler(new OrderCliService(orderService, scanner));
    }

    private void registerHandler(CliService handler) {
        handlers.put(handler.getCommandName(), handler);
    }

    /**
     * Запускает главный цикл обработки пользовательских команд.
     */
    public void run() {
        System.out.println("=== Аптека с доставкой ===");
        printHelp();

        while (running) {
            System.out.print("\n> ");
            if (!scanner.hasNextLine()) {
                break;
            }
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) {
                continue;
            }

            String[] parts = line.split("\\s+");
            String command = parts[0].toLowerCase();
            String action = parts.length > 1 ? parts[1].toLowerCase() : "";

            try {
                if ("help".equals(command)) {
                    printHelp();
                } else if ("exit".equals(command) || "quit".equals(command)) {
                    running = false;
                } else {
                    CliService handler = handlers.get(command);
                    if (handler != null) {
                        handler.handle(action, parts);
                    } else {
                        System.out.println("Неизвестная команда. Введите 'help'.");
                    }
                }
            } catch (NumberFormatException e) {
                System.out.println("Ошибка формата числа: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("Ошибка: " + e.getMessage());
            }
        }
        System.out.println("До свидания!");
    }

    private void printHelp() {
        System.out.println("Доступные команды:");
        for (CliService handler : handlers.values()) {
            System.out.println("  " + handler.getHelpText());
        }
        System.out.println("  help | exit");
    }
}
